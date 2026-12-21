"""Maven metadata shared by local dogfood builds and release bundles."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

GROUP = "org.onion-lang"
DESCRIPTIONS = {
    "onion": "Onion compiler, JVM runtime library and command-line tools",
    "onion-llm": "Onion battery for Claude with Shape-typed structured output",
}
DIRECT = {
    "onion": {"asm", "asm-commons", "asm-tree", "asm-util", "javacc", "jline",
              "org.eclipse.lsp4j", "tomlj", "ivy", "slf4j-nop"},
    "onion-llm": {"anthropic-java"},
}


def valid_version(version):
    return (re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+(?:-[A-Za-z0-9]+(?:\.[A-Za-z0-9]+)*)?", version)
            and "SNAPSHOT" not in version.upper())


def coordinates(module):
    scope = "compile" if module == "onion" else "llm"
    found = set()
    for line in Path("project/dependencies.lock").read_text().splitlines():
        kind, _, path = line.split()
        *group, name, version, _ = path.split("/")
        if kind == scope and name in DIRECT[module]:
            if name in found:
                raise ValueError(f"Duplicate dependency {name}")
            found.add(name)
            yield ".".join(group), name, version
    if found != DIRECT[module]:
        raise ValueError(f"Missing dependencies for {module}: {DIRECT[module] - found}")


def write_pom(path, module, version, *, local=False):
    def fields(parent, **values):
        for key, value in values.items():
            ET.SubElement(parent, key).text = value

    site = "https://onion-lang.org"
    repo = "https://github.com/onion-lang/onion"
    root = ET.Element("project", xmlns="http://maven.apache.org/POM/4.0.0")
    fields(root, modelVersion="4.0.0", groupId=GROUP, artifactId=module, version=version,
           name=module, description=DESCRIPTIONS[module], url=site)
    fields(ET.SubElement(root, "organization"), name=GROUP, url=site)
    fields(ET.SubElement(ET.SubElement(root, "licenses"), "license"),
           name="BSD-3-Clause", url=repo + "/blob/main/LICENSE", distribution="repo")
    fields(ET.SubElement(ET.SubElement(root, "developers"), "developer"),
           id="kmizu", name="Kota Mizushima", email="kmizu.main@gmail.com", url="https://github.com/kmizu")
    fields(ET.SubElement(root, "scm"), url=repo, connection="scm:git:" + repo + ".git",
           developerConnection="scm:git:git@github.com:onion-lang/onion.git")
    ET.SubElement(ET.SubElement(root, "properties"), "info.versionScheme").text = "early-semver"
    deps = ET.SubElement(root, "dependencies")
    if module == "onion-llm" and not local:
        fields(ET.SubElement(deps, "dependency"), groupId=GROUP, artifactId="onion",
               version=version, scope="provided")
    for group, name, revision in coordinates(module):
        fields(ET.SubElement(deps, "dependency"), groupId=group, artifactId=name, version=revision)
    ET.indent(root)
    ET.ElementTree(root).write(path, encoding="utf-8", xml_declaration=True)
