#!/usr/bin/env bash
set -euo pipefail

# One-time host script: fetch microsoft/trocr-small-handwritten, export to ONNX,
# INT8-quantize, and copy the resulting assets into app/src/main/assets/models/.
# Run once on the laptop before the first APK build.

MODEL_ID="microsoft/trocr-small-handwritten"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
OUT_DIR="$SCRIPT_DIR/../app/src/main/assets/models"
WORK_DIR="$(mktemp -d)"
export WORK_DIR

cleanup() { rm -rf "$WORK_DIR"; }
trap cleanup EXIT

python3 -m venv "$WORK_DIR/venv"
# shellcheck disable=SC1091
source "$WORK_DIR/venv/bin/activate"
pip install --quiet --upgrade pip
pip install --quiet "optimum[onnxruntime]==1.23.*" "transformers==4.45.*" pillow

optimum-cli export onnx \
    --model "$MODEL_ID" \
    --task image-to-text \
    "$WORK_DIR/onnx"

python3 - <<'PY'
import os
from onnxruntime.quantization import quantize_dynamic, QuantType
src = os.environ["WORK_DIR"] + "/onnx"
for f in ("encoder_model.onnx", "decoder_model.onnx"):
    quantize_dynamic(
        f"{src}/{f}",
        f"{src}/{f.replace('.onnx', '_int8.onnx')}",
        weight_type=QuantType.QInt8,
    )
PY

mkdir -p "$OUT_DIR"
cp "$WORK_DIR/onnx/encoder_model_int8.onnx"     "$OUT_DIR/encoder.onnx"
cp "$WORK_DIR/onnx/decoder_model_int8.onnx"     "$OUT_DIR/decoder.onnx"
cp "$WORK_DIR/onnx/tokenizer.json"              "$OUT_DIR/tokenizer.json"
cp "$WORK_DIR/onnx/preprocessor_config.json"    "$OUT_DIR/preprocessor_config.json"

echo "Asset sizes:"
du -h "$OUT_DIR"/*
echo
echo "Total:"
du -sh "$OUT_DIR"
echo "Done."
