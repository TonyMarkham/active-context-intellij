# LLM Context - Active Context IntelliJ Plugin

This document provides essential context for AI assistants working on this IntelliJ plugin. It captures key workflows, engineering lessons, and troubleshooting approaches discovered during development.

**Purpose**: Help new AI sessions quickly understand the project's technical patterns and avoid previously encountered pitfalls.

## CRITICAL AI WORKFLOW: Build Process

**When building this plugin, ALWAYS follow this sequence:**

1. **Redirect build output to log file:**
   ```
   ./gradlew build > build.log 2>&1
   ```

2. **Check exit status first:**
   - Windows: `$LASTEXITCODE` (0 = success)
   - Unix: `echo $?` (0 = success)

3. **Review build log summary before responding:**
   - Windows: `Get-Content build.log | Select-Object -Last 50`
   - Unix: `tail -50 build.log`

4. **Only then provide feedback to user about build status**

**Why this matters:**
- Build logs can be 1000+ lines and flood context windows
- Critical errors/warnings are usually at the end
- Build success/failure status is in the final lines
- You need to see actual results before telling user "build successful"

**Never assume build status without reviewing the log file first.**

## Build logs: keep noise out of the console/context

To avoid flooding interactive consoles or AI context with verbose build output, redirect builds to a log file and review summaries only.

### Windows (PowerShell)

- Run build and capture all output:
  - `./gradlew build > build.log 2>&1`
- Quick summary (last lines):
  - `Get-Content build.log | Select-Object -Last 50`
- Check exit status:
  - `$LASTEXITCODE` (0 means success)
- If issues occur, search the log:
  - `Select-String -Path build.log -Pattern "ERROR|FAILURE|EXCEPTION" -CaseSensitive`

### macOS/Linux (bash/zsh)

- Run build and capture all output:
  - `./gradlew build > build.log 2>&1`
- Quick summary (last lines):
  - `tail -n 50 build.log`
- Check exit status:
  - `echo $?` (0 means success)
- If issues occur, search the log:
  - `grep -E "ERROR|FAILURE|EXCEPTION" build.log`

### Guidelines

- Default to logging builds into `build.log` during interactive sessions.
- Only inspect the full log when errors are detected or deeper context is needed.
- Preserve logs for later debugging; rotate or rename as needed (e.g., `build-YYYYMMDD-HHMM.log`).

## Key engineering lessons (IntelliJ Platform)

- Threading: Access editor model data only inside a read action.
  - Use `ReadAction.compute { ... }` around PSI/editor reads to satisfy IntelliJ threading rules and avoid random exceptions.
- Robust port management for the REST server:
  - Validate port availability before starting or restarting.
  - When restarting, stop the current server and wait until the port is fully released before binding (with a bounded timeout).
  - Be self-aware: don’t treat the plugin’s currently running port as a conflict during validation.
  - Provide user-friendly notifications with suggested alternative ports and quick actions (switch port, open settings).
- **IntelliJ version targeting (critical for plugin compatibility)**:
  - Set `intellij.version` in build.gradle.kts to your minimum supported version (we use "2024.3")
  - Use `sinceBuild` to specify minimum build number ("243" for 2024.3)
  - Use `untilBuild` with wildcards to support future versions ("259.*" covers all 2025.x versions)
  - **Key insight**: Build numbers increment with each release (241=2024.1, 242=2024.2, 243=2024.3, 251=2025.1, etc.)
  - **RustRover/other JetBrains IDEs**: Share build numbers with IntelliJ IDEA, so "259.*" covers RustRover 2025.x too
  - Always test with the actual IDE versions your users will have
- Kotlin stdlib version conflicts:
  - Watch for warnings in build logs; prefer platform-aligned dependencies
  - IntelliJ plugin framework provides its own Kotlin runtime
- Logs and diagnostics:
  - Build logs: `build.log` in project root (captured via redirection).
  - IDE logs: Help → “Show Log in Explorer” (idea.log) for runtime issues and notifications.

## Suggested safe port ranges

- User ports (49152–65535) are generally safest for local tools.
- Avoid common service ports and those already in use on your machine.

## CI suggestion

- In CI, always archive `build.log` as an artifact on failure.
- Consider `--stacktrace`/`--info`/`--debug` flags in CI builds when debugging intermittent failures.

## Project Architecture (key files)

- `ActiveContextService.kt` - Core HTTP server, port validation, lifecycle management
- `EditorContextProvider.kt` - Extracts file path/selection from IntelliJ editor (uses ReadAction)
- `ActiveContextConfigurable.kt` - Settings UI for port configuration
- `RestartServerAction.kt` - Tools menu action for manual server restart
- `plugin.xml` - Plugin descriptor with compatibility range 2024.3+

## Common error patterns encountered

1. **REST API returns 500 Internal Server Error**
   - **Symptom**: API endpoint returns server error when accessed
   - **Root Cause**: Accessing IntelliJ editor model data outside of proper read action
   - **Fix**: Wrap editor/PSI access in `ReadAction.compute { ... }`
   - **Location**: `EditorContextProvider.kt`
   - **How we found it**: Initially worked on default port, failed on custom port 4080

2. **"Read access is not allowed from EDT/write-command/background thread"**
   - **Same issue as above**, different error message
   - **Fix**: Wrap editor/PSI access in `ReadAction.compute { ... }`

3. **"Port already in use" on server restart**
   - **Fix**: Stop current server and wait with timeout before starting new one
   - **Implementation**: `stopServerAndWait()` method

4. **Port validation false positives during restart**
   - **Problem**: Plugin suggests alternative ports even when restarting its own server
   - **Root Cause**: Checking port availability before stopping current server
   - **Fix**: Stop current server first, then validate new port

5. **Server restart fails due to port not released**
   - **Problem**: New server tries to bind before old server fully releases port
   - **Fix**: Implement bounded wait after server stop (`stopServerAndWait` with timeout)

6. **Plugin not loading in newer IntelliJ versions**
   - **Fix**: Update compatibility range in `plugin.xml` (currently 2024.3+)

7. **Memory leak warnings in IntelliJ logs**
   - **Status**: Platform issue, not plugin-related - can be ignored
   - **Pattern**: "disposables in the environment" warnings

8. **Kotlin stdlib version conflict warnings**
   - **Status**: Warning only, doesn't affect functionality
   - **Approach**: Prefer platform-aligned dependencies over explicit versions

## IntelliJ version targeting (essential for new plugins)

**Problem**: IntelliJ plugins must declare supported IDE versions correctly or they won't load/install.

### Version number system
- Build numbers follow pattern: `{year}{release}` (e.g., 243 = 2024.3, 251 = 2025.1)
- All JetBrains IDEs share the same build number scheme (IntelliJ, PyCharm, RustRover, etc.)

### Configuration locations

**build.gradle.kts**:
```kotlin
intellij {
    version.set("2024.3")  // Platform version to build against
    type.set("IC")         // IC=Community, IU=Ultimate
}

tasks {
    patchPluginXml {
        sinceBuild.set("243")      // Minimum supported (2024.3)
        untilBuild.set("259.*")    // Maximum supported (all 2025.x)
    }
}
```

### Common targeting strategies

1. **Conservative (our approach)**: Target recent LTS-like version
   - `sinceBuild: "243"` (2024.3)
   - `untilBuild: "259.*"` (covers all 2025.x including future releases)

2. **Aggressive compatibility**: Support older versions
   - `sinceBuild: "233"` (2023.3) - but may require conditional API usage
   - `untilBuild: "259.*"`

3. **Latest-only**: For cutting-edge features
   - `sinceBuild: "243"` (2024.3)
   - `untilBuild: "243.*"` (only 2024.3.x)

### Testing approach
- Always test on both minimum (`sinceBuild`) and current target versions
- RustRover/PyCharm/etc. use same build numbers as IntelliJ IDEA
- Use `./gradlew runIde` to test in development environment

### Build number reference (common versions)
- 233.* = 2023.3
- 241.* = 2024.1  
- 242.* = 2024.2
- 243.* = 2024.3 (our minimum)
- 251.* = 2025.1
- 252.* = 2025.2
- 259.* = 2025.9 (our maximum)

## Key IntelliJ Platform APIs used

- `ApplicationManager.getApplication().executeOnPooledThread()` - Background tasks
- `ReadAction.compute()` - Thread-safe editor access
- `FileEditorManager.getInstance()` - Active editor detection
- `NotificationGroupManager` - User notifications
- `PersistentStateComponent` - Settings persistence

## Testing approach

1. **Build and review logs**: 
   - `./gradlew build > build.log 2>&1`
   - **MUST check**: `Get-Content build.log | Select-Object -Last 50` (Windows) or `tail -50 build.log` (Unix)
   - **MUST verify**: Build succeeded before proceeding
   - Install ZIP only after confirming clean build
2. **API test**: `curl http://localhost:3000/context`
3. **Port validation test**: Change port in settings, verify notifications
4. **Threading test**: Select text in various files, ensure no read action exceptions

## Development workflow lessons

1. **Always test API on different ports**
   - Issues may only manifest on non-default ports
   - Test both default (3000) and custom ports (e.g., 4080)

2. **Build and test iteratively**
   - Use build log redirection: `./gradlew build > build.log 2>&1`
   - Install ZIP and test API immediately: `curl http://localhost:PORT/context`
   - Don't assume threading issues will show up in development IDE

3. **Port management testing sequence**
   - Test server start on fresh port
   - Test server restart on same port
   - Test port change in settings
   - Verify notifications appear correctly

4. **Context window management**
   - Redirect verbose outputs to log files
   - Only review summaries unless debugging specific issues
   - Create persistent documentation (like this file) for lessons learned

## Plugin installation (development)

- File → Settings → Plugins → ⚙ → Install Plugin from Disk
- Select: `build/distributions/active-context-intellij-1.0-SNAPSHOT.zip`
- Restart IDE required

## Quick commands (reference)

- PowerShell: `./gradlew build > build.log 2>&1; if ($LASTEXITCODE -ne 0) { Get-Content build.log | Select-Object -Last 200 }`
- Bash: `./gradlew build > build.log 2>&1 || tail -n 200 build.log`

