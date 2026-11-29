"""Replay held-out calls through CallSession with different layer combinations (does the turn model help?).

Calls: official TEST split (4,499 scam calls) + the 1,014 held-out normal TRAIN calls (same partition as the notebooks)
+ the 1,000 cross-domain calls (unseen scam types). Every chunk is scored ONCE by the ensemble (GPU, both T4s), every
caller turn the app would check is scored ONCE by the turn model, then each setup is simulated with the exact app code
(CallSession.update_score + apply_rules):
  E    ensemble only               ER   ensemble + rules (app before the turn model)
  ERT  ensemble + rules + turn     RT   rules + turn (no ensemble)        T   turn model only
E / ER / ERT are run with both alert policies (default, strict); the app uses strict.
Usage (local paths, small sample):  SMOKE=1 python scripts/compare_layers.py
On Kaggle the paths are found under /kaggle/input (see scripts/build_compare_kernel.py).
"""
import json
import os
import sys
import threading
import time
from pathlib import Path

import numpy as np
import pandas as pd
import pyarrow.parquet as pq
import torch

SMOKE = os.environ.get("SMOKE") == "1"
KAGGLE = Path("/kaggle/input").exists()
ROOT = Path(os.environ.get("REPO_ROOT", Path(__file__).resolve().parents[1]))
OUT = Path("/kaggle/working") if KAGGLE else ROOT / "outputs" / "experiments"
sys.path[:0] = [str(ROOT / "src"), str(ROOT / "scripts")]
import scam_rules  # noqa: E402
from build_turn_dataset import NORMAL, partition  # noqa: E402
from fraud_detector import CallSession, FraudDetector  # noqa: E402
from turn_model import TurnIntentModel  # noqa: E402


def find(pattern, local):
    if KAGGLE:
        hits = sorted(Path("/kaggle/input").rglob(pattern))
        assert hits, pattern
        return hits[0]
    return ROOT / local


def ensemble_config():
    """Local: the repo config. Kaggle: rebuild the repo layout (weights/, pca_heads/) with symlinks to the dataset."""
    cfg_path = ROOT / "outputs" / "models" / "hinglish_transformer_ensemble" / "finetuned_transformer_config.json"
    if not KAGGLE:
        return cfg_path
    ds = find("finetuned_transformer_pca_head_seed1234.joblib", "").parent
    ens = Path("/kaggle/working/ens")
    for m in json.loads(cfg_path.read_text(encoding="utf-8"))["members"]:
        for rel, src in ((m["weights_dir"], ds / "finetuned_transformer" / Path(m["weights_dir"]).name),
                         (m["head"], ds / Path(m["head"]).name)):
            dst = ens / rel
            dst.parent.mkdir(parents=True, exist_ok=True)
            if not dst.exists():
                dst.symlink_to(src, target_is_directory=src.is_dir())
    (ens / "config.json").write_text(cfg_path.read_text(encoding="utf-8"), encoding="utf-8")
    return ens / "config.json"


COLS = ["conversation_uid", "case_type", "chunk_timestamp", "cumulative_text", "cumulative_audio_analysis_json"]


def load_calls():
    test_dir = find("test-00000-of-00008.parquet", "data/icfd-31k/streaming_chunks/x").parent
    cross_dir = find("cross_domain-00000-of-00002.parquet", "data/icfd-31k/streaming_chunks/x").parent
    tr_files = sorted(test_dir.glob("train-*.parquet")) or sorted(Path("/kaggle/input").rglob("train-*.parquet"))
    tr_meta = pq.read_table(tr_files, columns=["conversation_uid", "case_type"]).to_pandas()
    tr_meta["case"] = tr_meta["case_type"].fillna("").astype(str).str.replace("_", " ").str.strip()
    _, _, hold_test = partition(tr_meta)
    parts = [pq.read_table(sorted(test_dir.glob("test-*.parquet")), columns=COLS).to_pandas().assign(source="test"),
             pq.read_table(tr_files, columns=COLS, filters=[("conversation_uid", "in", sorted(hold_test))]).to_pandas().assign(source="test"),
             pq.read_table(sorted(cross_dir.glob("cross_domain-*.parquet")), columns=COLS).to_pandas().assign(source="cross")]
    df = pd.concat(parts, ignore_index=True)
    df["case"] = df["case_type"].fillna("").astype(str).str.replace("_", " ").str.strip()
    df["group"] = np.where(df.source == "cross", "cross_scam", np.where(df.case.isin(NORMAL), "test_normal", "test_scam"))
    if SMOKE:
        keep = df.drop_duplicates("conversation_uid").groupby("group", group_keys=False).apply(lambda g: g.sample(min(len(g), 4), random_state=0))
        df = df[df.conversation_uid.isin(set(keep.conversation_uid))]
    df = df.sort_values(["conversation_uid", "chunk_timestamp"], kind="stable").reset_index(drop=True)
    df["cumulative_text"] = df["cumulative_text"].fillna("").astype(str)
    df["cumulative_audio_analysis_json"] = df["cumulative_audio_analysis_json"].fillna("{}").astype(str)
    return df


def ensemble_scores(df, cfg_path):
    n_gpu = torch.cuda.device_count()
    devices = [f"cuda:{i}" for i in range(n_gpu)] or ["cpu"]
    dets = [FraudDetector(str(cfg_path), device=d, batch_size=64 if d != "cpu" else 16) for d in devices]
    scores = np.zeros(len(df), dtype=np.float64)
    shards = np.array_split(np.arange(len(df)), len(dets))
    t0 = time.time()

    def work(det, idx):
        for s in range(0, len(idx), 8192):
            b = idx[s:s + 8192]
            scores[b] = det.score(df.cumulative_text.iloc[b].tolist(), df.cumulative_audio_analysis_json.iloc[b].tolist(),
                                  df.chunk_timestamp.iloc[b].astype(float).tolist())
            print(f"  {det.device}: {s + len(b):,}/{len(idx):,} chunks | {(time.time() - t0) / 60:.1f} min", flush=True)

    threads = [threading.Thread(target=work, args=(d, i)) for d, i in zip(dets, shards)]
    [t.start() for t in threads]
    [t.join() for t in threads]
    del dets
    torch.cuda.empty_cache()
    return scores


class MemoRules:
    """scam_rules with memoised evaluate / caller_lines (the same cumulative text is replayed by every setup)."""
    def __init__(self, active=True):
        self.active, self._ev, self._cl = active, {}, {}
        self.level_of = scam_rules.level_of

    def evaluate(self, text):
        if not self.active:
            return []
        if text not in self._ev:
            self._ev[text] = scam_rules.evaluate(text)
        return self._ev[text]

    def caller_lines(self, text):
        if text not in self._cl:
            self._cl[text] = scam_rules.caller_lines(text)
        return self._cl[text]


def turns_to_score(df, rules):
    """Every caller-turn text the app would send to the turn model (new or changed turns per chunk)."""
    texts = set()
    for _, g in df.groupby("conversation_uid", sort=False):
        seen = {}
        for txt in g.cumulative_text:
            turns = rules.caller_lines(txt)
            texts.update(str(t) for k, t in enumerate(turns) if seen.get(k) != t and str(t).strip())
            seen.update(dict(enumerate(turns)))
    return sorted(texts)


def simulate(df, ens, policy, use_ens, rules, turn):
    rows = []
    for uid, g in df.groupby("conversation_uid", sort=False):
        cs = CallSession(_NoDet, policy=policy, use_rules=True, intent_checker=turn)
        cs.rules = rules
        cs.intents = turn
        max_lvl, first_review = "NORMAL", None
        for i, ts, txt in zip(g.index, g.chunk_timestamp.astype(float), g.cumulative_text):
            st = cs.update_score(ens[i] if use_ens else 0.0, ts)
            st = cs.apply_rules(st, txt)
            lvl = st["level"]
            if lvl != "NORMAL" and first_review is None:
                first_review = ts
            if lvl == "ALERT" or (lvl == "REVIEW" and max_lvl == "NORMAL"):
                max_lvl = lvl
        rows.append({"conversation_uid": uid, "group": g.group.iloc[0], "case": g.case.iloc[0], "level": max_lvl,
                     "first_alert_ts": cs.first_alert_ts, "first_warn_ts": first_review, "alert_source": cs.alert_source,
                     "call_end_ts": float(g.chunk_timestamp.iloc[-1])})
    return pd.DataFrame(rows)


class _NoDet:   # CallSession only reads detector.config when no policy is passed; we always pass one
    config = {}


def summarise(res):
    out = {}
    for grp, g in res.groupby("group"):
        alerted = g[g.level == "ALERT"]
        out[grp] = {"calls": int(len(g)), "alert_rate": round(float((g.level == "ALERT").mean()), 4),
                    "alert_or_review_rate": round(float((g.level != "NORMAL").mean()), 4),
                    "median_first_alert_s": float(alerted.first_alert_ts.median()) if len(alerted) else None,
                    "alert_sources": alerted.alert_source.value_counts().to_dict()}
        if grp == "test_normal":
            for case, c in g.groupby("case"):
                out[grp][f"alert_rate[{case}]"] = round(float((c.level == "ALERT").mean()), 4)
    return out


def delta(a, b):
    """What adding the turn model (b) changes relative to a."""
    m = a.merge(b, on=["conversation_uid", "group"], suffixes=("_a", "_b"))
    out = {}
    for grp, g in m.groupby("group"):
        new_alert = (g.level_a != "ALERT") & (g.level_b == "ALERT")
        both = (g.level_a == "ALERT") & (g.level_b == "ALERT")
        earlier = (g.first_alert_ts_a - g.first_alert_ts_b)[both]
        out[grp] = {"newly_alerted": int(new_alert.sum()), "newly_alerted_rate": round(float(new_alert.mean()), 4),
                    "alerted_earlier": int((earlier > 0).sum()),
                    "median_seconds_earlier_when_earlier": float(earlier[earlier > 0].median()) if (earlier > 0).any() else None}
    return out


def main():
    t0 = time.time()
    df = load_calls()
    print(df.drop_duplicates("conversation_uid").group.value_counts().to_dict(), "| chunks", len(df), flush=True)
    rules, no_rules = MemoRules(True), MemoRules(False)
    turn_cfg = find("turn_model_config.json", "outputs/models/turn_intent_model/turn_model_config.json")
    tm = TurnIntentModel(str(turn_cfg), device="cuda:0" if torch.cuda.is_available() else "cpu", batch_size=128)
    texts = turns_to_score(df, rules)
    print(f"turn model: scoring {len(texts):,} caller-turn texts", flush=True)
    cache = dict(zip(texts, tm.scores(texts)))
    tm.scores = lambda ts: np.array([cache[str(t)] for t in ts], dtype=np.float32)
    print(f"turn model done | {(time.time() - t0) / 60:.1f} min", flush=True)
    ens = ensemble_scores(df, ensemble_config())
    print(f"ensemble done | {(time.time() - t0) / 60:.1f} min", flush=True)
    cfg = json.loads((ROOT / "outputs" / "models" / "hinglish_transformer_ensemble" / "finetuned_transformer_config.json").read_text(encoding="utf-8"))
    policies = {"default": cfg["alert_policy"], "strict": cfg["alert_policy_strict"]}
    report, per_call = {"turn_thresholds": tm.thresholds, "smoke": SMOKE}, []
    for pol_name, pol in policies.items():
        runs = {"E": simulate(df, ens, pol, True, no_rules, None),
                "ER": simulate(df, ens, pol, True, rules, None),
                "ERT": simulate(df, ens, pol, True, rules, tm)}
        if pol_name == "strict":
            runs["RT"] = simulate(df, ens, pol, False, rules, tm)
            runs["T"] = simulate(df, ens, pol, False, no_rules, tm)
        report[pol_name] = {k: summarise(v) for k, v in runs.items()}
        report[pol_name]["ERT_vs_ER"] = delta(runs["ER"], runs["ERT"])
        for k, v in runs.items():
            per_call.append(v.assign(policy=pol_name, setup=k))
        print(f"{pol_name} simulated | {(time.time() - t0) / 60:.1f} min", flush=True)
    name = "layer_comparison" + ("_smoke" if SMOKE else "")
    (OUT / f"{name}.json").write_text(json.dumps(report, indent=2, default=str), encoding="utf-8")
    pd.concat(per_call, ignore_index=True).to_csv(OUT / f"{name}_per_call.csv", index=False)
    rows = []
    for pol_name in policies:
        for setup, s in report[pol_name].items():
            if setup == "ERT_vs_ER":
                continue
            rows.append({"policy": pol_name, "setup": setup,
                         **{f"{g}_{m}": s.get(g, {}).get(m) for g in ("test_normal", "test_scam", "cross_scam")
                            for m in ("alert_rate", "alert_or_review_rate")}})
    print(pd.DataFrame(rows).to_string(index=False))
    print(json.dumps({p: report[p]["ERT_vs_ER"] for p in policies}, indent=1))
    print(f"total {(time.time() - t0) / 60:.1f} min")


if __name__ == "__main__":
    main()
