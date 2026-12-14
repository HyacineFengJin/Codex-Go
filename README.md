# Codex Go

[简体中文](README.zh-CN.md) · [Download for Android](https://github.com/HyacineFengJin/Codex-Go/releases/latest/download/codex-go.apk) · [Release notes](docs/release.md) · [Contributing](CONTRIBUTING.md)

Run Codex CLI on an Android phone. Open a project, ask Codex to make a change, review the diff, and export the result. Keep chatting in a floating window while you test what you built.

**Android 11+ · ARM64 · English, 简体中文 and 繁體中文**

<p>
  <img src="docs/assets/home-0.24.png" width="215" alt="Home screen with project tasks and a model picker">
  <img src="docs/assets/persistent-0.24.png" width="215" alt="Persistent reasoning in the effort panel">
  <img src="docs/assets/controls-0.24.png" width="215" alt="Quick controls for phone access and floating chat">
</p>

The CLI and workspace run locally. Model requests use your connected account or configured provider and require network access. You can work with project files without a computer, root, or Android accessibility access.

## Get started

1. Install **[codex-go.apk](https://github.com/HyacineFengJin/Codex-Go/releases/latest/download/codex-go.apk)**. It includes Codex CLI 0.177.4, Python, Node.js, Git and a Linux environment. Allow space for first-run extraction.
2. Tap **Start Codex**. Sign in using the device code in your browser, then return to the app.
3. Import files with **+** or share them from another Android app. Try asking Codex to explain a project and suggest one small change. Review the requested actions before approving them.

## Choose how Codex works

| Control | What it does |
| --- | --- |
| Model | Search by name or ID. Refresh the catalog after changing accounts. |
| Effort | Drag to a supported level, including Ultra. Tap **∞** for Persistent and tap again to return. The reset button restores the model’s default effort. |
| Lightning in the effort panel | Toggle Fast or open the speed menu when Ultrafast is available. Accelerated modes can use more allowance. |
| Floating chat | Drag the header, copy the latest reply, collapse to a bubble, or close the overlay. A conversation keeps its own draft. |
| Notification reply | Send a quick message without switching apps. Check held messages if the target conversation changed. |

The running CLI supplies the model catalog. The service checks access for your account.

## Optional phone access

- Accessibility can read the current interface and perform gestures. Wireless debugging adds Android Shell and a second route for screen interaction. You can use both together. Wired ADB, Shizuku and root are other shell options.
- A connected grant can immediately make tools available to the agent. Pause phone access from the controls or revoke permissions in Android settings when finished.
- Optional screen pre-reading can send structured screen text first. An optional helper model receives the current screenshot and summarizes it. Codex decides what to do and can request the original frame. Screen contents can reach your provider and helper calls can use your allowance.
- The status capsule distinguishes live screen reading from analysis of a captured image. Blue edges indicate live access.

See the [security guide](SECURITY.md) before enabling phone tools or installing plugins.

## Updates

The main APK is enough for a fresh install. Under **Settings → About**, check for a newer CLI or opt into automatic downloads. On unmetered networks, the app checks on open up to once a day. It fetches a signed Android package from this project’s stable GitHub releases. Android asks you to confirm installation. Stop the engine first and restart it afterward.

To switch back, disable **Independent CLI** and restart the engine. Your projects and conversations stay with the main app. See [build and update details](docs/build.md) for verification and packaging.

## Development

- [Build from source](docs/build.md) · [Contribute](CONTRIBUTING.md)
- [Plugin interface](docs/plugins.md) · [Example Android plugin](examples/text-tools) · [Architecture](docs/architecture.md)

This is an independent community project, unaffiliated with OpenAI. Original contributions are [MIT licensed](LICENSE). [Third-party software, names, artwork and source materials](licenses/README.md) retain their original terms.
