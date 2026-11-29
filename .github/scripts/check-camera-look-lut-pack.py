#!/usr/bin/env python3
"""Fail the APK build unless the licensed, encrypted CLU1 LUT pack is bundled."""
from hashlib import sha256
from pathlib import Path
import sys

ASSET = Path("CamUI-src/app/src/main/assets/camera_look_lut_pack.aes")
EXPECTED_SHA256 = "7202edf32341323af17ca850a407eaa3689c956fd89c9b9575073334cc1377a5"

def main() -> int:
    if not ASSET.is_file():
        print(f"ERROR: required licensed asset is missing: {ASSET}", file=sys.stderr)
        return 1
    data = ASSET.read_bytes()
    actual = sha256(data).hexdigest()
    if actual != EXPECTED_SHA256:
        print("ERROR: encrypted LUT pack checksum mismatch.", file=sys.stderr)
        print(f"expected={EXPECTED_SHA256}", file=sys.stderr)
        print(f"actual={actual}", file=sys.stderr)
        return 1
    if len(data) <= 33 or data[:5] != b"FJLT1":
        print("ERROR: encrypted LUT pack header is invalid.", file=sys.stderr)
        return 1
    print(f"Licensed encrypted camera-look LUT pack verified: {len(data)} bytes.")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
