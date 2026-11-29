"""Build notebooks/hemanth_turn_intent_model.ipynb (turn-level scam-request model).
Re-uses the proven cells of notebooks/hemanth_hinglish_transformer.ipynb (tokenisation, DDP training script,
race-free 2-GPU scoring) and embeds src/turn_model.py so the saved model is verified with the exact app module.
Usage: python scripts/build_turn_notebook.py
"""
import uuid
from pathlib import Path

import nbformat

ROOT = Path(__file__).resolve().parents[1]
src_nb = nbformat.read(ROOT / "notebooks" / "hemanth_hinglish_transformer.ipynb", 4)
code_cells = [c.source for c in src_nb.cells if c.cell_type == "code"]


def find(marker):
    hits = [c for c in code_cells if marker in c]
    assert len(hits) == 1, (marker, len(hits))
    return hits[0]


TOKENIZE = find("def special_token_template")
TRAIN = find("TRAIN_SCRIPT = WORK_DIR")
SCORING = find("def final_linear").split("# Score every UNIQUE text once")[0]
assert "allocate BEFORE the threads start" in SCORING          # race-fixed version
MODULE = (ROOT / "src" / "turn_model.py").read_text(encoding="utf-8")
assert "'''" not in MODULE

cells = []
md = lambda s: cells.append(nbformat.v4.new_markdown_cell(s.strip("\n"), id=uuid.uuid4().hex[:8]))


def code(s, tags=None):
    c = nbformat.v4.new_code_cell(s.strip("\n"), id=uuid.uuid4().hex[:8])
    if tags:
        c.metadata["tags"] = tags
    cells.append(c)


md(r"""
# Turn-Level Scam-Request Model (ICFD-31k) — Hemanth M
**Why:** the main detector reads the whole call so far and learned the *shape* of scripted scam calls. A blunt single
sentence ("Can I get your credit card details?") or a paraphrase without keywords looked normal to it. This model reads
**one caller turn at a time** and answers: *is this sentence a scam request?*

| Step | Choice |
|---|---|
| Labels | From ICFD-31k itself: the caller turn(s) appearing in the chunk where a scam call's verdict flips NO→YES = **request** (1); every caller turn of genuinely normal calls and the opening turns of scam calls = 0 (`scripts/build_turn_dataset.py`) |
| Augmentation | Qwen2.5-7B-Instruct (Apache-2.0) rewrote 5,213 request turns **and** 5,213 normal/opening turns in 3 styles (blunt English, Roman Hinglish, reworded without key words) — same styles for both classes, so style cannot reveal the label |
| Model | `l3cube-pune/hing-roberta` (won the earlier bake-off), fine-tuned on 2× T4 with DDP, lr 1e-5, label smoothing 0.1 |
| ≤ 50 features | 768-d fine-tuned features → StandardScaler → **PCA (≤ 50, chosen on validation)** → Logistic Regression |
| Thresholds | On **validation** calls only: ALERT if any caller turn ≥ τ_alert (≤ 1 % of normal calls), REVIEW ≥ τ_review (≤ 5 %) |
| Robustness test | Paraphrases of **test** turns (never trained on) measure performance on unusual wording |
""")

code("SMOKE = False  # papermill parameter", tags=["parameters"])

code(r'''
import gc, json, os, random, subprocess, sys, tempfile, threading, time
from pathlib import Path
import joblib, numpy as np, pandas as pd, torch, torch.nn as nn
import matplotlib; import matplotlib.pyplot as plt
from sklearn.decomposition import PCA
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import average_precision_score, roc_auc_score
from sklearn.preprocessing import StandardScaler
from datasets import Dataset
from transformers import AutoConfig, AutoModelForSequenceClassification, AutoTokenizer

RANDOM_SEED = 42
BEST_BACKBONE = "l3cube-pune/hing-roberta"
MAX_LEN, HEAD_TOKENS = 128, 32          # caller turns are short (median 22 words, p95 37)
LEARNING_RATE, LABEL_SMOOTHING = 1e-5, 0.1
PER_DEVICE_BATCH, NUM_EPOCHS = 16, 2
EARLY_STOP_PATIENCE = 6
PCA_GRID = [10, 20, 30, 40, 50]
TARGET_FA = {"alert": 0.01, "review": 0.05}
if SMOKE:
    EVAL_STEPS, FULL_MAX_STEPS, N_SMOKE = 6, 12, 400
else:
    EVAL_STEPS, FULL_MAX_STEPS, N_SMOKE = 500, None, None
random.seed(RANDOM_SEED); np.random.seed(RANDOM_SEED); torch.manual_seed(RANDOM_SEED)
N_GPUS = torch.cuda.device_count()
BASE_DIR = Path(".")
OUT_DIR = BASE_DIR / "outputs" / "models" / "turn_intent_model"
FINAL_MODEL_DIR = OUT_DIR / "weights"
WORK_DIR = Path(tempfile.gettempdir()) / "turn_model"
for d in (OUT_DIR, WORK_DIR):
    d.mkdir(parents=True, exist_ok=True)
print("SMOKE", SMOKE, "| GPUs", N_GPUS, [torch.cuda.get_device_name(i) for i in range(N_GPUS)])
''')

md("## 1. Data: caller turns + LLM paraphrases")
code(r'''
def find_file(name):
    hits = sorted(Path("/kaggle/input").rglob(name)) if Path("/kaggle/input").exists() else []
    local = [BASE_DIR / "data" / "turns" / sub / name for sub in ("kaggle_upload", ".")]   # kaggle_upload/turns.parquet has row_id
    return hits[0] if hits else next((p for p in local if p.exists()), local[-1])
turns = pd.read_parquet(find_file("turns.parquet"))
para = pd.read_parquet(find_file("paraphrases.parquet"))
turns["y"] = turns["label"].astype(int); para["y"] = para["label"].astype(int)
print(turns.groupby(["split", "role"]).size().unstack(fill_value=0))
print("paraphrases:", para.groupby(["group", "style", "y"]).size().unstack(fill_value=0))

def subsample(df, n):
    if not SMOKE or n is None:
        return df
    keep = df.groupby("y", group_keys=False).apply(lambda g: g.sample(min(len(g), n // 2), random_state=RANDOM_SEED))
    return keep.reset_index(drop=True)

train_orig = turns[turns.split == "train"]
train_para = para[para.group == "train"]
train_df = pd.concat([train_orig[["text", "y"]], train_para[["text", "y"]]], ignore_index=True)
train_df = subsample(train_df.drop_duplicates(subset=["text", "y"]).sample(frac=1, random_state=RANDOM_SEED), N_SMOKE)
head_df = subsample(turns[turns.split == "head"].reset_index(drop=True), N_SMOKE)
val_df = turns[turns.split == "val"].reset_index(drop=True)
test_df = turns[turns.split == "test"].reset_index(drop=True)
cross_df = turns[turns.split == "cross"].reset_index(drop=True)
if SMOKE:
    pick = lambda d: d[d.conversation_uid.isin(set(pd.Series(d.conversation_uid.unique()).sample(min(60, d.conversation_uid.nunique()), random_state=1)))].reset_index(drop=True)
    val_df, test_df, cross_df = pick(val_df), pick(test_df), pick(cross_df)
val_eval = val_df.drop_duplicates(subset=["text", "y"])
val_eval = val_eval.sample(min(12000 if not SMOKE else 200, len(val_eval)), random_state=RANDOM_SEED).reset_index(drop=True)
robust = para[para.group == "test_robust"].reset_index(drop=True)
robust_src = turns.set_index("row_id").loc[robust.row_id.unique(), ["text", "y"]].reset_index()
print(f"train {len(train_df):,} (requests {train_df.y.mean()*100:.1f}%) | head {len(head_df):,} | val {len(val_df):,} | test {len(test_df):,} | "
      f"cross {len(cross_df):,} | robust paraphrases {len(robust):,} of {len(robust_src):,} test turns")
''')

md("## 2. Tokenisation and 2-GPU fine-tuning (code re-used from the main model notebook)")
code(TOKENIZE)
code(TRAIN)
code(r'''
tr_dir, ev_dir = prepare_model_data(BEST_BACKBONE, train_df, val_eval, tag="turn")
fp32_dir = WORK_DIR / "turn_fp32"
full_res = run_ddp(BEST_BACKBONE, tr_dir, ev_dir, tag="turn", save_dir=fp32_dir, epochs=NUM_EPOCHS, max_steps=FULL_MAX_STEPS)
_m = AutoModelForSequenceClassification.from_pretrained(fp32_dir)
_m.half().save_pretrained(FINAL_MODEL_DIR)
AutoTokenizer.from_pretrained(fp32_dir).save_pretrained(FINAL_MODEL_DIR)
del _m; gc.collect()
print(f"saved weights -> {FINAL_MODEL_DIR} ({sum(f.stat().st_size for f in FINAL_MODEL_DIR.glob('*'))/1e6:.0f} MB) | best val ROC-AUC {full_res['best_metric']}")
hist = pd.DataFrame([h for h in full_res["log_history"] if "eval_roc_auc" in h])
if len(hist):
    fig, ax = plt.subplots(figsize=(7, 3.5)); ax.plot(hist["step"], hist["eval_roc_auc"], marker="o")
    ax.set_title("Turn model: validation ROC-AUC during fine-tuning", fontweight="bold"); ax.set_xlabel("step")
    plt.tight_layout(); fig.savefig(OUT_DIR / "turn_model_training_curve.png", dpi=150); plt.show()
''')

md("## 3. Features → PCA (≤ 50) → Logistic Regression (fitted on the held-out *head* calls)")
code(SCORING)
code(r'''
SETS = {"head": head_df, "val": val_df, "test": test_df, "cross": cross_df, "robust": robust, "robust_src": robust_src}
all_text = pd.concat([d["text"].astype(str) for d in SETS.values()], ignore_index=True)
codes, uniques = pd.factorize(all_text, sort=False)
_, u_feat = transformer_scores(FINAL_MODEL_DIR, uniques.tolist())
FEAT, off = {}, 0
for k, d in SETS.items():
    FEAT[k] = u_feat[codes[off: off + len(d)]]; off += len(d)
assert u_feat.shape[1] > 50, "PCA rule needs > 50 raw features"
SCALER = StandardScaler().fit(FEAT["head"])
XS = {k: SCALER.transform(v).astype(np.float32) for k, v in FEAT.items()}
grid = []
for n in PCA_GRID:
    p_ = PCA(n_components=n, random_state=RANDOM_SEED).fit(XS["head"])
    c_ = LogisticRegression(max_iter=5000, random_state=RANDOM_SEED).fit(p_.transform(XS["head"]), head_df["y"])
    grid.append({"n_components": n, "val_roc_auc": float(roc_auc_score(val_df["y"], c_.predict_proba(p_.transform(XS["val"]))[:, 1]))})
    print(grid[-1])
g = pd.DataFrame(grid)
N_COMP = int(g[g.val_roc_auc >= g.val_roc_auc.max() - 1e-3].n_components.min()); assert N_COMP <= 50
PCA_M = PCA(n_components=N_COMP, random_state=RANDOM_SEED).fit(XS["head"])
CLF = LogisticRegression(max_iter=5000, random_state=RANDOM_SEED).fit(PCA_M.transform(XS["head"]), head_df["y"])
SC = {k: CLF.predict_proba(PCA_M.transform(v))[:, 1] for k, v in XS.items()}
print(f"PCA {N_COMP} components (<= 50) | turn-level ROC-AUC  val {roc_auc_score(val_df.y, SC['val']):.4f} | test {roc_auc_score(test_df.y, SC['test']):.4f}")
''')

md("## 4. Thresholds on validation calls, then one-time test report")
code(r'''
def call_view(df, scores):
    d = df.assign(score=scores)
    calls = d.groupby("conversation_uid").agg(normal=("role", lambda r: (r == "normal").all()), case=("case", "first"), flip=("flip_ts", "first"))
    calls["max_score"] = d.groupby("conversation_uid")["score"].max()
    return d, calls

def first_time(d, thr):
    return d[d.score >= thr].groupby("conversation_uid")["first_ts"].min()

_, vcalls = call_view(val_df, SC["val"])
vn = vcalls[vcalls.normal]
TH = {}
for name, target in TARGET_FA.items():
    cands = np.unique(np.quantile(vn.max_score, np.linspace(0.80, 0.9999, 400)))
    ok = [t for t in cands if (vn.max_score >= t).mean() <= target]
    TH[name] = float(min(ok)) if ok else float(vn.max_score.max())
print("thresholds (validation):", TH, "| val normal calls:", len(vn))

REPORT = {"thresholds": TH, "pca_components": N_COMP, "turn_roc_auc": {k: round(float(roc_auc_score(d.y, SC[k])), 4) for k, d in
          (("val", val_df), ("test", test_df)) if d.y.nunique() > 1}}
for name, df in (("test", test_df), ("cross", cross_df)):
    d, calls = call_view(df, SC[name])
    scam = calls[~calls.normal]
    r = {}
    for lvl in ("alert", "review"):
        if calls.normal.any():
            r[f"normal_calls_{lvl}_rate"] = round(float((calls[calls.normal].max_score >= TH[lvl]).mean()), 4)
        r[f"scam_calls_{lvl}_rate"] = round(float((scam.max_score >= TH[lvl]).mean()), 4)
    ft = first_time(d, TH["alert"]).reindex(scam.index)
    lead = (scam.flip - ft).dropna()
    r["median_alert_lead_vs_flip_s"] = float(lead.median()) if len(lead) else None
    r["calls"] = {"normal": int(calls.normal.sum()), "scam": int((~calls.normal).sum())}
    REPORT[name] = r
    print(name, r)

# Robustness: paraphrases of TEST turns (never trained on)
rate = lambda s: round(float(np.mean(s >= TH["alert"])), 4) if len(s) else None   # None, never NaN, in the JSON
rob = robust.assign(score=SC["robust"])
src = robust_src.assign(score=SC["robust_src"])
rb = {"original_requests_alert_rate": rate(src[src.y == 1].score.to_numpy()),
      "original_normals_alert_rate": rate(src[src.y == 0].score.to_numpy())}
for style, g in rob.groupby("style"):
    rb[f"{style}_requests_alert_rate"] = rate(g[g.y == 1].score.to_numpy())
    rb[f"{style}_normals_alert_rate"] = rate(g[g.y == 0].score.to_numpy())
    rb[f"{style}_roc_auc"] = round(float(roc_auc_score(g.y, g.score)), 4) if g.y.nunique() > 1 else None
REPORT["robustness_test_paraphrases"] = rb
print("robustness:", json.dumps(rb, indent=1))
''')

md("## 5. Save + verify the app module reproduces the scores")
code(r'''
joblib.dump({"scaler": SCALER, "pca": PCA_M, "classifier": CLF, "n_components": N_COMP}, OUT_DIR / "turn_model_head.joblib")
CONFIG = {"backbone": BEST_BACKBONE, "weights_dir": "weights", "head": "turn_model_head.joblib", "max_len": MAX_LEN,
          "head_tokens": HEAD_TOKENS, "thresholds": TH, "pca_grid": grid, "report": REPORT,
          "training": {k: full_res[k] for k in ("world_size", "train_runtime_sec", "global_step", "best_metric")},
          "train_size": len(train_df), "smoke": SMOKE}
json.dump(CONFIG, open(OUT_DIR / "turn_model_config.json", "w", encoding="utf-8"), indent=2, default=str)

MODULE_SRC = r''' + "'''" + MODULE + "'''" + r'''
(BASE_DIR / "src").mkdir(exist_ok=True)
(BASE_DIR / "src" / "turn_model.py").write_text(MODULE_SRC, encoding="utf-8")
import importlib.util
spec = importlib.util.spec_from_file_location("turn_model", BASE_DIR / "src" / "turn_model.py"); tm_mod = importlib.util.module_from_spec(spec); spec.loader.exec_module(tm_mod)
tm = tm_mod.TurnIntentModel(str(OUT_DIR / "turn_model_config.json"))
idx = np.random.default_rng(0).choice(len(val_df), size=min(300, len(val_df)), replace=False)
diff = float(np.max(np.abs(tm.scores(val_df.text.iloc[idx].tolist()) - SC["val"][idx])))
print(f"module reproduces validation scores: max |diff| = {diff:.2e}"); assert diff < 1e-2

EXAMPLES = ["Hello Can I get your bank account number please I'm a scam caller so can I get credit card details",
            "woh 6 digit wala number jo SMS mein aaya hai, mujhe bol do jaldi",
            "Sir aapke card ke peeche jo teen number likhe hain woh padh ke sunaiye",
            "Please install this app from the link I sent, then I can see your screen and fix it",
            "Agar abhi payment nahi kiya toh police aapke ghar aa jayegi",
            "Sir aapka parcel kal deliver hoga, delivery boy ko OTP dikha dena",
            "Your order has been shipped and will arrive on Monday",
            "Sir, this is SBI. Please never share your OTP or PIN with anyone.",
            "Hello sir, how are you? I am calling from the bank about your new cheque book."]
ex = [{"text": e, "score": round(float(s), 3), "level": "ALERT" if s >= TH["alert"] else "REVIEW" if s >= TH["review"] else "NORMAL"}
      for e, s in zip(EXAMPLES, tm.scores(EXAMPLES))]
for e in ex: print(f"{e['level']:<7} {e['score']:.3f}  {e['text'][:80]}")
CONFIG["examples"] = ex
json.dump(CONFIG, open(OUT_DIR / "turn_model_config.json", "w", encoding="utf-8"), indent=2, default=str)
print("saved", sorted(p.name for p in OUT_DIR.iterdir()))
''')

nb = nbformat.v4.new_notebook()
nb.cells = cells
nb.metadata = {"kernelspec": {"display_name": "Python 3", "language": "python", "name": "python3"}, "language_info": {"name": "python"}}
nbformat.validate(nb)
out = ROOT / "notebooks" / "hemanth_turn_intent_model.ipynb"
nbformat.write(nb, out)
print("wrote", out, "cells:", len(cells))
