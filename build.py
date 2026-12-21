"""Build Onion with a JDK and Python 3.10+ standard library."""
import argparse
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import time
from urllib.error import HTTPError
from urllib.request import urlopen
from zipfile import ZipFile

from project import maven

ROOT = Path(__file__).resolve().parent
OUT = ROOT / "target" / "standalone"
CACHE = OUT / "dependencies"
SEED = Path("bootstrap/seed/onion-seed.jar")
MAIN = Path("src/main")
FRONTEND = "onion.tools.CompilerFrontend"


def download(path):
    url = "https://repo.maven.apache.org/maven2/" + path
    for attempt in range(5):
        try:
            with urlopen(url, timeout=90) as response:
                return response.read()
        except HTTPError as error:
            if attempt == 4 or error.code not in (429, 500, 502, 503, 504):
                raise
            hint = error.headers.get("Retry-After", "")
            delay = int(hint) if hint.isdigit() else 5 * 2**attempt
            if delay > 120:
                raise
            print(f"HTTP {error.code} fetching {path}, retrying in {delay}s", flush=True)
            time.sleep(delay)


def dependencies(scope, offline):
    CACHE.mkdir(parents=True, exist_ok=True)
    result = []
    for line in Path("project/dependencies.lock").read_text().splitlines():
        kind, digest, path = line.split()
        if kind != scope:
            continue
        jar = CACHE / Path(path).name
        if not jar.exists():
            if offline:
                raise SystemExit(f"Missing offline dependency: {jar}")
            data = download(path)
            if hashlib.sha256(data).hexdigest() != digest:
                raise SystemExit(f"Unverified download: {path}")
            jar.write_bytes(data)
        if hashlib.sha256(jar.read_bytes()).hexdigest() != digest:
            raise SystemExit(f"Unexpected contents: {jar}")
        result.append(jar)
    return result


def cp(paths):
    return os.pathsep.join(map(str, paths))


def run(tool, *args, cwd=ROOT):
    # JDK argument files also work on Windows when the source list exceeds 32 KiB.
    with tempfile.TemporaryDirectory(dir=OUT) as tmp:
        argfile = Path(tmp) / "args"
        with argfile.open("w", encoding="utf-8") as f:
            for arg in args:
                quoted = str(arg).replace("\\", "\\\\").replace('"', '\\"')
                f.write(f'"{quoted}"\n')
        subprocess.run([tool, "@" + str(argfile)], check=True, cwd=cwd)


def sources(root, ext):
    files = sorted(root.rglob("*." + ext))
    if not files:
        raise SystemExit(f"No {ext} sources under {root}")
    return files


def build(libs, work):
    early, late = (sources(MAIN / name, "on") for name in ("onion", "onion-late"))
    generated = work / "generated"
    parser = generated / "onion/compiler/parser"
    initial, java, classes = (work / name for name in ("initial", "java", "classes"))
    for directory in (parser, initial, java, classes):
        directory.mkdir(parents=True)
    compiler = ["-Xss16m", "-cp", cp([SEED, *libs]), FRONTEND]
    run("java", *compiler, "-d", initial, *early)
    run("java", "-cp", cp(libs), "javacc", "-UNICODE_INPUT=true",
        "-JAVA_UNICODE_ESCAPE=true", "-BUILD_TOKEN_MANAGER=true",
        f"-OUTPUT_DIRECTORY={parser}", "grammar/JJOnionParser.jj")
    run("javac", "--release", 17, "-encoding", "UTF-8", "-proc:none",
        "-cp", cp([initial, *libs]), "-d", java,
        *sources(MAIN / "java", "java"), *sources(generated, "java"))
    resources = MAIN / "resources"
    run("java", "-Donion.bootstrap.classpathFirst=true", *compiler,
        "-classpath", cp([java, resources, initial, *libs]), "-d", classes, *late)
    run("java", "-Xss16m", "-cp", cp([java, classes, resources, initial, *libs]),
        FRONTEND, "-d", classes, *early)
    dist = work / "dist"
    (dist / "lib").mkdir(parents=True)
    for lib in libs:
        shutil.copyfile(lib, dist / "lib" / lib.name)
    for directory in ("bin", "run"):
        shutil.copytree(directory, dist / directory)
    shutil.copyfile("README.md", dist / "README.md")
    paths = "Class-Path: " + " ".join("lib/" + jar.name for jar in libs)
    # Manifest continuations start with a space. All dependency names are ASCII.
    wrapped = "\r\n ".join(paths[i:i+70] for i in range(0, len(paths), 70))
    manifest = f"Manifest-Version: 1.0\r\nMain-Class: {FRONTEND}\r\n{wrapped}\r\n\r\n"
    manifest_file = work / "launcher.mf"
    manifest_file.write_text(manifest, encoding="ascii", newline="")
    # Restrict the bootstrap JVM to java.base. The packaging operations
    # must work even on a runtime without the JDK jar provider.
    run("java", "--limit-modules", "java.base", "-cp", initial, "onion.tools.OnionJar",
        "cfm", dist / "onion.jar", manifest_file, "-C", java, ".",
        "-C", classes, ".", "-C", resources, ".")
    # Shaded dependencies can reintroduce Scala without a scala-library jar.
    for archive in dist.rglob("*.jar"):
        with ZipFile(archive) as jar:
            for name in jar.namelist():
                if name.endswith(".tasty") or (name.endswith(".class") and "/scala/" in "/" + name):
                    raise RuntimeError(f"Scala in distribution: {archive.name}!{name}")
    destination = OUT / "dist"
    if destination.exists():
        shutil.rmtree(destination)
    dist.rename(destination)


def assembly(work, dist):
    """Merge the verified runtime classpath into a single executable jar."""
    tree = work / "assembly"
    compiler = dist / "onion.jar"
    for archive in [compiler, *sorted((dist / "lib").glob("*.jar"))]:
        with ZipFile(archive) as jar:
            for item in jar.infolist():
                name = item.filename
                if item.is_dir() or name == "META-INF/MANIFEST.MF" or Path(name).name == "module-info.class":
                    continue
                # A signature on one input cannot authenticate the merged contents.
                if name.upper().startswith("META-INF/") and name.upper().endswith((".RSA", ".SF", ".DSA", ".EC")):
                    continue
                dest = tree / name
                if not dest.resolve().is_relative_to(tree.resolve()):
                    raise ValueError(f"Invalid entry in {archive}: {name}")
                data = jar.read(item)
                if dest.exists():
                    if dest.read_bytes() == data:
                        continue
                    if not name.startswith("META-INF/services/"):
                        raise ValueError(f"Conflicting entry in {archive}: {name}")
                    data = dest.read_bytes() + b"\n" + data
                dest.parent.mkdir(exist_ok=True, parents=True)
                dest.write_bytes(data)
    manifest = work / "assembly.mf"
    manifest.write_text(f"Manifest-Version: 1.0\nMain-Class: {FRONTEND}\nMulti-Release: true\n\n",
                        encoding="ascii")
    result = work / "onion-assembly.jar"
    run("java", "--limit-modules", "java.base", "-cp", compiler, "onion.tools.OnionJar",
        "cfm", result, manifest, "-C", tree, ".")
    result.replace(OUT / result.name)


def test_llm(work, compiler, offline, locale):
    root = Path("batteries/llm/src")
    classes = work / "llm"
    # The SDK uses a newer slf4j-api, so put the battery dependencies first.
    deps = [*dependencies("llm", offline), compiler]
    run("javac", "--release", 17, "-encoding", "UTF-8", "-proc:none",
        "-cp", cp(deps), "-d", classes, *sources(root / "main/java", "java"))
    jar = work / "onion-llm.jar"
    run("java", "--limit-modules", "java.base", "-cp", compiler, "onion.tools.OnionJar",
        "cf", jar, "-C", classes, ".", "-C", root / "main/resources", ".")
    run("java", "-Xss16m", *locale, "-cp", cp([jar, *deps]), "onion.tools.OnionCli",
        "test", "--report-xml", OUT / "llm-tests.xml", cwd=root / "test/onion")
    jar = jar.replace(OUT / jar.name)
    # Give dogfood a private file repository, independent of the user's Maven cache.
    version = "0.0.0-dogfood"
    repo = OUT / "repository/org/onion-lang/onion-llm" / version
    repo.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(jar, repo / f"onion-llm-{version}.jar")
    maven.write_pom(repo / f"onion-llm-{version}.pom", "onion-llm", version, local=True)


def maven_artifacts(work, dist, version, offline):
    compiler = dist / "onion.jar"
    staging = work / "maven"
    for name in maven.DESCRIPTIONS:
        core = name == "onion"
        dest = staging / "org/onion-lang" / name / version
        dest.mkdir(parents=True)
        stem = f"{name}-{version}"
        binary = compiler if core else OUT / "onion-llm.jar"
        shutil.copyfile(binary, dest / (stem + ".jar"))
        maven.write_pom(dest / (stem + ".pom"), name, version)
        main = MAIN if core else Path("batteries/llm/src/main")
        roots = [main / "java"]
        if core:
            roots.extend([main / "onion", main / "onion-late", work / "generated"])
        docs = work / (name + "-docs")
        classpath = [binary, compiler, *dependencies("compile" if core else "llm", offline)]
        public = [p for p in sources(main / "java", "java")
                  if not core or "compiler" not in p.relative_to(main / "java").parts]
        run("java", "-cp", compiler, "onion.tools.ScriptRunner", "project/Javadoc.on",
            "-quiet", "-Xdoclint:none", "-encoding", "UTF-8",
            "-classpath", cp(classpath), "-d", docs, *public)
        for classifier, dirs in (("sources", roots), ("javadoc", [docs])):
            args = [part for folder in dirs for part in ("-C", folder, ".")]
            run("java", "--limit-modules", "java.base", "-cp", compiler, "onion.tools.OnionJar",
                "cf", dest / f"{stem}-{classifier}.jar", *args)
    run("java", "-cp", compiler, "onion.tools.ScriptRunner",
        "project/MavenArtifacts_test.on", staging, version)
    destination = OUT / "maven"
    if destination.exists():
        shutil.rmtree(destination)
    staging.rename(destination)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("task", choices=["build", "dist", "assembly", "maven", "release", "update-seed", "test-onion", "test-bootstrap", "test-java", "test-llm", "test"])
    parser.add_argument("--offline", action="store_true")
    parser.add_argument("--language", choices=["en", "ja"], help="locale for the test JVMs")
    parser.add_argument("--with-maven", action="store_true", help="also verify Maven artifacts after test")
    parser.add_argument("--version", default="0.0.0-local", help="version for local Maven artifacts")
    args = parser.parse_args()
    if args.with_maven and args.task != "test":
        parser.error("--with-maven requires the test task")
    if not maven.valid_version(args.version):
        parser.error("expected X.Y.Z or X.Y.Z-qualifier")
    locale = [f"-Duser.language={args.language}"] if args.language else []
    os.chdir(ROOT)
    libs = dependencies("compile", args.offline)
    with tempfile.TemporaryDirectory(dir=OUT) as tmp:
        work = Path(tmp)
        build(libs, work)
        dist = OUT / "dist"
        if args.task in ("assembly", "release"):
            assembly(work, dist)
        if args.task in ("dist", "release"):
            run("java", "--limit-modules", "java.base", "-cp", dist / "onion.jar",
                "onion.tools.OnionJar", "cfM", OUT / "onion-dist.zip", "-C", dist, ".")
        if args.task in ("test-bootstrap", "update-seed"):
            project = ROOT / "src/test/onion"
            classes = work / "bootstrap-tests"
            classes.mkdir()
            run("java", "-cp", dist / "onion.jar", FRONTEND, "-d", classes,
                "src/TempSuite.on", "tests/BootstrapFixpoint_test.on", cwd=project)
            run("java", "-Xss16m", *locale, "-cp", cp([dist / "onion.jar", classes]),
                "BootstrapFixpoint_testMain", cwd=project)
        if args.task == "update-seed":
            # Only replace the seed on explicit request after checking the fixpoint.
            candidate = work / "onion-seed.jar"
            shutil.copyfile(dist / "onion.jar", candidate)
            candidate.replace(SEED)
        # Preserve the original core-suite command for existing scripts.
        if args.task in ("test-onion", "test-java", "test", "release"):
            # Windows class loaders may hold fixture jars open for the lifetime of the JVM.
            with tempfile.TemporaryDirectory() as repos:
                options = [f"-Donion.test.repositories={repos}"] if os.name == "nt" else []
                run("java", "-Xss16m", *locale, *options, "-cp", cp([dist / "onion.jar", *dependencies("jdbc", args.offline)]),
                    "onion.tools.OnionCli",
                    "test", "--report-xml", OUT / "onion-tests.xml", cwd=ROOT / "src/test/onion")
        if args.task in ("test-llm", "test", "maven", "release"):
            test_llm(work, dist / "onion.jar", args.offline, locale)
        if args.task == "maven" or args.with_maven:
            maven_artifacts(work, dist, args.version, args.offline)


if __name__ == "__main__":
    main()
