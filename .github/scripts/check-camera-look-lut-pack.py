#!/usr/bin/env python3
"""Check that the private-build pipeline injected the authenticated encrypted CLU1 pack."""
from pathlib import Path
import sys

ASSET = Path("CamUI-src/app/src/main/assets/camera_look_lut_pack.aes")
MAGIC = b"FJLT1"
NONCE_BYTES = 12
TAG_BYTES = 16
MIN_PACK_BYTES = 1_000_000

def main() -> int:
    if not ASSET.is_file():
        print(f"ERROR: required licensed asset is missing: {ASSET}", file=sys.stderr)
        return 1
    data = ASSET.read_bytes()
    if len(data) < MIN_PACK_BYTES:
        print(f"ERROR: encrypted camera-look LUT pack is unexpectedly small: {len(data)} bytes.", file=sys.stderr)
        return 1
    if data[:len(MAGIC)] != MAGIC or len(data) <= len(MAGIC) + NONCE_BYTES + TAG_BYTES:
        print("ERROR: encrypted LUT pack header/nonce/ciphertext is invalid.", file=sys.stderr)
        return 1
    print(f"Encrypted camera-look LUT asset is present: {len(data)} bytes.")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
