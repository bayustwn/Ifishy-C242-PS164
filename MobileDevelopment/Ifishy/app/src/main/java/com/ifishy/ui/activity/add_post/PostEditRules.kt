package com.ifishy.ui.activity.add_post

fun isEditPostFormValid(title: String, content: String): Boolean =
    title.trim().isNotEmpty() && content.trim().isNotEmpty()

fun hasUnsavedPostEdit(
    title: String,
    content: String,
    initialTitle: String,
    initialContent: String,
    hasNewImage: Boolean
): Boolean = title != initialTitle || content != initialContent || hasNewImage
