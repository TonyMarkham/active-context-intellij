package com.onlineentity.activecontext.listener

import com.intellij.openapi.fileEditor.FileEditorManagerListener
import com.intellij.openapi.vfs.VirtualFile

/**
 * Listener for editor events - currently just a placeholder for future enhancements
 */
class EditorContextListener : FileEditorManagerListener {

    override fun fileOpened(source: com.intellij.openapi.fileEditor.FileEditorManager, file: VirtualFile) {
        // Future enhancement: Could cache or pre-process file information
    }

    override fun fileClosed(source: com.intellij.openapi.fileEditor.FileEditorManager, file: VirtualFile) {
        // Future enhancement: Could clean up cached data
    }

    override fun selectionChanged(event: com.intellij.openapi.fileEditor.FileEditorManagerEvent) {
        // Future enhancement: Could trigger real-time updates to external systems
    }
}
