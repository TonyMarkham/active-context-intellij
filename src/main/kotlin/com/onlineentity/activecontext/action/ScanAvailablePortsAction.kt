package com.onlineentity.activecontext.action

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.onlineentity.activecontext.service.ActiveContextService
import com.onlineentity.activecontext.service.ActiveContextSettings
import java.net.ServerSocket
import java.util.concurrent.ConcurrentLinkedQueue

class ScanAvailablePortsAction : AnAction() {

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val activeContextService = ApplicationManager.getApplication().getService(ActiveContextService::class.java)
        val settings = ApplicationManager.getApplication().getService(ActiveContextSettings::class.java)
        
        val currentPort = settings.serverPort
        val currentServerRunning = activeContextService.isServerRunning()
        
        ProgressManager.getInstance().run(object : Task.Backgroundable(project, "Scanning Available Ports", true) {
            override fun run(indicator: ProgressIndicator) {
                indicator.text = "Starting port scan..."
                indicator.fraction = 0.0
                
                // Add small delay to ensure progress dialog shows
                Thread.sleep(500)
                
                indicator.text2 = "Scanning common ports (3000-3100)..."
                val availablePorts = scanPortRange(3000, 3100, indicator)
                
                if (!indicator.isCanceled) {
                    indicator.text2 = "Scanning user ports (49152-49200)..."
                    val userPorts = scanPortRange(49152, 49200, indicator)
                    
                    ApplicationManager.getApplication().invokeLater {
                        if (!indicator.isCanceled) {
                            showPortScanResults(project, availablePorts, userPorts, currentPort, currentServerRunning)
                        }
                    }
                }
            }
        })
    }
    
    private fun scanPortRange(startPort: Int, endPort: Int, indicator: ProgressIndicator): List<Int> {
        val availablePorts = ConcurrentLinkedQueue<Int>()
        val totalPorts = endPort - startPort + 1
        var scannedPorts = 0
        
        for (port in startPort..endPort) {
            if (indicator.isCanceled) {
                break
            }
            
            indicator.text = "Scanning port $port..."
            indicator.fraction = scannedPorts.toDouble() / totalPorts
            
            if (isPortAvailable(port)) {
                availablePorts.add(port)
            }
            
            // Small delay to make scanning visible and prevent overwhelming the system
            Thread.sleep(10)
            
            scannedPorts++
        }
        
        return availablePorts.sorted()
    }
    
    private fun isPortAvailable(port: Int): Boolean {
        return try {
            ServerSocket(port).use { true }
        } catch (e: Exception) {
            false
        }
    }
    
    private fun showPortScanResults(
        project: Project,
        commonPorts: List<Int>,
        userPorts: List<Int>,
        currentPort: Int,
        currentServerRunning: Boolean
    ) {
        val sb = StringBuilder()
        sb.append("Port Scan Results\n\n")
        
        sb.append("Current Configuration:\n")
        sb.append("• Port: $currentPort ")
        if (currentServerRunning) {
            sb.append("(Server Running)\n")
        } else {
            sb.append("(Server Stopped)\n")
        }
        sb.append("\n")
        
        sb.append("Available Common Ports (3000-3100):\n")
        if (commonPorts.isEmpty()) {
            sb.append("• None available in this range\n")
        } else {
            commonPorts.take(10).forEach { port ->
                sb.append("• $port")
                if (port == currentPort) sb.append(" (current)")
                sb.append("\n")
            }
            if (commonPorts.size > 10) {
                sb.append("• ... and ${commonPorts.size - 10} more\n")
            }
        }
        sb.append("\n")
        
        sb.append("Available User Ports (49152-49200):\n")
        if (userPorts.isEmpty()) {
            sb.append("• None available in this range\n")
        } else {
            userPorts.take(10).forEach { port ->
                sb.append("• $port")
                if (port == currentPort) sb.append(" (current)")
                sb.append("\n")
            }
            if (userPorts.size > 10) {
                sb.append("• ... and ${userPorts.size - 10} more\n")
            }
        }
        
        sb.append("\nTo change ports: File → Settings → Tools → Active Context")
        
        Messages.showInfoMessage(
            project,
            sb.toString(),
            "Active Context - Port Scan Results"
        )
    }
}
