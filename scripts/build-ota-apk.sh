#!/usr/bin/env bash
set -euo pipefail

# Usage:
#   ./scripts/build-ota-apk.sh [OUTPUT_DIR] [debug|release]
# Examples:
#   ./scripts/build-ota-apk.sh "$HOME/Desktop/ota-releases" debug
#   ./scripts/build-ota-apk.sh "$HOME/Desktop/ota-releases" release

OUTPUT_DIR="${1:-./spakifix apk}"
VARIANT="${2:-debug}"

case "$VARIANT" in
  debug)
    TASK="exportOtaDebugApk"
    ;;
  release)
    TASK="exportOtaReleaseApk"
    ;;
  *)
    echo "Invalid variant '$VARIANT'. Use 'debug' or 'release'."
    exit 1
    ;;
esac

mkdir -p "$OUTPUT_DIR"
ABS_OUTPUT_DIR="$(cd "$OUTPUT_DIR" && pwd)"

echo "Building OTA ($VARIANT) APK and exporting to: $ABS_OUTPUT_DIR"
./gradlew "$TASK" "-PapkOutputDir=$ABS_OUTPUT_DIR"
