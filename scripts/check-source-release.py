#!/usr/bin/env python3
"""Read-only source release preflight; not a complete security or license audit."""
from pathlib import Path, PurePosixPath
import hashlib
import re
import subprocess
import sys

ROOT = Path(__file__).resolve().parent.parent
MAX_BYTES = 100 * 1024 * 1024
PATCHES = (
    ("lib/libime/src/main/cpp/libime", "libime-t9.patch"),
    ("lib/fcitx5-chinese-addons/src/main/cpp/fcitx5-chinese-addons",
     "fcitx5-chinese-addons-t9.patch"),
)
MODELS = {
    "granite/formatter.int8.onnx": "3e311315fa95d393d417192d9a9e32c7ce2c56d0b1b2b3cfad51ab3b174e265e",
    "turn/smart-turn-v3.2-cpu.onnx": "2bb026316b14a660486a75b1733cd3fbab8c2fd0314dc9af7be49f8cca967e4f",
    "vad/silero_vad.onnx": "9e2449e1087496d8d4caba907f23e0bd3f78d91fa552479bb9c23ac09cbb1fd6",
}
FORBIDDEN = re.compile(
    r"(^|/)(?:local\.properties|keystore\.properties|secrets\.properties|"
    r"google-services\.json|\.env(?:\..*)?|.*\.(?:apk|aab|jks|keystore|p12|pfx|pem|key|log|hprof|dmp))$",
    re.I,
)

def git(*args, cwd=ROOT):
    return subprocess.check_output(["git", *args], cwd=cwd)

def nul_paths(data):
    return [part for part in data.decode("utf-8").split("\0") if part]

def main():
    errors = []
    index = {}
    for record in nul_paths(git("ls-files", "--stage", "-z")):
        metadata, name = record.split("\t", 1)
        mode, _, stage = metadata.split()
        if stage != "0":
            errors.append(f"Unmerged index entry: {name}")
        index[name] = mode
    new = set(nul_paths(git("ls-files", "--others", "--exclude-standard", "-z")))
    deleted = set(nul_paths(git("ls-files", "--deleted", "-z")))
    paths = (set(index) | new) - deleted
    total = count = largest = 0
    for name in sorted(paths):
        if index.get(name) == "160000":
            continue
        path = ROOT / name
        if FORBIDDEN.search(name) and PurePosixPath(name).name != ".env.example":
            errors.append(f"Local/sensitive/generated file candidate: {name}")
        if name.startswith(("artifacts/", ".local/", "local-backup/")) or name == "app/src/main/assets/handwriting/handwriting-zh_CN.model":
            errors.append(f"Unexpected generated asset: {name}")
        if path.is_symlink():
            # Source symlinks are not followed, avoiding access outside the repository.
            continue
        if not path.is_file():
            errors.append(f"Missing/non-file source candidate: {name}")
            continue
        size = path.stat().st_size
        total += size
        count += 1
        largest = max(largest, size)
        if size >= MAX_BYTES:
            errors.append(f"File exceeds source upload limit: {name} ({size} bytes)")
    print(f"Source candidates: {count}; total bytes: {total}; largest file: {largest}", flush=True)
    for sub, patch in PATCHES:
        expected = (ROOT / "patches" / patch).read_bytes().replace(b"\r\n", b"\n")
        actual = git("diff", "--binary", "HEAD", cwd=ROOT / sub).replace(b"\r\n", b"\n")
        if actual and actual != expected:
            errors.append(f"Native working changes differ from saved patch: {patch}")
    subprocess.run([sys.executable, str(ROOT / "scripts/apply-native-patches.py"), "--check"],
                   cwd=ROOT, check=True)
    for relative, expected in MODELS.items():
        path = ROOT / "marmalade-stt/src/main/assets" / relative
        if not path.is_file() or hashlib.sha256(path.read_bytes()).hexdigest() != expected:
            errors.append(f"Bundled model checksum mismatch: {relative}")
    for line in git("submodule", "status", "--recursive").decode("utf-8", errors="replace").splitlines():
        if line.startswith(("-", "+", "U")):
            errors.append(f"Uninitialized, divergent, or conflicted submodule: {line}")
    if git("rev-parse", "--is-shallow-repository").strip() == b"true":
        print("NOTICE: shallow repository; resolve history before pushing to a new remote.")
    if errors:
        for error in errors:
            print(error, file=sys.stderr)
        return 1
    print("PASS: source candidate scope, native patch state and bundled model checksums.")
    return 0

if __name__ == "__main__":
    sys.exit(main())
