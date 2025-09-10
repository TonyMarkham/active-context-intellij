package com.onlineentity.activecontext.service

import com.google.gson.Gson
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.notification.NotificationAction
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.ProjectManager
import com.intellij.util.messages.MessageBusConnection
import com.onlineentity.activecontext.util.EditorContextProvider
import com.sun.net.httpserver.HttpHandler
import com.sun.net.httpserver.HttpServer
import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.util.concurrent.Executors

@Service
class ActiveContextService : Disposable, PortChangeListener {

    private var server: HttpServer? = null
    private val gson = Gson()
    private val logger = thisLogger()
    private var messageBusConnection: MessageBusConnection? = null
    
    init {
        // Subscribe to port change notifications
        messageBusConnection = ApplicationManager.getApplication().messageBus.connect(this)
        messageBusConnection?.subscribe(PortChangeListener.TOPIC, this)
        
        // Start server with initial port
        startServer()
    }

    private fun startServer() {
        val settings = ActiveContextSettings.getInstance()
        validateAndStartServer(settings.serverPort)
    }

    private fun validateAndStartServer(port: Int): Boolean {
        // During restart, we expect our current port to be "in use" by our own server
        // So we stop the current server first, then check availability
        val wasRunning = server != null
        val currentPort = getCurrentServerPort()
        
        // Stop current server and wait for it to fully shut down
        if (wasRunning) {
            logger.info("Stopping current server before restart...")
            val portToWaitFor = currentPort ?: port
            stopServerAndWait(portToWaitFor)
        }
        
        // Now check if the port is available (should be free after stopping our server)
        if (!isPortAvailable(port)) {
            // If still not available, it's genuinely in use by another process
            logger.warn("Port $port is still in use after stopping our server - likely used by another process")
            showPortInUseNotification(port)
            
            // Try to restart the old server if we had one running on a different port
            if (wasRunning && currentPort != null && currentPort != port && isPortAvailable(currentPort)) {
                logger.info("Attempting to restart server on previous port $currentPort after failed port change")
                startServer(currentPort)
            }
            return false
        }
        
        return startServer(port)
    }
    
    private fun getCurrentServerPort(): Int? {
        return if (server != null) {
            val settings = ActiveContextSettings.getInstance()
            settings.serverPort
        } else {
            null
        }
    }
    
    private fun isPortAvailable(port: Int): Boolean {
        return try {
            ServerSocket(port).use { true }
        } catch (e: IOException) {
            false
        }
    }
    
    private fun showPortInUseNotification(port: Int) {
        val alternative = suggestAlternativePort(port)
        val message = if (alternative != null) {
            "Port $port is in use. Try port $alternative?"
        } else {
            "Port $port is in use. Please choose a different port in Settings."
        }
        
        val notification = NotificationGroupManager.getInstance()
            .getNotificationGroup("Active Context")
            .createNotification(
                "Active Context: Port Unavailable",
                message,
                NotificationType.WARNING
            )
            
        if (alternative != null) {
            notification.addAction(NotificationAction.createSimple("Use Port $alternative") {
                changePortAndRestart(alternative)
            })
        }
        
        notification.addAction(NotificationAction.createSimple("Open Settings") {
            openActiveContextSettings()
        })
        
        // Get current project for notification context
        val project = ProjectManager.getInstance().openProjects.firstOrNull()
        notification.notify(project)
    }
    
    private fun suggestAlternativePort(requestedPort: Int): Int? {
        val alternatives = listOf(
            requestedPort + 1,
            requestedPort + 10,
            8082, 8083, 8084, 8085,
            9001, 9002, 9090, 9091,
            4080, 4081, 4082
        ).filter { it != requestedPort && it in 1024..65535 }
        
        return alternatives.firstOrNull { isPortAvailable(it) }
    }
    
    private fun changePortAndRestart(newPort: Int) {
        val settings = ActiveContextSettings.getInstance()
        settings.serverPort = newPort
        
        if (validateAndStartServer(newPort)) {
            showSuccessNotification(newPort)
        }
    }
    
    private fun showSuccessNotification(port: Int) {
        NotificationGroupManager.getInstance()
            .getNotificationGroup("Active Context")
            .createNotification(
                "Active Context server started on port $port",
                NotificationType.INFORMATION
            )
            .notify(ProjectManager.getInstance().openProjects.firstOrNull())
    }
    
    private fun openActiveContextSettings() {
        val project = ProjectManager.getInstance().openProjects.firstOrNull()
        if (project != null) {
            com.intellij.openapi.options.ShowSettingsUtil.getInstance()
                .showSettingsDialog(project, "Active Context")
        }
    }

    private fun startServer(port: Int): Boolean {
        try {
            stopServer()
            
            server = HttpServer.create(InetSocketAddress("127.0.0.1", port), 0)
            server?.createContext("/context", createContextHandler())
            server?.executor = Executors.newFixedThreadPool(2)
            server?.start()
            
            logger.info("Active Context server started on http://127.0.0.1:$port/context")
            return true
        } catch (e: IOException) {
            logger.error("Failed to start Active Context server on port $port", e)
            return false
        }
    }

    private fun createContextHandler(): HttpHandler {
        return HttpHandler { exchange ->
            if (exchange.requestMethod == "GET") {
                try {
                    val context = EditorContextProvider.getCurrentContext()
                    
                    // Convert context to match VS Code format
                    val response = mapOf(
                        "filePath" to context.filePath,
                        "selectedText" to context.selectedText
                    )
                    
                    val jsonResponse = gson.toJson(response)
                    
                    exchange.responseHeaders.set("Content-Type", "application/json")
                    exchange.responseHeaders.set("Access-Control-Allow-Origin", "*")
                    exchange.sendResponseHeaders(200, jsonResponse.toByteArray().size.toLong())
                    
                    exchange.responseBody.use { outputStream ->
                        outputStream.write(jsonResponse.toByteArray())
                    }
                } catch (e: Exception) {
                    logger.error("Error processing context request", e)
                    sendErrorResponse(exchange, 500, "Internal Server Error")
                }
            } else {
                sendErrorResponse(exchange, 404, "Not Found")
            }
        }
    }

    private fun sendErrorResponse(exchange: com.sun.net.httpserver.HttpExchange, statusCode: Int, message: String) {
        try {
            val errorResponse = gson.toJson(mapOf("error" to message))
            exchange.responseHeaders.set("Content-Type", "application/json")
            exchange.sendResponseHeaders(statusCode, errorResponse.toByteArray().size.toLong())
            
            exchange.responseBody.use { outputStream ->
                outputStream.write(errorResponse.toByteArray())
            }
        } catch (e: IOException) {
            logger.error("Error sending error response", e)
        }
    }

    fun restartServer() {
        val settings = ActiveContextSettings.getInstance()
        logger.info("Restarting Active Context server on port ${settings.serverPort}")
        if (validateAndStartServer(settings.serverPort)) {
            showSuccessNotification(settings.serverPort)
        } else {
            logger.warn("Port ${settings.serverPort} unavailable. Server not restarted.")
        }
    }

    private fun stopServer() {
        server?.stop(1)
        server = null
    }
    
    private fun stopServerAndWait(port: Int = ActiveContextSettings.getInstance().serverPort, timeoutMillis: Long = 1500) {
        val start = System.currentTimeMillis()
        logger.debug("Stopping server and waiting for port $port to be released...")
        stopServer()
        
        // Wait for the port to become available, with a timeout
        var attempts = 0
        while (!isPortAvailable(port) && System.currentTimeMillis() - start < timeoutMillis) {
            attempts++
            try {
                Thread.sleep(50) // Check every 50ms
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                break
            }
        }
        
        val elapsed = System.currentTimeMillis() - start
        if (isPortAvailable(port)) {
            logger.debug("Port $port released after ${elapsed}ms ($attempts attempts)")
        } else {
            logger.warn("Port $port still not available after ${elapsed}ms timeout")
        }
    }

    override fun onPortChanged(newPort: Int) {
        logger.info("Port changed to $newPort, restarting server")
        startServer(newPort)
    }

    override fun dispose() {
        messageBusConnection?.disconnect()
        stopServer()
        logger.info("Active Context service disposed")
    }

    fun isServerRunning(): Boolean {
        return server != null
    }

    companion object {
        fun getInstance(): ActiveContextService =
            ApplicationManager.getApplication().getService(ActiveContextService::class.java)
    }
}
