package com.onlineentity.activecontext.settings

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.options.ConfigurationException
import com.intellij.openapi.ui.ValidationInfo
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextField
import com.intellij.ui.JBColor
import java.awt.Font
import javax.swing.JTextArea
import java.awt.Color
import com.intellij.util.ui.FormBuilder
import com.onlineentity.activecontext.service.ActiveContextService
import com.onlineentity.activecontext.service.ActiveContextSettings
import java.io.IOException
import java.net.ServerSocket
import java.io.BufferedReader
import java.io.InputStreamReader
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener

class ActiveContextConfigurable : Configurable {

    private var serverPortField: JBTextField? = null
    private var validationTextArea: JTextArea? = null
    private var mainPanel: JPanel? = null

    override fun getDisplayName(): String = "Active Context"

    override fun createComponent(): JComponent? {
        serverPortField = JBTextField()
        
        // Create selectable validation text area (initially hidden)
        validationTextArea = JTextArea().apply {
            isEditable = false
            lineWrap = true
            wrapStyleWord = true
            background = Color(0,0,0,0) // transparent background to blend with panel
            foreground = JBColor.RED
            font = font.deriveFont(Font.PLAIN, font.size - 1f)
            border = null
            isVisible = false
        }
        
        // Add validation that updates as user types
        serverPortField?.document?.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent?) = updateValidationDisplay()
            override fun removeUpdate(e: DocumentEvent?) = updateValidationDisplay()
            override fun changedUpdate(e: DocumentEvent?) = updateValidationDisplay()
        })
        
        mainPanel = FormBuilder.createFormBuilder()
            .addLabeledComponent(JBLabel("Server Port:"), serverPortField!!, 1, false)
            .addComponent(validationTextArea!!, 0)
            .addComponentFillVertically(JPanel(), 0)
            .panel

        return mainPanel
    }
    
    private fun updateValidationDisplay() {
        val validationError = validate()
        
        if (validationError != null) {
            // Show validation error in both tooltip and selectable text area
            serverPortField?.toolTipText = validationError.message
            validationTextArea?.text = "⚠ ${validationError.message}"
            validationTextArea?.isVisible = true
        } else {
            // Hide validation error
            serverPortField?.toolTipText = null
            validationTextArea?.text = ""
            validationTextArea?.isVisible = false
        }
    }

    override fun isModified(): Boolean {
        val settings = ActiveContextSettings.getInstance()
        val portText = serverPortField?.text ?: ""
        
        return try {
            val enteredPort = portText.toInt()
            
            // If the port hasn't changed, not modified
            if (enteredPort == settings.serverPort) {
                return false
            }
            
            // If the port changed but is invalid, consider it not modified 
            // (this keeps Apply button disabled for invalid values)
            val validationError = validate()
            if (validationError != null) {
                return false
            }
            
            // Port changed and is valid
            return true
        } catch (e: NumberFormatException) {
            // Invalid number format - not considered modified (keeps Apply disabled)
            return false
        }
    }

    override fun apply() {
        // First validate the input
        val validationError = validate()
        if (validationError != null) {
            throw ConfigurationException(validationError.message)
        }
        
        val settings = ActiveContextSettings.getInstance()
        val portText = serverPortField?.text ?: ""
        
        try {
            val port = portText.toInt()
            
            // Check if we're changing to a different port
            if (port != settings.serverPort) {
                settings.serverPort = port
                
                // Restart server with new port (includes availability validation)
                val service = ActiveContextService.getInstance()
                service.restartServer()
            }
        } catch (e: NumberFormatException) {
            // Should not happen since validate() already checked this
        }
    }
    
    private fun isPortAvailable(port: Int): Boolean {
        return try {
            ServerSocket(port).use { true }
        } catch (e: IOException) {
            false
        }
    }
    
    private fun isCurrentServerPort(port: Int): Boolean {
        val settings = ActiveContextSettings.getInstance()
        return port == settings.serverPort
    }
    
    private fun isPortAvailableOrCurrent(port: Int): Boolean {
        // If it's the current server port, it's always "available" for our purposes
        if (isCurrentServerPort(port)) {
            return true
        }
        
        // Otherwise, check if the port is actually available
        return isPortAvailable(port)
    }
    
    private fun getProcessUsingPort(port: Int): String? {
        return try {
            when (getOperatingSystem()) {
                OperatingSystem.WINDOWS -> getProcessUsingPortWindows(port)
                OperatingSystem.LINUX -> getProcessUsingPortLinux(port)
                OperatingSystem.MACOS -> getProcessUsingPortMacOS(port)
                OperatingSystem.UNKNOWN -> null
            }
        } catch (e: Exception) {
            // If we can't determine the process, return null
            null
        }
    }
    
    private enum class OperatingSystem {
        WINDOWS, LINUX, MACOS, UNKNOWN
    }
    
    private fun getOperatingSystem(): OperatingSystem {
        val osName = System.getProperty("os.name").lowercase()
        return when {
            osName.contains("win") -> OperatingSystem.WINDOWS
            osName.contains("nix") || osName.contains("nux") || osName.contains("aix") -> OperatingSystem.LINUX
            osName.contains("mac") || osName.contains("darwin") -> OperatingSystem.MACOS
            else -> OperatingSystem.UNKNOWN
        }
    }
    
    private fun getProcessUsingPortWindows(port: Int): String? {
        // Use netstat to find the process using the port
        val process = ProcessBuilder("cmd", "/c", "netstat -ano | findstr :$port")
            .redirectErrorStream(true)
            .start()
        
        val reader = BufferedReader(InputStreamReader(process.inputStream))
        val lines = reader.readLines()
        process.waitFor()
        
        // Look for a line that shows our port in LISTENING state
        val listeningLine = lines.find { line ->
            line.contains(":$port ") && line.contains("LISTENING")
        }
        
        if (listeningLine != null) {
            // Extract PID from the line (last column)
            val pid = listeningLine.trim().split("\\s+".toRegex()).lastOrNull()
            
            if (pid != null && pid.isNotEmpty()) {
                // Get process name using tasklist
                val taskProcess = ProcessBuilder("cmd", "/c", "tasklist /fi \"PID eq $pid\" /fo csv /nh")
                    .redirectErrorStream(true)
                    .start()
                
                val taskReader = BufferedReader(InputStreamReader(taskProcess.inputStream))
                val taskLines = taskReader.readLines()
                taskProcess.waitFor()
                
                if (taskLines.isNotEmpty()) {
                    // Parse CSV output: "ProcessName","PID","SessionName","SessionNumber","MemUsage"
                    val processName = taskLines[0].split(",")[0].trim('"')
                    return "$processName (PID: $pid)"
                }
            }
        }
        
        return null
    }
    
    private fun getProcessUsingPortLinux(port: Int): String? {
        // Use ss or netstat to find the process using the port
        val process = ProcessBuilder("sh", "-c", "ss -tulpn | grep :$port || netstat -tulpn | grep :$port")
            .redirectErrorStream(true)
            .start()
        
        val reader = BufferedReader(InputStreamReader(process.inputStream))
        val lines = reader.readLines()
        process.waitFor()
        
        // Look for a line that shows our port in LISTEN state
        val listeningLine = lines.find { line ->
            line.contains(":$port ") && (line.contains("LISTEN") || line.contains("users"))
        }
        
        if (listeningLine != null) {
            // Extract PID and process name from ss output (format: users:(("processname",pid=1234,fd=5)))
            val usersPattern = "users:\\(\\(\"([^\"]+)\",pid=(\\d+)".toRegex()
            val match = usersPattern.find(listeningLine)
            
            if (match != null) {
                val processName = match.groupValues[1]
                val pid = match.groupValues[2]
                return "$processName (PID: $pid)"
            }
            
            // Fallback: try to extract PID from netstat format
            val netstatPattern = "(\\d+)/([^\\s]+)".toRegex()
            val netstatMatch = netstatPattern.find(listeningLine)
            
            if (netstatMatch != null) {
                val pid = netstatMatch.groupValues[1]
                val processName = netstatMatch.groupValues[2]
                return "$processName (PID: $pid)"
            }
        }
        
        return null
    }
    
    private fun getProcessUsingPortMacOS(port: Int): String? {
        // Use lsof to find the process using the port
        val process = ProcessBuilder("lsof", "-i", ":$port", "-P", "-n")
            .redirectErrorStream(true)
            .start()
        
        val reader = BufferedReader(InputStreamReader(process.inputStream))
        val lines = reader.readLines()
        process.waitFor()
        
        // Look for a line that shows our port in LISTEN state
        val listeningLine = lines.find { line ->
            line.contains(":$port ") && line.contains("LISTEN")
        }
        
        if (listeningLine != null) {
            // lsof output format: COMMAND PID USER FD TYPE DEVICE SIZE/OFF NODE NAME
            val parts = listeningLine.trim().split("\\s+".toRegex())
            if (parts.size >= 2) {
                val processName = parts[0]
                val pid = parts[1]
                return "$processName (PID: $pid)"
            }
        }
        
        return null
    }

    override fun reset() {
        val settings = ActiveContextSettings.getInstance()
        serverPortField?.text = settings.serverPort.toString()
    }

    fun validate(): ValidationInfo? {
        val portText = serverPortField?.text ?: ""
        
        return try {
            val port = portText.toInt()
            when {
                port !in 1..65535 -> {
                    ValidationInfo("Port must be between 1 and 65535", serverPortField)
                }
                isReservedPort(port) -> {
                    ValidationInfo("Port $port is reserved for system services. Use ports 1024+ or 49152-65535 for safety.", serverPortField)
                }
                port < 1024 -> {
                    ValidationInfo("Port $port requires admin privileges. Use ports 1024+ or 49152-65535 for safety.", serverPortField)
                }
                !isPortAvailableOrCurrent(port) -> {
                    val processInfo = getProcessUsingPort(port)
                    val message = if (processInfo != null) {
                        "Port $port is in use by $processInfo. Try a different port."
                    } else {
                        "Port $port is already in use by another process. Try a different port."
                    }
                    ValidationInfo(message, serverPortField)
                }
                else -> null
            }
        } catch (e: NumberFormatException) {
            ValidationInfo("Please enter a valid port number", serverPortField)
        }
    }
    
    private fun isReservedPort(port: Int): Boolean {
        // Common well-known ports that should be avoided
        val reservedPorts = setOf(
            // Web services
            80, 443, 8080, 8443,
            // SSH/Telnet/FTP
            22, 23, 21, 989, 990,
            // Email
            25, 110, 143, 993, 995,
            // DNS
            53,
            // Database
            3306, 5432, 1433, 1521,
            // Other common services
            137, 138, 139, 445, // SMB/NetBIOS
            161, 162, // SNMP
            389, 636, // LDAP
            514, // Syslog
            993, 995 // Secure email
        )
        return port in reservedPorts
    }

    override fun disposeUIResources() {
        mainPanel = null
        serverPortField = null
        validationTextArea = null
    }
}
