"""Build Onion with a JDK and Python 3.10+ standard library."""
import argparse
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
from urllib.request import urlopen
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parent
OUT = ROOT / "target" / "standalone"
CACHE = OUT / "dependencies"
SEED = Path("bootstrap/seed/onion-seed.jar")
MAIN = Path("src/main")
FRONTEND = "onion.tools.CompilerFrontend"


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
            with urlopen("https://repo.maven.apache.org/maven2/" + path, timeout=90) as r:
                data = r.read()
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


def test_llm(work, compiler, offline):
    root = Path("batteries/llm/src")
    classes = work / "llm"
    # The SDK uses a newer slf4j-api, so put the battery dependencies first.
    deps = [*dependencies("llm", offline), compiler]
    run("javac", "--release", 17, "-encoding", "UTF-8", "-proc:none",
        "-cp", cp(deps), "-d", classes, *sources(root / "main/java", "java"))
    jar = work / "onion-llm.jar"
    run("java", "--limit-modules", "java.base", "-cp", compiler, "onion.tools.OnionJar",
        "cf", jar, "-C", classes, ".", "-C", root / "main/resources", ".")
    run("java", "-Xss16m", "-cp", cp([jar, *deps]), "onion.tools.OnionCli",
        "test", "--report-xml", OUT / "llm-tests.xml", cwd=root / "test/onion")
    jar = jar.replace(OUT / jar.name)
    # Give dogfood a private file repository, independent of the user's Maven cache.
    version = "0.0.0-dogfood"
    repo = OUT / "repository/org/onion-lang/onion-llm" / version
    repo.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(jar, repo / f"onion-llm-{version}.jar")
    sdk = next(p.name for p in deps if p.match("anthropic-java-[0-9]*.jar"))
    revision = sdk.removeprefix("anthropic-java-").removesuffix(".jar")
    (repo / f"onion-llm-{version}.pom").write_text(f"""<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>org.onion-lang</groupId>
  <artifactId>onion-llm</artifactId>
  <version>{version}</version>
  <dependencies>
    <dependency>
      <groupId>com.anthropic</groupId>
      <artifactId>anthropic-java</artifactId>
      <version>{revision}</version>
    </dependency>
  </dependencies>
</project>
""", encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("task", choices=["build", "dist", "assembly", "test-onion", "test-bootstrap", "test-java", "test-llm", "test"])
    parser.add_argument("--offline", action="store_true")
    args = parser.parse_args()
    os.chdir(ROOT)
    libs = dependencies("compile", args.offline)
    with tempfile.TemporaryDirectory(dir=OUT) as tmp:
        work = Path(tmp)
        build(libs, work)
        dist = OUT / "dist"
        if args.task == "assembly":
            assembly(work, dist)
        if args.task == "dist":
            run("java", "--limit-modules", "java.base", "-cp", dist / "onion.jar",
                "onion.tools.OnionJar", "cfM", OUT / "onion-dist.zip", "-C", dist, ".")
        if args.task == "test-bootstrap":
            project = ROOT / "src/test/onion"
            classes = work / "bootstrap-tests"
            classes.mkdir()
            run("java", "-cp", dist / "onion.jar", FRONTEND, "-d", classes,
                "src/TempSuite.on", "tests/BootstrapFixpoint_test.on", cwd=project)
            run("java", "-Xss16m", "-cp", cp([dist / "onion.jar", classes]),
                "BootstrapFixpoint_testMain", cwd=project)
        # Preserve the original core-suite command for existing scripts.
        if args.task in ("test-onion", "test-java", "test"):
            # Windows class loaders may hold fixture jars open for the lifetime of the JVM.
            with tempfile.TemporaryDirectory() as repos:
                options = [f"-Donion.test.repositories={repos}"] if os.name == "nt" else []
                run("java", "-Xss16m", *options, "-cp", cp([dist / "onion.jar", *dependencies("jdbc", args.offline)]),
                    "onion.tools.OnionCli",
                    "test", "--report-xml", OUT / "onion-tests.xml", cwd=ROOT / "src/test/onion")
        if args.task in ("test-llm", "test"):
            test_llm(work, dist / "onion.jar", args.offline)


if __name__ == "__main__":
    main()
