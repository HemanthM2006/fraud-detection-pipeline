![Scam Call Guard — three fine-tuned HingRoBERTa models score the conversation every three seconds. Their mean probability feeds the alert policy.](docs/visuals/ensemble.gif)

<p align="center">
  <a href="notebooks/hemanth_hinglish_transformer.ipynb"><strong>Training notebook</strong></a> &nbsp; · &nbsp;
  <a href="src/fraud_detector.py">Inference</a> &nbsp; · &nbsp;
  <a href="outputs/models/README.md">Benchmarks</a> &nbsp; · &nbsp;
  <a href="app/README.md">Web demo</a> &nbsp; · &nbsp;
  <a href="https://github.com/HemanthM2006/fraud-detection-pipeline/tree/android-app">Android prototype</a>
</p>

# Scam Call Guard

**How early can a model flag a suspicious call without interrupting ordinary conversations?** This Python pipeline scores English and Hinglish conversations as they unfold. Every three seconds, it updates a risk estimate and returns **NORMAL**, **REVIEW** or **ALERT** with reasons.

## Architecture

1. **Encode the conversation.** Three independently fine-tuned [HingRoBERTa models](outputs/models/hinglish_transformer_ensemble/finetuned_transformer_config.json) read the transcript so far. Each combines a 768-dimensional text representation with audio and timing features.
2. **Combine predictions.** Each model standardizes its features, reduces them with principal component analysis (PCA) and estimates fraud probability with logistic regression (LR). The ensemble averages the three probabilities.
3. **Decide when to alert.** The strict policy smooths scores and requires two consecutive high readings. Once triggered, an alert stays active for the rest of the call.

The web demo also checks individual requests with [caller rules](src/scam_rules.py) and a [turn classifier](src/turn_model.py). An [optional LLM judge](src/llm_judge.py) can provide another signal. These layers can raise the warning level.

## Evaluation

On **4,499 synthetic scam calls and 1,014 synthetic normal calls** from ICFD-31k, the stricter ensemble policy reduced false alerts by **3.95 percentage points**. The median alert came nine seconds later.

| Ensemble policy | Scams detected | Normal calls falsely alerted | Median time to alert |
|:---|---:|---:|---:|
| Standard | 99.07% | 9.57% | 36 s |
| **Strict** | **97.02%** | **5.62%** | **45 s** |

At the three-second chunk level, the ensemble achieved **0.9361 ROC-AUC**, **0.9636 PR-AUC** and **0.8935 F1**. The strongest of four unsupervised baselines reached 0.524 ROC-AUC.

<details>
<summary>View ROC and precision–recall curves</summary>

![Chunk and call ROC and precision–recall curves](outputs/models/hinglish_transformer_ensemble/plots/finetuned_transformer_curves.png)

The lower panels use the original team test split of 4,450 scam calls and only 49 normal calls. The policy comparison above uses a larger normal-call sample.

</details>

[Call-level results](outputs/models/hinglish_transformer_ensemble/finetuned_transformer_deployment.json) · [Chunk metrics](outputs/models/hinglish_transformer_ensemble/finetuned_transformer_metrics.json) · [Training curves](outputs/models/hinglish_transformer_ensemble/plots/finetuned_transformer_training_curve.png) · [Experiments](outputs/experiments/README.md)

> These benchmarks measure the ensemble on synthetic data. They do not establish real-call accuracy. The Android prototype uses offline speech recognition and local rules separately.

## Run the web demo

Follow the [weights setup](outputs/models/README.md) first. The three fine-tuned checkpoints require access to the private Kaggle dataset. Without them, you can still explore the notebooks and saved results.

From the repository root in a Python virtual environment, run

```bash
python -m pip install fastapi "uvicorn[standard]" transformers safetensors torch scikit-learn==1.6.1 pandas pyarrow joblib
python -m uvicorn app.server:app --port 8000
```

Open [localhost:8000](http://localhost:8000), wait for **Model ready** and type a fictional conversation. Use synthetic examples only. Browser speech recognition can send audio to a vendor, and the optional online judge sends text to its provider.
