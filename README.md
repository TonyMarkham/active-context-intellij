# Active Context for IntelliJ

Expose your active editor context (file path + selected text) via a local HTTP endpoint for seamless integration with AI tools, scripts, and automation.

## What it does

- Provides an HTTP endpoint that returns:
  - Current file path in the active editor
  - Currently selected text (if any)
- Works across JetBrains IDEs based on IntelliJ Platform 2024.3+
- Runs locally only (localhost)

## Install

1) From a ZIP file (recommended)
- Download or build the plugin ZIP
- In your IDE: File → Settings → Plugins → ⚙ → Install Plugin from Disk…
- Select `build/distributions/active-context-intellij-1.0-SNAPSHOT.zip`
- Restart the IDE

2) From source (advanced users)
- Build with Gradle: `./gradlew buildPlugin`
- Install the generated ZIP as above

## Use

- Default API endpoint (configurable port):
  - GET http://localhost:3000/context

Example response:
```json
{
  "filePath": "D:/projects/my-app/src/main/kotlin/Main.kt",
  "selectedText": "fun main() {\n    println(\"Hello World\")\n}"
}
```

## Configure

- Settings → Tools → Active Context
- Options:
  - Server Port (default 3000)
- Actions:
  - Restart server

Notes:
- The plugin validates whether the chosen port is available and suggests alternatives when needed.
- The server binds to 127.0.0.1 only (local access).

## Troubleshooting

- “Port already in use”
  - Choose a different port in Settings → Tools → Active Context
  - Or use the notification action to switch to a suggested port
- Empty response
  - Ensure a file is open and optionally a selection is active
- Where to view logs
  - IDE logs: Help → Show Log in Explorer

## Integrations

- Simple curl test:
```bash
curl http://localhost:3000/context
```
- Node / TypeScript example:
```ts
const res = await fetch('http://localhost:3000/context');
const { filePath, selectedText } = await res.json();
```

## Compatibility

- IntelliJ Platform: 2024.3+
- Works with JetBrains IDEs like IntelliJ IDEA, PyCharm, WebStorm, RustRover, etc.
- OS: Windows, macOS, Linux

## Privacy & Security

- Local-only server (localhost)
- No data is stored or sent externally by this plugin

## Support

- File issues in the parent Course Annotations repository, or contact the maintainer.

---

Developers: see README-dev.md and docs/LLM_CONTEXT.md for development details.

