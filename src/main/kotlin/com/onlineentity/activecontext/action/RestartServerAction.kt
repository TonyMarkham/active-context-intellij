package com.onlineentity.activecontext.action

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.onlineentity.activecontext.service.ActiveContextService

class RestartServerAction : AnAction("Restart Active Context Server") {

    override fun actionPerformed(e: AnActionEvent) {
        val service = ActiveContextService.getInstance()
        
        // Try to restart server (includes port validation)
        service.restartServer()
        
        // Success notification is now handled by the service itself
        // Only show notification if restart was successful and no validation issues occurred
    }
}
