# Scam Call Guard — live demo

A simple web app around the final model: speak (or type, or replay a real held-out call) and get a live
**NORMAL / REVIEW / ALERT** verdict every 3 seconds, with the reasons.

- **Speech-to-text:** the browser's built-in Web Speech API (online, Google-backed in Chrome/Edge, `en-IN`). No API key.
  The audio is sent to the browser vendor's speech service for transcription.
- **Model:** the 3-model fine-tuned HingRoBERTa ensemble (`src/fraud_detector.py`) on the **CPU**
  (~0.15–0.4 s per 3-second chunk).
- **Safety rules** (`src/scam_rules.py`): transparent IF-THEN rules on the caller's words. A request for an
  OTP / PIN / CVV / password / card number, a remote-access app (AnyDesk, TeamViewer) or gift cards / crypto
  raises **ALERT** immediately; requests for account / Aadhaar / PAN details, payment demands and threats raise
  **REVIEW**. Rules can only raise the level. Negations ("never share your OTP", "OTP mat batana"),
  postal "pin code", delivery-person OTPs and in-app login instructions are excluded.
  On 1,014 held-out *normal* calls the ALERT rules fire on 0.9 %.

- **AI judge** (`src/llm_judge.py`, optional): an LLM on the Groq API (`openai/gpt-oss-120b`, fallback
  `qwen/qwen3.8-27b`) reads the last ~14 lines of the call whenever the caller says something new and returns
  SCAM / SUSPICIOUS / NORMAL, the most serious *red flag* so far and a one-line reason (shown as "AI JUDGE").
  Decision policy (which red flags count is decided in code, `DECISIVE_RED_FLAGS`, not by the LLM):
  - **LLM alone (decisive):** confident SCAM + a serious red flag - asked for an OTP / PIN / CVV / password, remote
    access / app install, money / payment, or openly admitted fraud ("I am a scam caller…") → **ALERT** immediately.
  - **Ensemble vote:** any other confident SCAM - context only (e.g. "Main Mumbai police cyber cell se bol raha hoon")
    or a request for account numbers / personal details, which genuine calls make too → ALERT only if a second signal
    agrees (any turn-model hit or another layer's ALERT), otherwise **REVIEW**.
  - SUSPICIOUS or low-confidence SCAM → shown as an "AI JUDGE · NOTE", does **not** raise the level.
  Why: version 1 let any request for bank details be decisive and warned on every SUSPICIOUS verdict; on 40 held-out
  normal calls that raised false ALERTs from 5 % to 17.5 % (`outputs/experiments/judge_eval_v1.json`).
  It understands situations the trained models never saw (self-declared fraud, fake police, "son had an accident").
  On only when `GROQ_API_KEY` is set (copy `.env.example` to `.env`); `DISABLE_LLM_JUDGE=1` turns it off.
  All layers always run together; the judge is asked only when there is something complete to judge (a typed line,
  a new caller turn, a finished sentence, or still-growing speech every 9 s of call time) and no longer once the call
  is at ALERT. Free-quota safe: a per-model token budget (7,000 of Groq's 8,000 tokens/min; ~6 checks/min per model,
  fallback model has its own quota), Groq's `retry-after` is honoured on HTTP 429, and a postponed typed line is
  re-checked a few seconds later (`/api/sessions/{id}/recheck`, judge only - the chunk is not scored twice).
  Fail-safe: no key, no internet or a timeout just skips this layer (30 s pause after a network failure).
  Needs internet; free-tier call text goes to Groq.
  (A "switch" that sends ICFD-like calls only to the trained models and other calls only to the LLM was tested and
  rejected: novelty scores in two embedding spaces could not separate ICFD test calls from unusual calls -
  see `outputs/experiments/README.md`.)

## Run

```bash
pip install fastapi "uvicorn[standard]" transformers safetensors torch scikit-learn pandas pyarrow joblib
python -m uvicorn app.server:app --port 8000
```
Open http://localhost:8000 in **Chrome or Edge**, wait for "Model ready" (~20 s), then:
- **Live mic** – press *Start call*, toggle *Caller speaking* / *I'm speaking* as the conversation goes.
- **Type lines** – add lines as caller or as you; each line is the next 3-second chunk.
- **Replay real call** – held-out ICFD-31k calls (from your local `data/icfd-31k`, never used in training),
  replayed 5× faster, with the ground truth shown at the end.

Needs the model weights in `outputs/models/hinglish_transformer_ensemble/weights/seed{1234,777,3407}/`
(private Kaggle dataset `hemanthm2006/icfd31k-hinglish-fraud-detector`). The PCA heads were saved with
scikit-learn 1.6.1; newer versions load them with a warning.

## Measured on held-out calls
- Replaying 12 held-out calls through the app (strict policy, model + rules): 10/12 correct - 5/6 normal calls with no
  alert, 5/6 scam calls alerted (incl. all 3 unseen scam types). One ambiguous-normal call got a false ALERT; one short
  scam call only reached REVIEW.
- **Turn model** (`src/turn_model.py`): a HingRoBERTa fine-tuned on single caller sentences checks each new caller
  turn and raises REVIEW / ALERT (shown as "AI TURN MODEL"). Used automatically when
  `outputs/models/turn_intent_model/weights/` exists (from the turn-model Kaggle run); `DISABLE_TURN_MODEL=1` turns it
  off. On its own: ALERT on 1.2 % of held-out normal calls and 37 % of scam calls, and holds up on paraphrased wording
  (see `outputs/models/README.md`). The earlier meaning-based "intent check" stays off (`outputs/experiments/README.md`).

## Known limits
- The ML model learned from synthetic, scripted Hinglish call transcripts. Unusual phrasing (e.g. one blunt English
  sentence) can look "normal" to it — the rules cover the most dangerous requests in that case.
- Live audio features (emotion, pace, confidence) are approximated in the browser; emotion is unknown.
- Research prototype: it flags suspicious behaviour, it is not proof of fraud.
