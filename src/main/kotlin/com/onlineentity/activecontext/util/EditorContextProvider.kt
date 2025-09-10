package com.onlineentity.activecontext.util

import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.ProjectManager
import com.onlineentity.activecontext.model.EditorContext

/**
 * Utility class to get current editor context information
 */
object EditorContextProvider {
    
    private val logger = thisLogger()
    
    /**
     * Gets the current editor context including file path and selected text
     * Uses ReadAction to ensure safe access to IntelliJ's model from background threads
     */
    fun getCurrentContext(): EditorContext {
        return try {
            ReadAction.compute<EditorContext, RuntimeException> {
                getContextInReadAction()
            }
        } catch (e: Exception) {
            logger.error("Error getting current editor context", e)
            EditorContext("", "")
        }
    }
    
    private fun getContextInReadAction(): EditorContext {
        try {
            val project = ProjectManager.getInstance().openProjects.firstOrNull()
            if (project == null || project.isDisposed) {
                logger.debug("No open project found")
                return EditorContext("", "")
            }

            val fileEditorManager = FileEditorManager.getInstance(project)
            val selectedEditor = fileEditorManager.selectedTextEditor
            
            if (selectedEditor == null) {
                logger.debug("No selected text editor found")
                return EditorContext("", "")
            }

            val virtualFile = fileEditorManager.selectedFiles.firstOrNull()
            val filePath = normalizeFilePath(virtualFile?.path ?: "")
            
            val selectedText = getSelectedText(selectedEditor)
            
            logger.debug("Context retrieved: filePath=$filePath, selectedText length=${selectedText.length}")
            return EditorContext(filePath, selectedText)
        } catch (e: Exception) {
            logger.error("Error in getContextInReadAction", e)
            return EditorContext("", "")
        }
    }
    
    private fun normalizeFilePath(path: String): String {
        if (path.isEmpty()) return ""
        
        return try {
            // Convert Windows backslashes to forward slashes for consistency
            path.replace('\\', '/')
        } catch (e: Exception) {
            logger.warn("Error normalizing file path: $path", e)
            path
        }
    }
    
    private fun getSelectedText(editor: Editor): String {
        return try {
            val selectionModel = editor.selectionModel
            if (selectionModel.hasSelection()) {
                selectionModel.selectedText ?: ""
            } else {
                ""
            }
        } catch (e: Exception) {
            logger.warn("Error getting selected text", e)
            ""
        }
    }
}
