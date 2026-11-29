# turn_model.py - turn-level scam-request detector (fine-tuned HingRoBERTa on single caller turns).
# Trained on ICFD-31k caller turns labelled from the chunk where each scam call turns fraudulent, plus LLM paraphrases
# (blunt English, Roman Hinglish, reworded) of both scam and normal turns. Like the main model it follows the <= 50
# feature rule: 768-d fine-tuned features -> StandardScaler -> PCA (<= 50) -> Logistic Regression.
# Interface matches CallSession(intent_checker=...): check(new_caller_turns) -> hits.
#
#   tm = TurnIntentModel("outputs/models/turn_intent_model/turn_model_config.json")
#   tm.check(["Can I get your credit card details please"])  -> [{"rule": "T1_turn_model", "level": "ALERT", ...}]
import json
import os

import joblib
import numpy as np
import torch
from transformers import AutoModelForSequenceClassification, AutoTokenizer


class TurnIntentModel:
    def __init__(self, config_path, device=None, batch_size=32):
        with open(config_path, encoding="utf-8") as f:
            self.config = json.load(f)
        base = os.path.dirname(os.path.abspath(config_path))
        self.device = device or ("cuda:0" if torch.cuda.is_available() else "cpu")
        self.batch_size = batch_size
        wdir = os.path.join(base, self.config["weights_dir"])
        self.head = joblib.load(os.path.join(base, self.config["head"]))
        self.tok = AutoTokenizer.from_pretrained(wdir)
        model = AutoModelForSequenceClassification.from_pretrained(wdir)
        model = model.half() if self.device.startswith("cuda") else model.float()
        self.model = model.to(self.device).eval()
        cls = self.model.classifier
        self._final = cls.out_proj if hasattr(cls, "out_proj") else cls
        probe = "namaste hello world"
        with_sp, without = self.tok(probe)["input_ids"], self.tok(probe, add_special_tokens=False)["input_ids"]
        for i in range(len(with_sp) - len(without) + 1):
            if with_sp[i:i + len(without)] == without:
                self._prefix, self._suffix = with_sp[:i], with_sp[i + len(without):]
                break
        else:
            raise ValueError("Could not infer the special-token template")
        self.max_len, self.head_tokens = int(self.config["max_len"]), int(self.config["head_tokens"])
        self.thresholds = self.config["thresholds"]

    def _encode(self, texts):
        body = self.max_len - len(self._prefix) - len(self._suffix)
        out = []
        for ids in self.tok([str(t) for t in texts], add_special_tokens=False, truncation=False)["input_ids"]:
            if len(ids) > body:
                ids = ids[:self.head_tokens] + ids[-(body - self.head_tokens):]
            out.append(self._prefix + list(ids) + self._suffix)
        return out

    @torch.no_grad()
    def features(self, texts):
        ids = self._encode(texts)
        feats = np.zeros((len(ids), self._final.in_features), dtype=np.float32)
        cap = {}
        hook = self._final.register_forward_hook(lambda mod, inp, out: cap.__setitem__("x", inp[0]))
        try:
            order = np.argsort([len(x) for x in ids], kind="stable")
            for s in range(0, len(order), self.batch_size):
                b = order[s:s + self.batch_size]
                enc = self.tok.pad({"input_ids": [ids[j] for j in b]}, return_tensors="pt")
                self.model(input_ids=enc["input_ids"].to(self.device), attention_mask=enc["attention_mask"].to(self.device))
                feats[b] = cap["x"].float().cpu().numpy()
        finally:
            hook.remove()
        return feats

    def scores(self, texts):
        """P(scam request) for each caller turn."""
        if not len(texts):
            return np.zeros(0, dtype=np.float32)
        h = self.head
        xs = h["scaler"].transform(self.features(texts)).astype(np.float32)
        return h["classifier"].predict_proba(h["pca"].transform(xs))[:, 1]

    def check(self, utterances):
        """One hit for the most suspicious new caller turn if it passes the REVIEW / ALERT threshold."""
        utterances = [u for u in utterances if str(u).strip()]
        if not utterances:
            return []
        sc = self.scores(utterances)
        i = int(np.argmax(sc))
        s = float(sc[i])
        if s >= self.thresholds["alert"]:
            level = "ALERT"
        elif s >= self.thresholds["review"]:
            level = "REVIEW"
        else:
            return []
        return [{"rule": "T1_turn_model", "level": level, "score": round(s, 3), "evidence": str(utterances[i])[:80],
                 "reason": "AI turn model: this caller sentence looks like a scam request (asking for codes, money, access or details)"}]
