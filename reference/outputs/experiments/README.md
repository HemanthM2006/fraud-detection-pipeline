# Experiments (not used by the live app)

## Meaning-based intent check (`src/intent_checker.py`, `scripts/calibrate_intents.py`)
Goal: catch scam requests phrased in ways the keyword rules miss (e.g. "woh 6 digit wala number jo SMS mein aaya, bol do").

1. **Zero-shot NLI** (`MoritzLaurer/mDeBERTa-v3-base-xnli-multilingual-nli-2mil7`) - rejected after spot checks: on Hinglish
   it scored "Your order has been shipped" (0.19) above real OTP / CVV requests (0.04-0.18), and ran at ~29 pairs/s on CPU.
2. **Sentence-embedding similarity** (`paraphrase-multilingual-MiniLM-L12-v2`, caller sentence vs. example scam requests
   minus vs. example normal phrases). Calibrated on validation (1,014 normal + 400 scam calls), reported on test
   (1,014 normal + 400 scam + 300 cross-domain calls):
   - as **ALERT** trigger (~1 % FA per intent on validation): rules + intents alerted on 3.3 % of normal test calls vs 0.9 %
     for rules alone, catching 25.5 % vs 20.0 % of test scam calls - the main model already catches ~97 %.
   - as **REVIEW** warning (~5 % FA per intent): warned on 22.5 % of normal calls and still missed the keyword-free
     paraphrases above.
   Decision: not enabled in the app (opt-in with `ENABLE_INTENT_CHECK=1`). Results: `intent_checker_calibration.json`.

Follow-up: this was replaced by a fine-tuned turn-level classifier (`outputs/models/turn_intent_model/`, see
`outputs/models/README.md`), which the app uses instead of this checker.

## Model router: "ICFD-like call -> trained models, otherwise -> LLM judge" (rejected)
Idea: decide per call which layer to trust by measuring how typical the call is for ICFD-31k (novelty detection).
Fitted on ICFD validation calls, threshold set so 2.5 % of validation chunks go to the LLM, evaluated on test calls
and on hand-written unusual calls / LLM paraphrases (`scripts/calibrate_router.py` -> `router/router_config.json`; `scripts/experiment_knn_router.py`).

| Novelty score | ICFD test chunks sent to LLM (target 2.5 %) | "I am a scam caller ..." | paraphrased vs original turns sent to LLM |
|---|---|---|---|
| Mahalanobis + PCA residual on the ensemble's fine-tuned features | 6.2 % | kept with trained models | 8.2 % vs 7.3 % |
| kNN distance, general multilingual MiniLM embeddings (last 4 lines) | 16.4 % | sent to LLM | 47 % vs 41 % |

Neither separates ICFD calls from unusual ones (fine-tuned features collapse onto the scam/normal axis; the general
embedding mostly measures topic, and validation and test differ). ICFD's 10 domains also cover nearly every scam
type, so "is this an ICFD situation?" (asking the LLM) would route almost everything to the trained models - the
ensemble fails on *wording*, not on situations. Decision: no switch; all layers run together and the AI judge decides
alone only on explicit requests / admissions, otherwise it votes with the trained layers (`src/fraud_detector.py`).
