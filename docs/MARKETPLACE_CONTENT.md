# Marketplace Content for Active Context Plugin

## Short Description (One-liner)
Exposes your active editor's file path and selected text via a local REST API—perfect for AI tools, automation, and MCP integrations.

## Long Description (HTML Formatted)

```html
<p><strong>Active Context</strong> bridges the gap between your JetBrains IDE and external tools by exposing your current editor state through a simple REST API.</p>

<h3>🚀 What it does</h3>
<ul>
  <li><strong>REST API</strong>: <code>GET http://localhost:{port}/context</code> returns JSON with current file path and selected text</li>
  <li><strong>Cross-platform</strong>: Works on Windows, macOS, and Linux</li>
  <li><strong>Multi-IDE</strong>: Supports all JetBrains IDEs (IntelliJ IDEA, PyCharm, WebStorm, RustRover, etc.)</li>
  <li><strong>Localhost only</strong>: Secure, no external network access</li>
</ul>

<h3>🔧 Key Features</h3>
<ul>
  <li><strong>Smart Tools Menu</strong>: Tools → Active Context with Restart Server, Scan Available Ports, and Open Settings</li>
  <li><strong>Intelligent Port Management</strong>: Real-time validation prevents reserved/privileged ports and detects conflicts</li>
  <li><strong>Process Detection</strong>: Shows exactly which process is using a port (e.g., "Port 3000 is in use by Code.exe (PID: 35596)")</li>
  <li><strong>User-Friendly UI</strong>: Copyable error messages, dynamic validation, helpful notifications</li>
  <li><strong>Cross-platform Process Detection</strong>: Works with Windows, Linux, and macOS system tools</li>
</ul>

<h3>💡 Perfect for</h3>
<ul>
  <li><strong>AI Tools & LLMs</strong>: Feed current context to ChatGPT, Claude, or custom AI workflows</li>
  <li><strong>MCP Servers</strong>: Model Context Protocol integrations for AI-powered development</li>
  <li><strong>Automation Scripts</strong>: Python, Node.js, or shell scripts that need current editor state</li>
  <li><strong>External Analyzers</strong>: Code quality tools, formatters, or custom processors</li>
  <li><strong>Documentation Tools</strong>: Auto-generate docs from current file/selection</li>
</ul>

<h3>🎯 Quick Start</h3>
<ol>
  <li>Install plugin and restart your IDE</li>
  <li>Tools → Active Context → Open Settings (choose port, default 3000)</li>
  <li>Tools → Active Context → Restart Server</li>
  <li>Test: <code>curl http://localhost:3000/context</code></li>
</ol>

<h3>🔒 Privacy & Security</h3>
<ul>
  <li><strong>Localhost only</strong>: Server binds to 127.0.0.1 (not accessible externally)</li>
  <li><strong>No data storage</strong>: Context fetched on-demand, not cached or transmitted</li>
  <li><strong>Minimal exposure</strong>: Only file path and selected text (no file contents unless selected)</li>
</ul>

<h3>🛠️ Example Response</h3>
<pre><code>{
  "filePath": "/path/to/your/current/file.py",
  "selectedText": "def hello_world():\n    print('Hello, World!')"
}</code></pre>

<h3>📋 Compatibility</h3>
<ul>
  <li><strong>Platform</strong>: IntelliJ Platform 2024.3+ (build 243+)</li>
  <li><strong>IDEs</strong>: IntelliJ IDEA, PyCharm, WebStorm, RustRover, PhpStorm, GoLand, CLion, etc.</li>
  <li><strong>OS</strong>: Windows, macOS, Linux</li>
</ul>

<p><strong>Note</strong>: This plugin provides the same API format as the VS Code Active Context extension, enabling cross-editor workflows.</p>
```

## Tags/Categories
- Integration
- Tools  
- REST
- Automation
- AI
- External Tools
- MCP
- Developer Tools

## Release Notes (v1.0.0)
```html
<ul>
  <li>Initial release (1.0.0)</li>
  <li>REST API: GET /context returns filePath and selectedText</li>
  <li>Tools → Active Context: Restart Server, Scan Available Ports, Open Settings</li>
  <li>Real-time port validation: reserved/privileged/in-use detection with process details</li>
  <li>Cross-platform process detection (Windows/Linux/macOS)</li>
  <li>Improved UX: copyable error messages and detailed notifications</li>
</ul>
```

## Suggested Screenshots (if adding later)
1. **Tools Menu**: Tools → Active Context expanded showing all three options
2. **Settings Panel**: Port field with real-time validation showing "Port 80 is reserved for system services"
3. **Process Detection**: Validation message showing "Port 3000 is in use by Code.exe (PID: 35596)"
4. **Port Scanner**: Dialog showing available ports with progress bar
5. **Terminal/API**: `curl http://localhost:3000/context` with JSON response

## Ready Files for Upload
- **Plugin ZIP**: `build/distributions/active-context-intellij-1.0.0.zip`
- **Icons**: SVG + PNG (40x40, 80x80) included in ZIP
- **Version**: 1.0.0 (release, not snapshot)
- **Change Notes**: Included in plugin.xml via patchPluginXml

## Marketplace URL Structure
- **Plugin ID**: `com.onlineentity.active-context`
- **Display Name**: Active Context
- **Vendor**: OnlineEntity
- **License**: MIT

## Pricing
- **Free** (recommended for initial release)
- Can be changed later if adding premium features
