# Building Codex Go

Use JDK 21, Android SDK 36, Build Tools 36.0.0, Python 3.11 or later, GNU binutils and a Linux host. Set `JAVA_HOME` and `ANDROID_HOME`. Use the Gradle wrapper in the repository.

## Check the UI and JVM code

```sh
./gradlew -PuiSmoke :app:testDebugUnitTest :app:lintDebug
python3 tools/check_localization_resources.py
```

The lightweight build skips native packaging. Use a full build for CLI and project operations.

## Build for a phone

Some pinned Termux and Alpine versions have left their mirrors. The following command reuses the matching Linux dependencies in the previous release and downloads the Codex package from the current lock.

```sh
mkdir -p .gradle/inputs
curl -fL https://github.com/HyacineFengJin/Codex-Go/releases/download/v0.23.0/codex-go.apk \
  -o .gradle/inputs/base.apk
CODEX_GO_RUNTIME_APK=.gradle/inputs/base.apk \
CODEX_GO_RUNTIME_APK_SHA256=88629eada4ae6e3729db947e23f501dc93ed05f570cf606c229a465e95daf42a \
bash tools/build_apk.sh arm64-v8a
```

The script checks the base APK digest and runtime inputs, assembles a debug APK, and runs JVM tests and lint. The output is `artifacts/codex-go.apk`. To prepare a full x86_64 emulator build, run `bash tools/build_apk.sh x86_64`. Its outputs are in `.gradle/validation/`.

## Independent CLI

```sh
python3 tools/prepare_runtime.py --abi arm64-v8a --cli-pack
./gradlew -PruntimeAbi=arm64-v8a :codex-runtime:assembleDebug
```

Use the same signing key for both packages. Android enforces the signing identity across upgrades. A locally signed build cannot update a public build signed with another key. Export your work before uninstalling an app.

For non-debuggable builds, prepare both ARM64 bundles first. Set `CODEX_GO_KEYSTORE` to the path of your single-key Android keystore and provide `CODEX_GO_STORE_PASSWORD` through a secret store. Run `bash tools/build_release.sh`. The signed APKs appear under `.gradle/dist/`.

## Verify a download

Download the desired APK and `SHA256SUMS` from the same [release](https://github.com/HyacineFengJin/Codex-Go/releases). Run these commands in the download directory with Android Build Tools on your path.

```sh
sha256sum -c --ignore-missing SHA256SUMS
apksigner verify --print-certs codex-go.apk
```

The 0.24.0 packages retain the Android signing certificate used by previous builds. Its SHA-256 fingerprint is `99e29244ab95c5ee11c29f4019baa198ee265832633885f42fc095007ad20d47`.

## How updates work

The app checks stable releases of this repository. Independent updates require a matching `codex-cli-<version>-<abi>.apk`, a GitHub SHA-256 digest and the expected size. The app verifies the archive signature, package name, metadata, ABI and native entry point before handing the file to Android. The OS installs executable files. On startup, the app checks the independent CLI version and falls back to the bundled engine if startup fails.

Maintainers can ship a CLI package independently under a `cli-v<version>` tag. Keep the latest app release as the default download. Include matching source materials and checksums with all distributed binaries. See [licenses](../licenses/README.md).
