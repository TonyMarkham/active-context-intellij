package com.onlineentity.activecontext.model

/**
 * Data class representing the current editor context
 */
data class EditorContext(
    val filePath: String,
    val selectedText: String
)
