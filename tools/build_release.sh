#!/usr/bin/env bash
# Sign pre-prepared ARM64 bundles. Keep the keystore outside the repository.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${CODEX_GO_KEYSTORE:?Provide the Android signing keystore path}"
: "${CODEX_GO_STORE_PASSWORD:?Provide the keystore password in the environment}"
export JAVA_HOME="${JAVA_HOME:-$HOME/.cache/codex-go/jdk}"
export PATH="$JAVA_HOME/bin:$PATH"
sdk="${ANDROID_HOME:-$HOME/Android/Sdk}/build-tools/36.0.0"
dest=.gradle/dist
mkdir -p "$dest"
cli_version=$(python3 -c 'import json;print(next(r["version"] for r in json.load(open("tools/runtime.lock.json")) if r["kind"]=="codex"))')
cli="$dest/codex-cli-$cli_version-arm64-v8a.apk"
./gradlew -PruntimeAbi=arm64-v8a :app:assembleRelease :codex-runtime:assembleRelease --console=plain
sign_android_package() {
    local module=$1 target=$2
    "$sdk/apksigner" sign --ks "$CODEX_GO_KEYSTORE" --ks-pass env:CODEX_GO_STORE_PASSWORD --v4-signing-enabled false \
        --out "$target" "$module/build/outputs/apk/release/$module-release-unsigned.apk"
    "$sdk/apksigner" verify --print-certs "$target"
    "$sdk/aapt" dump badging "$target" > "$dest/$module-badging.txt"
    if grep -q application-debuggable "$dest/$module-badging.txt"; then echo "Debuggable package" >&2; exit 1; fi
}
sign_android_package app "$dest/codex-go.apk"
sign_android_package codex-runtime "$cli"
sha256sum "$dest/codex-go.apk" "$cli"
