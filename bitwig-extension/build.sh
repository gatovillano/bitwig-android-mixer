#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BITWIG_JAR="${BITWIG_JAR:-/opt/bitwig-studio/bin/bitwig.jar}"
OUT_DIR="$SCRIPT_DIR/build"
CLASSES_DIR="$OUT_DIR/classes"
DIST_FILE="$OUT_DIR/BitwigAndroidMixer.bwextension"

if [[ ! -f "$BITWIG_JAR" ]]; then
  echo "Error: bitwig.jar not found at $BITWIG_JAR" >&2
  exit 1
fi

rm -rf "$OUT_DIR"
mkdir -p "$CLASSES_DIR"

javac --release 17 \
  -cp "$BITWIG_JAR" \
  -d "$CLASSES_DIR" \
  "$SCRIPT_DIR"/src/main/java/com/bitwig/androidmixer/*.java

cp -r "$SCRIPT_DIR"/src/main/resources/* "$CLASSES_DIR"/
jar cf "$DIST_FILE" -C "$CLASSES_DIR" .

echo "Built: $DIST_FILE"
if [[ "${1:-}" == "--install" ]]; then
  EXT_DIR="$HOME/Bitwig Studio/Extensions"
  mkdir -p "$EXT_DIR"
  cp "$DIST_FILE" "$EXT_DIR/"
  echo "Installed to: $EXT_DIR/BitwigAndroidMixer.bwextension"
fi
