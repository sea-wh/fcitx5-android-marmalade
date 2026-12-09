#!/usr/bin/env python3
"""Apply the fork's native T9 changes to the pinned upstream submodules.

Run from any directory. Requires Git and initialized submodules.
A dirty submodule is accepted only when its patch is already applied.
"""
from pathlib import Path
import argparse
import subprocess
import sys

ROOT = Path(__file__).resolve().parent.parent
PATCHES = (
    ("lib/libime/src/main/cpp/libime", "ecd23795ff7ea63a55a1b88fc4767946b999e102", "libime-t9.patch"),
    ("lib/fcitx5-chinese-addons/src/main/cpp/fcitx5-chinese-addons",
     "19f06898581419d3e4d37492f33a14e841e2680e", "fcitx5-chinese-addons-t9.patch"),
)

def git(path, *args, check=True):
    return subprocess.run(["git", "-C", str(path), *args], check=check,
                          stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Check without changing any files.")
    args = parser.parse_args()
    pending = []
    for relative, expected_head, filename in PATCHES:
        path = ROOT / relative
        patch = ROOT / "patches" / filename
        if not (path / ".git").exists() or not patch.is_file():
            raise RuntimeError(f"Missing initialized submodule or patch: {relative}; {filename}")
        actual = git(path, "rev-parse", "HEAD").stdout.strip()
        if actual != expected_head:
            raise RuntimeError(f"{relative}: expected {expected_head}, found {actual}")
        if git(path, "apply", "--reverse", "--check", str(patch), check=False).returncode == 0:
            print(f"Already applied: {filename}")
            continue
        if git(path, "status", "--porcelain").stdout.strip():
            raise RuntimeError(f"{relative}: local changes detected; refusing to overwrite")
        git(path, "apply", "--check", str(patch))
        pending.append((path, patch))
        print(f"Applicable: {filename}")
    if not args.check:
        for path, patch in pending:
            git(path, "apply", str(patch))
            print(f"Applied: {patch.name}")

if __name__ == "__main__":
    try:
        main()
    except (RuntimeError, OSError, subprocess.CalledProcessError) as exc:
        print(f"Native patch error: {exc}", file=sys.stderr)
        if isinstance(exc, subprocess.CalledProcessError):
            print(exc.stderr, file=sys.stderr)
        sys.exit(1)
