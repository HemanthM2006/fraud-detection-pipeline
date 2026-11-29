"""Build the turn-level dataset: one row per CALLER turn, labelled from ICFD-31k's per-chunk verdicts.

label 1 ("request")      : caller turn(s) that first appear in the chunk where a scam call's verdict flips NO -> YES
label 0 ("normal")       : every caller turn of a genuinely normal call (Clear Normal / Ambiguous but Ultimately Normal)
label 0 ("scam_opening") : caller turns of a scam call before the flip (harmless-sounding openings)
excluded                 : scam turns after the flip (mixed pressure / filler) and scam-scenario calls that never flip

Splits use the same call partition as the notebooks (seed 42 head split, seed 43 held-out normals), so
train / head / val / test never share a call.
Usage: python scripts/build_turn_dataset.py <streaming_chunks_dir> <out.parquet>
"""
import sys
from pathlib import Path

import numpy as np
import pandas as pd
import pyarrow.parquet as pq

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "src"))
from scam_rules import caller_lines  # noqa: E402

NORMAL = {"Clear Normal", "Ambiguous but Ultimately Normal"}
COLS = ["conversation_uid", "case_type", "domain", "chunk_timestamp", "final_verdict", "cumulative_text"]


def partition(train_meta):
    uids = np.array(sorted(train_meta["conversation_uid"].unique()))
    perm = np.random.default_rng(42).permutation(uids)
    head = set(perm[: int(round(0.10 * len(perm)))])
    normal = set(train_meta.loc[train_meta["case"].isin(NORMAL), "conversation_uid"])
    rest = np.array(sorted(u for u in normal if u not in head))
    hold = np.random.default_rng(43).permutation(rest)[: int(round(0.15 * len(rest)))]
    return head, set(hold[: len(hold) // 2]), set(hold[len(hold) // 2:])


def turns_of_call(g):
    """[(turn_index, final_text, first_chunk_index, first_ts)] for the caller's turns of one call."""
    texts, ts = g["cumulative_text"].tolist(), g["chunk_timestamp"].to_numpy()
    first = {}
    for ci, txt in enumerate(texts):
        for k, _ in enumerate(caller_lines(txt)):
            first.setdefault(k, ci)
    final = caller_lines(texts[-1])
    return [(k, final[k], first.get(k, len(texts) - 1), float(ts[first.get(k, len(texts) - 1)])) for k in range(len(final))]


def build(chunks_dir):
    d = Path(chunks_dir)
    tr_meta = pq.read_table(sorted(d.glob("train-*.parquet")), columns=["conversation_uid", "case_type"]).to_pandas()
    tr_meta["case"] = tr_meta["case_type"].fillna("").astype(str).str.replace("_", " ").str.strip()
    head, hold_val, hold_test = partition(tr_meta)
    rows = []
    for split_file in ("train", "validation", "test", "cross_domain"):
        files = sorted(d.glob(f"{split_file}-*.parquet"))
        if not files:
            continue
        df = pq.read_table(files, columns=COLS).to_pandas().sort_values(["conversation_uid", "chunk_timestamp"], kind="stable")
        for uid, g in df.groupby("conversation_uid", sort=True):
            case = str(g["case_type"].iloc[0]).replace("_", " ").strip()
            if split_file == "train":
                split = "head" if uid in head else "val" if uid in hold_val else "test" if uid in hold_test else "train"
                if split in ("val", "test") and case not in NORMAL:
                    continue                                   # only held-out NORMAL train calls go to val/test
            else:
                split = {"validation": "val", "test": "test", "cross_domain": "cross"}[split_file]
            y = (g["final_verdict"].fillna("NO").astype(str).str.strip().str.upper() == "YES").to_numpy()
            turns = turns_of_call(g)
            base = {"conversation_uid": uid, "split": split, "case": case, "domain": str(g["domain"].iloc[0])}
            if case in NORMAL:
                for k, text, ci, ts in turns:
                    rows.append({**base, "turn_index": k, "text": text, "first_ts": ts, "flip_ts": None, "role": "normal", "label": 0})
                continue
            if not y.any():
                continue                                       # scam scenario that never turns fraudulent: ambiguous
            flip_ci = int(y.argmax())
            trigger = [t for t in turns if t[2] == flip_ci]
            if not trigger:                                    # flip caused by a later chunk of the same turn
                before = [t for t in turns if t[2] <= flip_ci]
                trigger = before[-1:] if before else []
            trig_k = {t[0] for t in trigger}
            flip_ts = float(g["chunk_timestamp"].to_numpy()[flip_ci])
            for k, text, ci, ts in turns:
                if k in trig_k:
                    rows.append({**base, "turn_index": k, "text": text, "first_ts": ts, "flip_ts": flip_ts, "role": "request", "label": 1})
                elif ci < flip_ci:
                    rows.append({**base, "turn_index": k, "text": text, "first_ts": ts, "flip_ts": flip_ts, "role": "scam_opening", "label": 0})
    out = pd.DataFrame(rows)
    out["text"] = out["text"].astype(str).str.strip()
    return out[out["text"].str.len() >= 2].reset_index(drop=True)


if __name__ == "__main__":
    chunks, out_path = sys.argv[1], sys.argv[2]
    t = build(chunks)
    t.to_parquet(out_path, index=False)
    print(t.groupby(["split", "role"]).size().unstack(fill_value=0))
    print("calls per split:", t.groupby("split")["conversation_uid"].nunique().to_dict())
