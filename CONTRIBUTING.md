# Contributing to Codex Go

Issues and pull requests are welcome in English or Chinese. 欢迎使用中文或英文提交问题和改进。

## Before you start

Search existing issues for the same behavior. For a new feature, explain what you were trying to do and where the current workflow gets in the way. Small changes that improve daily use are welcome, including clearer translations and accessibility fixes.

For a bug, include the app and Android versions, device or emulator, steps to reproduce, and expected and observed behavior. Remove private content from screenshots and logs. Use [private reporting](SECURITY.md) for security issues.

## Development

Follow the [build guide](docs/build.md). Keep each change focused on one behavior. Add a regression test for fixes and update all three language catalogs when changing user-facing text.

```sh
./gradlew -PuiSmoke :app:testDebugUnitTest :app:lintDebug
python3 tools/check_localization_resources.py
python3 tools/check_antigravity_protocol.py
python3 tools/check_runtime_reuse.py
```

For Android changes, describe what you checked on an emulator or device. Try a cold start, the back button and a large font. For work involving saved data, test reopening the app after a process restart. Only run the scripts under `tools/check_*.py` that change device settings on a disposable emulator.

Keep account files, recordings, raw test output, generated APKs, local notes and signing keys out of pull requests. Original contributions use the project’s [MIT license](LICENSE). Preserve upstream terms and attribution for third-party work.
