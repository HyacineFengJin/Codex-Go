# Architecture

Codex Go is a Kotlin and Jetpack Compose app. The foreground service owns the session and the UI observes its state. The main Android module is [app](../app). The optional native runtime is packaged by [codex-runtime](../codex-runtime).

## From a message to a turn

1. The composer, notification reply or floating window identifies a project and a conversation. The service checks the destination again before sending. If the target changes, a quick message can be held for review.
2. `EngineService` starts or resumes the thread over JSON-RPC. It loads the model catalog from the running CLI, checks saved effort and speed against that catalog, and sends the selected options with the turn.
3. The CLI requests inference from the configured provider. `Timeline` merges incremental events by item ID. Approval requests go to the user. Dynamic tools return results to the same turn.
4. The app tracks unsent drafts, interrupted submissions and queued messages separately. After interruption, it restores the conversation and keeps queued work paused until the user continues.

## Storage and runtime

`RuntimeEnvironment` prepares a private Linux filesystem and starts the CLI through PRoot. The default workspace maps to `/workspace`, while additional projects use `/projects/<id>`. Account state, history and workspaces live separately from the replaceable runtime. Uninstalling the main app can delete that data.

`InstalledCli` validates a separately installed runtime and uses its native library directory. Android installs the executable files. The main app can fall back to its bundled copy. See [build and updates](build.md).

## Android integrations

- `PhoneAccessService` reads accessibility nodes and performs gestures. Wireless debugging can supplement it. The shell backend is selected independently.
- A pre-read result can reference one captured frame. A request for that original checks the frame identity, rotation and freshness. Those checks apply to retrieving that image. Taps and swipes use current screen coordinates.
- `CodexPreReader` runs a separate request for visual facts when enabled. It receives the current capture without the main task, history or tools. The main agent decides how to proceed.
- History image compression uses a per-conversation archive. Live observations retain their original capture.
- Android plugins run in separate applications and exchange versioned messages with the host. See the [plugin contract](plugins.md).

## Source map

| Package | Responsibility |
| --- | --- |
| [runtime](../app/src/main/java/dev/codex/go/runtime) | Service lifecycle, model options, runtime preparation, updates and recovery |
| [protocol](../app/src/main/java/dev/codex/go/protocol) | JSON-RPC, events and conversation items |
| [files](../app/src/main/java/dev/codex/go/files) | Projects, attachments, imports, exports and drafts |
| [phone](../app/src/main/java/dev/codex/go/phone) | Accessibility, screen evidence, overlays and phone actions |
| [ui](../app/src/main/java/dev/codex/go/ui) | Compose screens, quick controls and floating chat |
| [i18n](../app/src/main/java/dev/codex/go/i18n) | Language selection and localized labels |
