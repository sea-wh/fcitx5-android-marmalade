"""Validate the optional LibIME text lexicon (structure, not decoding accuracy)."""
from pathlib import Path
import math
import re
import sys

path = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parents[1] / "dictionaries/everyday-work.txt"
seen = set()
for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
    fields = line.split()
    if len(fields) != 3:
        raise SystemExit(f"{path}:{number}: expected word, pinyin, score")
    word, pinyin, score = fields
    if not re.fullmatch(r"[\u3400-\u9fff]+", word):
        raise SystemExit(f"{path}:{number}: invalid Chinese phrase")
    syllables = pinyin.split("'")
    if len(syllables) != len(word) or not all(re.fullmatch(r"[a-z]{1,6}", s) for s in syllables):
        raise SystemExit(f"{path}:{number}: syllable/character mismatch")
    if not math.isfinite(float(score)) or float(score) > 0:
        raise SystemExit(f"{path}:{number}: invalid score")
    key = (word, pinyin)
    if key in seen:
        raise SystemExit(f"{path}:{number}: duplicate entry")
    seen.add(key)
if not seen:
    raise SystemExit("Empty dictionary")
print(f"Validated {len(seen)} unique dictionary entries: {path.name}")
