"""EXPERIMENT (rejected, see outputs/experiments/README.md): kNN novelty of the last 4 call lines in a general
multilingual embedding space (paraphrase-multilingual-MiniLM-L12-v2) vs. ICFD validation calls. Needs a CUDA GPU.
Usage: python scripts/experiment_knn_router.py
"""
import sys, glob, json, time
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]; import os; os.chdir(ROOT)
sys.path.insert(0, str(ROOT / "scripts")); sys.path.insert(0, str(ROOT / "src"))
import numpy as np, pandas as pd, pyarrow.parquet as pq, torch
from transformers import AutoTokenizer, AutoModel
from calibrate_router import PROBES, load_split, SEED
t0 = time.time()
MN="sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2"; tok=AutoTokenizer.from_pretrained(MN); mdl=AutoModel.from_pretrained(MN).half().to("cuda:0").eval()
@torch.no_grad()
def encode(texts, bs=128):
    out=[]
    for s in range(0,len(texts),bs):
        enc=tok(texts[s:s+bs],padding=True,truncation=True,max_length=128,return_tensors="pt").to("cuda:0")
        h=mdl(**enc).last_hidden_state.float(); m=enc["attention_mask"].unsqueeze(-1).float()
        v=(h*m).sum(1)/m.sum(1).clamp(min=1e-9); out.append(torch.nn.functional.normalize(v,dim=1).cpu().numpy())
    return np.vstack(out)
def window(t, n=4):
    lines = [l.strip() for l in str(t).splitlines() if l.strip()]
    return "\n".join(lines[-n:])
E = lambda texts: encode([window(t) for t in texts])
val_uids = np.array(sorted(load_split("validation").conversation_uid.unique()))
perm = np.random.default_rng(SEED).permutation(val_uids)
fit_uids, cal_uids = set(perm[: int(0.6 * len(perm))]), set(perm[int(0.6 * len(perm)):])
ref = load_split("validation", fit_uids, 30000, SEED); cal = load_split("validation", cal_uids, 3000, SEED); test = load_split("test", None, 4000, SEED)
R = torch.tensor(E(ref.cumulative_text.tolist()), device="cuda:0")
def knn(texts, k=10):
    Q = torch.tensor(E(texts), device="cuda:0"); out = []
    for s in range(0, len(Q), 512):
        sim = Q[s:s+512] @ R.T; out.append((1 - sim.topk(k, dim=1).values.mean(1)).cpu().numpy())
    return np.concatenate(out)
cal_s = knn(cal.cumulative_text.tolist()); thr = np.quantile(cal_s, 0.975)
test_s = knn(test.cumulative_text.tolist())
probe_s = knn([t for _, t in PROBES])
turns = pd.read_parquet("data/turns/kaggle_upload/turns.parquet", columns=["row_id","text"])
para = pd.read_parquet("data/turns/paraphrases.parquet"); para = para[para.group=="test_robust"].sample(600, random_state=SEED)
orig = turns.set_index("row_id").loc[para.row_id.unique(), "text"]
ps = knn(("Agent: " + para.text.astype(str)).tolist()); os_ = knn(("Agent: " + orig.astype(str)).tolist())
print(f"ref {len(ref)} | thr {thr:.4f} | calib->llm {np.mean(cal_s>thr):.3f} | TEST ICFD->llm {np.mean(test_s>thr):.3f}")
print(f"single turns: original->llm {np.mean(os_>thr):.3f} | paraphrased->llm {np.mean(ps>thr):.3f} | by style:",
      pd.Series(ps>thr, index=para['style'].values).groupby(level=0).mean().round(3).to_dict())
print(f"hand-written probes->llm {np.mean(probe_s>thr):.3f}")
for (l,t),s in zip(PROBES, probe_s): print(f"  {'llm' if s>thr else 'trained':7s} {s:.4f} [{l}] {t[:70]!r}")
print(f"{(time.time()-t0)/60:.1f} min")
