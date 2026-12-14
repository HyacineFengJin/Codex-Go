# Security

## Report a vulnerability

[Report privately on GitHub](https://github.com/HyacineFengJin/Codex-Go/security/advisories/new). Include the affected version, Android version, permissions involved, impact and minimal reproduction steps. Use a sample project with dummy data. Leave out account tokens, private keys, pairing codes and personal screenshots.

Security fixes target the latest stable release. Download signed packages from the [project releases](https://github.com/HyacineFengJin/Codex-Go/releases) and [verify the download](docs/build.md#verify-a-download).

## What the app can access

- The local CLI can read and change project files. Commands run inside the app's Linux environment. Treat code from an unfamiliar project with care.
- A model provider can receive prompts, files and tool output. Screen tools can send text and screenshots. An optional pre-reader can receive the same screenshot.
- Connected Accessibility, ADB, Shizuku and root grants can expose device capabilities to the agent. Use the least access you need. Disconnect or revoke each grant when finished.
- Keep sensitive content out of floating chat and notification replies. Review Android's lock screen notification settings.
- A plugin is a separate Android application. Review the publisher, Android permissions and requested tools before enabling it.
- Automatic CLI downloads are optional. The Android installer requires confirmation. You can turn off the independent runtime and restart the engine to use the bundled CLI.
