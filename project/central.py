"""Check a release tag, sign a fresh bundle, or upload it to the Central Portal."""
import argparse
import base64
import hashlib
from http.client import HTTPSConnection
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import time
from urllib.parse import urlencode
from uuid import uuid4

from maven import valid_version

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "target/standalone"


def release_version(tag):
    if not tag.startswith("v") or not valid_version(tag[1:]):
        raise SystemExit("Expected vX.Y.Z or vX.Y.Z-qualifier")

    def git(*args):
        return subprocess.check_output(["git", *args], text=True).strip()

    if git("rev-parse", "HEAD") != git("rev-parse", f"refs/tags/{tag}^{{commit}}"):
        raise SystemExit("Release tag must point at HEAD")
    if git("status", "--porcelain"):
        raise SystemExit("Release requires a clean checkout")
    return tag[1:]


def sign_bundle(version):
    # Never include artifacts from an earlier release in a new bundle.
    source = OUT / "maven"
    expected = {Path("org/onion-lang") / artifact / version / f"{artifact}-{version}{suffix}"
                for artifact in ("onion", "onion-llm")
                for suffix in (".jar", ".pom", "-sources.jar", "-javadoc.jar")}
    if {p.relative_to(source) for p in source.rglob("*") if p.is_file()} != expected:
        raise SystemExit("Unexpected Maven artifact set")
    with tempfile.TemporaryDirectory(dir=OUT) as tmp:
        stage = Path(tmp) / "staging"
        for path in sorted(expected):
            dest = stage / path
            dest.parent.mkdir(exist_ok=True, parents=True)
            shutil.copyfile(source / path, dest)
            command = ["gpg", "--batch", "--armor", "--detach-sign"]
            secret = os.environ.get("PGP_PASSPHRASE")
            if secret:
                command.extend(["--pinentry-mode", "loopback", "--passphrase-fd", "0"])
            subprocess.run([*command, dest], input=secret.encode() if secret else None, check=True)
            subprocess.run(["gpg", "--batch", "--verify", str(dest) + ".asc", dest], check=True)
            # Central requires both legacy checksum sidecars in addition to signatures.
            data = dest.read_bytes()
            for algorithm in ("md5", "sha1"):
                value = hashlib.new(algorithm, data, usedforsecurity=False).hexdigest()
                dest.with_name(dest.name + "." + algorithm).write_text(value, encoding="ascii")
        bundle = Path(tmp) / "central-bundle.zip"
        subprocess.run(["java", "--limit-modules", "java.base", "-cp", OUT / "dist/onion.jar",
                        "onion.tools.OnionJar", "cfM", bundle, "-C", stage, "."], check=True)
        return bundle.replace(OUT / bundle.name)


def post(endpoint, params, body=b"", content_type="application/octet-stream"):
    credentials = os.environ["CENTRAL_USERNAME"] + ":" + os.environ["CENTRAL_PASSWORD"]
    token = base64.b64encode(credentials.encode()).decode("ascii")
    connection = HTTPSConnection("central.sonatype.com", timeout=180)
    try:
        connection.request("POST", "/api/v1/publisher/" + endpoint + "?" + urlencode(params),
                           body, {"Authorization": "Bearer " + token, "Content-Type": content_type})
        response = connection.getresponse()
        if not 200 <= response.status < 300:
            raise SystemExit(f"Central {endpoint} returned HTTP {response.status}")
        return response.read().decode().strip()
    finally:
        connection.close()


def upload(bundle, version, automatic):
    boundary = uuid4().hex
    prefix = (f'--{boundary}\r\nContent-Disposition: form-data; name="bundle"; filename="central-bundle.zip"\r\n'
              'Content-Type: application/octet-stream\r\n\r\n')
    body = prefix.encode() + bundle.read_bytes() + f"\r\n--{boundary}--\r\n".encode()
    mode = "AUTOMATIC" if automatic else "USER_MANAGED"
    deployment = post("upload", {"name": "Onion " + version, "publishingType": mode},
                      body, "multipart/form-data; boundary=" + boundary)
    print(f"Central deployment {deployment} ({mode})", flush=True)
    deadline = time.monotonic() + 1800
    while time.monotonic() < deadline:
        result = json.loads(post("status", {"id": deployment}))
        state = result["deploymentState"]
        if state == "PUBLISHED" or (state == "VALIDATED" and not automatic):
            print(state)
            return
        if state == "FAILED":
            raise SystemExit(f"Central validation failed: {result.get('errors')}")
        time.sleep(10)
    raise SystemExit(f"Check Central deployment {deployment} before retrying")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("operation", choices=["version", "bundle", "upload"])
    parser.add_argument("tag")
    args = parser.parse_args()
    os.chdir(ROOT)
    version = release_version(args.tag)
    if args.operation == "version":
        print(version)
        return
    subprocess.run([sys.executable, "build.py", "maven", "--version", version], check=True)
    release_version(args.tag)
    bundle = sign_bundle(version)
    print(bundle)
    if args.operation == "upload":
        upload(bundle, version, os.getenv("CENTRAL_AUTO_RELEASE") == "true")


if __name__ == "__main__":
    main()
