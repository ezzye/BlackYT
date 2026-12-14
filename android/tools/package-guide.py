#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Build or verify the self-contained Android guide using local files only."""

import argparse
import base64
import json
import re
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
DOCS = ROOT / "android/docs"
COPIES = (ROOT / "README.html", DOCS / "native-android.html",
          ROOT / "website/BlackYT-Android-Guide.html")


def embed_image(match):
    relative_path = match.group(1)
    path = (ROOT / relative_path).resolve()
    directories = ((ROOT / "docs/images").resolve(), (DOCS / "images").resolve())
    if path.parent not in directories or path.suffix != ".png":
        raise ValueError("Expected a local documentation PNG")
    data = path.read_bytes()
    if not data.startswith(b"\x89PNG\r\n\x1a\n"):
        raise ValueError(f"Invalid PNG: {relative_path}")
    return "data:image/png;base64," + base64.b64encode(data).decode("ascii")


def render():
    gradle = (ROOT / "android/app/build.gradle").read_text(encoding="utf-8")
    version = re.search(r"versionName\s+'([0-9.]+)-native'", gradle)
    code = re.search(r"versionCode\s+(\d+)", gradle)
    if not version or not code:
        raise ValueError("Expected a numbered native release in app/build.gradle")
    tag = "v" + version.group(1)
    info = json.loads((DOCS / f"verification-{tag}.json").read_text(encoding="utf-8"))
    if info["tag"] != tag or str(info["versionCode"]) != code.group(1):
        raise ValueError("Verification record differs from build.gradle")
    for key in ("sha256", "signerSha256"):
        if not re.fullmatch(r"[0-9a-f]{64}", info[key]):
            raise ValueError(f"Invalid digest for {key}")
    guide = (DOCS / "guide.html.in").read_text(encoding="utf-8")
    for key, value in {
        "tag": tag,
        "code": code.group(1),
        "apkHash": info["sha256"],
        "signer": info["signerSha256"],
        "size": f'{info["bytes"] / 1_000_000:.2f}',
    }.items():
        guide = guide.replace("{{" + key + "}}", value)
    guide = re.sub(r"\{\{image:([a-zA-Z0-9./-]+)\}\}", embed_image, guide)
    if "{{" in guide or re.search(r'<(?:script|img)\b[^>]*\bsrc="(?!data:image/png;)', guide):
        raise ValueError("Resolve all placeholders and embed all assets")
    return guide.encode("utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="report stale copies without writing")
    args = parser.parse_args()
    contents = render()
    stale = []
    for path in COPIES:
        if args.check:
            if not path.is_file() or path.read_bytes() != contents:
                stale.append(str(path.relative_to(ROOT)))
        else:
            path.write_bytes(contents)
    if stale:
        raise SystemExit("Regenerate the offline guide: " + ", ".join(stale))
    print("Verified" if args.check else "Wrote", len(COPIES), "copies of", len(contents), "bytes")


if __name__ == "__main__":
    main()
