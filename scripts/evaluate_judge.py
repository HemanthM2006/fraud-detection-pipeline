"""Measure what the AI judge adds: replay held-out ICFD-31k calls through the app's exact CallSession logic
(strict policy) twice - without the judge (ensemble + rules + turn model, the current app) and with it.

Calls: held-out NORMAL test calls (same partition as the notebooks), official TEST scam calls, and CROSS-DOMAIN
(scam types never seen in training). The judge uses the real Groq API; when the free per-minute quota is busy the
script waits (as a real call, which is much slower, would never hit it) so every judgement it would make is made.
Usage: python scripts/evaluate_judge.py [n_normal n_scam n_cross] [--resume]       (default 20 10 6; uses the GPU if available)
"""
import json
import sys
import time
from pathlib import Path

import numpy as np
import pandas as pd
import pyarrow.parquet as pq
import torch

ROOT = Path(__file__).resolve().parents[1]
sys.path[:0] = [str(ROOT / "src"), str(ROOT / "scripts")]
from build_turn_dataset import NORMAL, partition  # noqa: E402
from fraud_detector import CallSession, FraudDetector  # noqa: E402
from llm_judge import GroqJudge  # noqa: E402
from turn_model import TurnIntentModel  # noqa: E402

CHUNKS = ROOT / "data" / "icfd-31k" / "streaming_chunks"
ENS_CFG = ROOT / "outputs" / "models" / "hinglish_transformer_ensemble" / "finetuned_transformer_config.json"
TURN_CFG = ROOT / "outputs" / "models" / "turn_intent_model" / "turn_model_config.json"
OUT = ROOT / "outputs" / "experiments"
COLS = ["conversation_uid", "case_type", "domain", "chunk_timestamp", "final_verdict", "cumulative_text",
        "cumulative_audio_analysis_json"]
SEED = 7


class PatientJudge:
    """Wraps GroqJudge for offline replay: waits out the free per-minute quota instead of skipping."""
    def __init__(self, judge):
        self.j, self.calls, self.waited = judge, 0, 0.0

    @property
    def last_status(self):
        return self.j.last_status

    def check_call(self, text):
        for _ in range(60):
            hits = self.j.check_call(text)
            if self.j.last_status != "rate_limited":
                self.calls += self.j.last_status == "ok"
                return hits
            time.sleep(5)
            self.waited += 5
        return []


def sample_calls(n_normal, n_scam, n_cross):
    tr = pq.read_table(sorted(CHUNKS.glob("train-*.parquet")), columns=["conversation_uid", "case_type"]).to_pandas()
    tr["case"] = tr.case_type.fillna("").astype(str).str.replace("_", " ").str.strip()
    _, _, hold_test = partition(tr)
    rng = np.random.default_rng(SEED)
    normal_uids = rng.choice(sorted(hold_test), n_normal, replace=False)
    test = pq.read_table(sorted(CHUNKS.glob("test-*.parquet")), columns=["conversation_uid"]).to_pandas()
    scam_uids = rng.choice(sorted(test.conversation_uid.unique()), n_scam, replace=False)
    cross = pq.read_table(sorted(CHUNKS.glob("cross_domain-*.parquet")), columns=["conversation_uid"]).to_pandas()
    cross_uids = rng.choice(sorted(cross.conversation_uid.unique()), n_cross, replace=False)
    parts = [pq.read_table(sorted(CHUNKS.glob("train-*.parquet")), columns=COLS,
                           filters=[("conversation_uid", "in", list(normal_uids))]).to_pandas().assign(group="test_normal"),
             pq.read_table(sorted(CHUNKS.glob("test-*.parquet")), columns=COLS,
                           filters=[("conversation_uid", "in", list(scam_uids))]).to_pandas().assign(group="test_scam"),
             pq.read_table(sorted(CHUNKS.glob("cross_domain-*.parquet")), columns=COLS,
                           filters=[("conversation_uid", "in", list(cross_uids))]).to_pandas().assign(group="cross_scam")]
    df = pd.concat(parts, ignore_index=True).sort_values(["conversation_uid", "chunk_timestamp"], kind="stable")
    df["case"] = df.case_type.fillna("").astype(str).str.replace("_", " ").str.strip()
    df["cumulative_text"] = df.cumulative_text.fillna("").astype(str)
    df["cumulative_audio_analysis_json"] = df.cumulative_audio_analysis_json.fillna("{}").astype(str)
    df.loc[(df.group == "test_scam") & df.case.isin(NORMAL), "group"] = "test_normal"   # official test has a few normals
    return df.reset_index(drop=True)


def replay(g, scores, policy, det, turn, judge):
    cs = CallSession(det, policy=policy, intent_checker=turn, judge=judge)
    first_review = None
    for i, (ts, txt) in enumerate(zip(g.chunk_timestamp.astype(float), g.cumulative_text)):
        st = cs.apply_rules(cs.update_score(scores[i], ts), txt)
        if st["level"] != "NORMAL" and first_review is None:
            first_review = ts
    y = (g.final_verdict.fillna("NO").astype(str).str.strip().str.upper() == "YES").to_numpy()
    flip = float(g.chunk_timestamp.to_numpy()[y.argmax()]) if y.any() else None
    j = [h for h in cs.rule_hits if h["rule"].startswith("J")]
    return {"level": "ALERT" if cs.alerted else ("REVIEW" if first_review is not None else "NORMAL"),
            "first_alert_ts": cs.first_alert_ts, "alert_source": cs.alert_source, "label_flip_ts": flip,
            "judge_level": j[0]["level"] if j else None, "judge_reason": j[0]["reason"] if j else None}


def main():
    n_normal, n_scam, n_cross = (int(a) for a in ([a for a in sys.argv[1:] if a.isdigit()][:3] or (20, 10, 6)))
    t0 = time.time()
    dev = "cuda:0" if torch.cuda.is_available() else "cpu"
    det = FraudDetector(str(ENS_CFG), device=dev)
    turn = TurnIntentModel(str(TURN_CFG), device=dev)
    raw = GroqJudge.from_env(ROOT)
    if raw is None:
        sys.exit("GROQ_API_KEY not set (.env) - nothing to evaluate")
    judge = PatientJudge(raw)
    policy = det.config["alert_policy_strict"]
    df = sample_calls(n_normal, n_scam, n_cross)
    print(df.drop_duplicates("conversation_uid").group.value_counts().to_dict(), "| chunks", len(df), "| device", dev, flush=True)
    rows, per_call = [], OUT / "judge_eval_per_call.csv"
    if "--resume" in sys.argv and per_call.exists():        # same seed -> same calls: keep the ones already done
        rows = pd.read_csv(per_call).to_dict("records")
        rows = [r for r in rows if r["conversation_uid"] in set(df.conversation_uid)]
        print(f"resuming: {len(rows)} calls already evaluated", flush=True)
    done = {r["conversation_uid"] for r in rows}
    for k, (uid, g) in enumerate(df.groupby("conversation_uid", sort=False)):
        if uid in done:
            continue
        g = g.reset_index(drop=True)
        scores = det.score(g.cumulative_text.tolist(), g.cumulative_audio_analysis_json.tolist(), g.chunk_timestamp.astype(float).tolist())
        base = replay(g, scores, policy, det, turn, None)
        withj = replay(g, scores, policy, det, turn, judge)
        rows.append({"conversation_uid": uid, "group": g.group.iloc[0], "case": g.case.iloc[0], "domain": g.domain.iloc[0],
                     **{f"base_{a}": b for a, b in base.items() if a != "label_flip_ts"},
                     **{f"judge_{a}": b for a, b in withj.items()}})
        r = rows[-1]
        print(f"[{k + 1}] {r['group']:11s} {r['case'][:22]:22s} base={r['base_level']:6s} +judge={r['judge_level']:6s} "
              f"judge_hit={r['judge_judge_level']} | {judge.calls} judge calls, {(time.time() - t0) / 60:.1f} min", flush=True)
        pd.DataFrame(rows).to_csv(OUT / "judge_eval_per_call.csv", index=False)

    res = pd.DataFrame(rows)
    summary = {"calls": res.group.value_counts().to_dict(), "policy": "strict", "judge_model": raw.model,
               "judge_requests": judge.calls, "minutes": round((time.time() - t0) / 60, 1)}
    for grp, g in res.groupby("group"):
        s = {}
        for setup in ("base", "judge"):
            al = g[f"{setup}_level"] == "ALERT"
            s[setup] = {"alert_rate": round(float(al.mean()), 3), "alert_or_review_rate": round(float((g[f"{setup}_level"] != "NORMAL").mean()), 3),
                        "median_first_alert_s": float(g.loc[al, f"{setup}_first_alert_ts"].median()) if al.any() else None}
        s["newly_alerted_by_judge"] = int(((g.base_level != "ALERT") & (g.judge_level == "ALERT")).sum())
        both = (g.base_level == "ALERT") & (g.judge_level == "ALERT")
        earlier = (g.base_first_alert_ts - g.judge_first_alert_ts)[both]
        s["alerted_earlier_with_judge"] = int((earlier > 0).sum())
        s["median_seconds_earlier"] = float(earlier[earlier > 0].median()) if (earlier > 0).any() else None
        if grp == "test_normal":
            fa = g[(g.base_level != "ALERT") & (g.judge_level == "ALERT")]
            s["new_false_alarms"] = [{"case": c, "domain": d, "reason": r} for c, d, r in zip(fa.case, fa.domain, fa.judge_judge_reason)]
        summary[grp] = s
    (OUT / "judge_eval.json").write_text(json.dumps(summary, indent=2, ensure_ascii=False, default=str), encoding="utf-8")
    print(json.dumps(summary, indent=1, ensure_ascii=False, default=str))


if __name__ == "__main__":
    main()
