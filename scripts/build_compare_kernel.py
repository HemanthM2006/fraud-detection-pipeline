"""Build the private Kaggle kernel that runs scripts/compare_layers.py on 2x T4.
The kernel recreates the repo files it needs, then runs the comparison on the full held-out set.
Inputs: datasets icfd31k-streaming-chunks, icfd31k-cross-domain, icfd31k-hinglish-fraud-detector + kernel turn-model-runner.
Usage: python scripts/build_compare_kernel.py <out_dir>   then   kaggle kernels push -p <out_dir>
"""
import base64
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
FILES = ["src/fraud_detector.py", "src/scam_rules.py", "src/turn_model.py", "scripts/build_turn_dataset.py",
         "scripts/compare_layers.py", "outputs/models/hinglish_transformer_ensemble/finetuned_transformer_config.json"]
out = Path(sys.argv[1])
out.mkdir(parents=True, exist_ok=True)
blobs = {f: base64.b64encode((ROOT / f).read_bytes()).decode() for f in FILES}
(out / "layer-comparison.py").write_text(f'''import base64, os, subprocess, sys
from pathlib import Path
REPO = Path("/kaggle/working/repo")
for rel, b in {blobs!r}.items():
    p = REPO / rel; p.parent.mkdir(parents=True, exist_ok=True); p.write_bytes(base64.b64decode(b))
r = subprocess.run([sys.executable, str(REPO / "scripts" / "compare_layers.py")], env={{**os.environ, "REPO_ROOT": str(REPO)}})
sys.exit(r.returncode)
''', encoding="utf-8")
(out / "kernel-metadata.json").write_text(json.dumps({
    "id": "hemanthm2006/layer-comparison", "title": "layer-comparison", "code_file": "layer-comparison.py",
    "language": "python", "kernel_type": "script", "is_private": True, "enable_gpu": True, "enable_internet": False,
    "machine_shape": "NvidiaTeslaT4",
    "dataset_sources": ["hemanthm2006/icfd31k-streaming-chunks", "hemanthm2006/icfd31k-cross-domain",
                        "hemanthm2006/icfd31k-hinglish-fraud-detector"],
    "kernel_sources": ["hemanthm2006/turn-model-runner"]}, indent=2), encoding="utf-8")
print("kernel written to", out)
