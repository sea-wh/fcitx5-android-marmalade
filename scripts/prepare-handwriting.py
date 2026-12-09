#!/usr/bin/env python3
"""Fetch the pinned LGPL-2.1 Tegaki model without including it in Git history."""
from pathlib import Path
import hashlib
import shutil
import tarfile
import urllib.request

ROOT = Path(__file__).resolve().parent.parent
ARCHIVE = ROOT / "artifacts/handwriting-research/tegaki-zh.tar.gz"
DEST = ROOT / "app/src/main/assets/handwriting/handwriting-zh_CN.model"
URL = "https://deb.debian.org/debian/pool/main/t/tegaki-zinnia-simplified-chinese/tegaki-zinnia-simplified-chinese_0.3.orig.tar.gz"
ARCHIVE_SHA = "63f29e7d7c7a71e94ab003353924304ab2a870a8e220a77800cf984c0620d41f"
MODEL_SHA = "e16153d1ff267cd479aea260d6f71a3edda8b4ba06db2d121513adda65a4449e"

def valid(path, sha):
    if not path.is_file():
        return False
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest() == sha

def main():
    if valid(DEST, MODEL_SHA):
        print("Handwriting model verified")
        return
    ARCHIVE.parent.mkdir(parents=True, exist_ok=True)
    if not valid(ARCHIVE, ARCHIVE_SHA):
        opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
        temp = ARCHIVE.with_suffix(".download")
        try:
            with opener.open(URL, timeout=60) as response, temp.open("wb") as out:
                shutil.copyfileobj(response, out)
            if not valid(temp, ARCHIVE_SHA):
                raise RuntimeError("Unexpected handwriting archive checksum")
            temp.replace(ARCHIVE)
        finally:
            temp.unlink(missing_ok=True)
    DEST.parent.mkdir(parents=True, exist_ok=True)
    tmp = DEST.with_suffix(".tmp")
    try:
        with tarfile.open(ARCHIVE) as archive:
            entries = [m for m in archive.getmembers()
                       if m.isfile() and m.name.endswith("/handwriting-zh_CN.model")]
            if len(entries) != 1 or entries[0].size != 26834816:
                raise RuntimeError("Unexpected handwriting model entry")
            with archive.extractfile(entries[0]) as stream, tmp.open("wb") as out:
                shutil.copyfileobj(stream, out)
        if not valid(tmp, MODEL_SHA):
            raise RuntimeError("Unexpected model checksum")
        tmp.replace(DEST)
    finally:
        tmp.unlink(missing_ok=True)
    print("Handwriting model installed and verified")

if __name__ == "__main__":
    main()
