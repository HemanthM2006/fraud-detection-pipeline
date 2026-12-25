"""Kaggle (GPU T4 x2): paraphrase caller turns with Qwen2.5-7B-Instruct (Apache-2.0) in 3 styles.

Input : /kaggle/input/**/paraphrase_sources.parquet  (row_id, group, label, role, case, text)
Output: /kaggle/working/paraphrases.parquet          (row_id, group, label, style, text)
Styles: blunt (short simple English), hinglish (casual Roman-script Hinglish), reworded (same meaning, other words).
Scam requests AND normal turns are rewritten in the same styles, so style alone cannot reveal the label.
"""
import os
import re
import subprocess
import sys
import time
from pathlib import Path

subprocess.run([sys.executable, "-m", "pip", "install", "-q", "accelerate"], check=False)
import pandas as pd
import torch
from transformers import AutoModelForCausalLM, AutoTokenizer

MODEL = "Qwen/Qwen2.5-7B-Instruct"
SMOKE = os.environ.get("SMOKE") == "1"
BATCH, MAX_NEW = 64, 180
SYSTEM = ("You rewrite one sentence spoken by a phone caller in India. Keep exactly the same meaning and intent: do not add, "
          "remove or soften any request, offer, threat or question. Write exactly 3 rewrites, one per line, numbered:\n"
          "1. short and blunt, in simple English\n"
          "2. casual Hinglish in Roman script (Hindi and English mixed, English letters only)\n"
          "3. a natural rewording that avoids the original key words but means the same thing\n"
          "Output only the 3 numbered lines.")
STYLES = ["blunt", "hinglish", "reworded"]

src_path = sorted(Path("/kaggle/input").rglob("paraphrase_sources.parquet"))[0]
src = pd.read_parquet(src_path)
if SMOKE:
    src = src.groupby("group", group_keys=False).head(8)
print("sources:", len(src), "| GPUs:", torch.cuda.device_count(), flush=True)

tok = AutoTokenizer.from_pretrained(MODEL)
tok.padding_side = "left"
model = AutoModelForCausalLM.from_pretrained(MODEL, torch_dtype=torch.float16, device_map="auto").eval()

prompts = [tok.apply_chat_template([{"role": "system", "content": SYSTEM}, {"role": "user", "content": t}],
                                   tokenize=False, add_generation_prompt=True) for t in src["text"]]
order = sorted(range(len(prompts)), key=lambda i: len(prompts[i]))
outputs = [None] * len(prompts)
t0 = time.time()
for b in range(0, len(order), BATCH):
    idx = order[b:b + BATCH]
    enc = tok([prompts[i] for i in idx], return_tensors="pt", padding=True).to(model.device)
    with torch.no_grad():
        gen = model.generate(**enc, max_new_tokens=MAX_NEW, do_sample=True, temperature=0.7, top_p=0.9,
                             pad_token_id=tok.eos_token_id)
    for i, g in zip(idx, gen[:, enc["input_ids"].shape[1]:]):
        outputs[i] = tok.decode(g, skip_special_tokens=True)
    if (b // BATCH) % 20 == 0:
        done = b + len(idx)
        print(f"{done}/{len(order)} prompts | {(time.time()-t0)/60:.1f} min | eta {(time.time()-t0)/done*(len(order)-done)/60:.0f} min", flush=True)

rows, bad = [], 0
for (_, r), out in zip(src.iterrows(), outputs):
    lines = {}
    for line in (out or "").splitlines():
        m = re.match(r"^\s*([123])[.)]\s*(.+?)\s*$", line)
        if m:
            text = m.group(2).strip()
            # drop a leaked style label such as "Short and blunt, in simple English:" before the rewrite
            text = re.sub(r"^(?:a\s+)?(?:short|casual|natural|blunt|hinglish|rewording|reworded)[^:]{0,90}:\s*", "", text, flags=re.I)
            lines[int(m.group(1))] = text.strip().strip('"')
    if len(lines) < 3:
        bad += 1
    for k, style in enumerate(STYLES, start=1):
        text = lines.get(k, "")
        if len(text) >= 3 and text.lower() != str(r["text"]).lower():
            rows.append({"row_id": r["row_id"], "group": r["group"], "label": r["label"], "role": r["role"], "style": style, "text": text})
out = pd.DataFrame(rows)
out.to_parquet("/kaggle/working/paraphrases.parquet", index=False)
print(f"paraphrases: {len(out)} from {len(src)} sources | incomplete outputs: {bad} | {(time.time()-t0)/60:.1f} min", flush=True)
print(out.groupby(["group", "label", "style"]).size().to_string(), flush=True)
for _, r in out.sample(min(9, len(out)), random_state=0).iterrows():
    print(f"[{r['group']}|{r['label']}|{r['style']}] {r['text'][:140]}", flush=True)
