"""Prepare the Kaggle upload for the turn-level model: add row_id to turns.parquet and pick the turns to paraphrase.

paraphrase_sources.parquet (row_id, group, label, role, case, text):
  train       : every TRAIN request turn + the same number of label-0 turns (70 % normal, 30 % scam openings), so
                both classes get rewritten in the same styles and style alone cannot reveal the label
  val_robust  : 400 request + 400 label-0 VALIDATION turns
  test_robust : 500 request + 500 label-0 TEST turns (never trained on -> robustness test in the notebook)
The paraphrases themselves are made on Kaggle by scripts/kaggle_paraphrase_turns.py.
Usage: python scripts/prepare_paraphrase_sources.py data/turns/turns.parquet data/turns/kaggle_upload
"""
import json
import sys
from pathlib import Path

import pandas as pd

SEED = 42
COLS = ["row_id", "group", "label", "role", "case", "text"]
METADATA = {
    "title": "ICFD31k caller turns (private)",
    "id": "hemanthm2006/icfd31k-caller-turns",
    "licenses": [{"name": "other"}],
    "description": "Private: caller-turn dataset derived from ICFD-31k (labels from per-chunk verdict flips) + list of "
                   "turns to paraphrase. Defensive research use only.",
}


def pick_sources(turns):
    tr = turns[turns.split == "train"]
    req = tr[tr.label == 1]
    n_norm = int(round(0.7 * len(req)))
    zeros = pd.concat([tr[tr.role == "normal"].sample(n_norm, random_state=SEED),
                       tr[tr.role == "scam_opening"].sample(len(req) - n_norm, random_state=SEED)])
    parts = [pd.concat([req, zeros]).assign(group="train")]
    for split, group, n in (("val", "val_robust", 400), ("test", "test_robust", 500)):
        d = turns[turns.split == split]
        parts.append(pd.concat([d[d.label == 1].sample(n, random_state=SEED),
                                d[d.label == 0].sample(n, random_state=SEED)]).assign(group=group))
    return pd.concat(parts, ignore_index=True)[COLS]


if __name__ == "__main__":
    turns_path, out_dir = Path(sys.argv[1]), Path(sys.argv[2])
    out_dir.mkdir(parents=True, exist_ok=True)
    turns = pd.read_parquet(turns_path)
    turns["row_id"] = range(len(turns))
    src = pick_sources(turns)
    turns.to_parquet(out_dir / "turns.parquet", index=False)
    src.to_parquet(out_dir / "paraphrase_sources.parquet", index=False)
    (out_dir / "dataset-metadata.json").write_text(json.dumps(METADATA, indent=2), encoding="utf-8")
    print(src.groupby(["group", "label", "role"]).size().to_string())
