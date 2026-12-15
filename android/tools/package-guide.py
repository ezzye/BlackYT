#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Build all BRC offline guides from the website template, or check for drift."""

import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess
import sys


ROOT = Path(__file__).resolve().parents[2]
SITE = ROOT / "website"
DOCS = ROOT / "android" / "docs"
COPIES = (ROOT / "README.html", DOCS / "native-android.html")


def match(pattern, text):
    result = re.search(pattern, text)
    if not result:
        raise ValueError(f"Expected {pattern} in Android release configuration")
    return result.group(1)


def check_release():
    gradle = (ROOT / "android/app/build.gradle").read_text(encoding="utf-8")
    version = match(r"versionName\s+'(\d+\.\d+\.\d+)'", gradle)
    code = int(match(r"versionCode\s+(\d+)", gradle))
    package = match(r"applicationId\s+'([^']+)'", gradle)
    tag = "v" + version
    record = DOCS / f"verification-{tag}.json"
    info = json.loads(record.read_text(encoding="utf-8"))
    expected = {"versionName": version, "versionCode": code, "tag": tag,
                "applicationId": package,
                "storeApk": f"https://apps.streamit2.me/fdroid/repo/{package}_{code}.apk"}
    for key, value in expected.items():
        if info[key] != value:
            raise ValueError(f"Stale {key} in {record.name}")
    for key in ("sha256", "signerSha256", "repositoryFingerprint"):
        if not re.fullmatch(r"[a-fA-F0-9]{64}", info[key]):
            raise ValueError(f"Bad {key} in {record.name}")
    for page in (SITE / "guide-source/guide.html", SITE / "index.html"):
        text = page.read_text(encoding="utf-8")
        for key in ("file", "storeApk", "sha256", "signerSha256", "storeRepository"):
            if info[key] not in text:
                raise ValueError(f"Missing release {key} in {page.name}")
    return info, record


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Check without writing files")
    args = parser.parse_args()
    info, record = check_release()
    command = [sys.executable, str(SITE / "guide-source/build.py")]
    if args.check:
        command.append("--check")
    subprocess.run(command, check=True)
    guide = SITE / "BRC-Android-Guide.html"
    data = guide.read_bytes()
    manifest = {"file": guide.name, "bytes": len(data), "sha256": hashlib.sha256(data).hexdigest()}
    if info.get("guide") != manifest:
        if args.check:
            raise ValueError(f"Guide checksum or size differs in {record.name}")
        info["guide"] = manifest
        record.write_text(json.dumps(info, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    for path in COPIES:
        if not path.is_file() or path.read_bytes() != data:
            if args.check:
                raise ValueError(f"Stale guide copy in {path.relative_to(ROOT)}")
            path.write_bytes(data)
    print("Offline copies agree with the website and Android release record.")


if __name__ == "__main__":
    main()
