package com.example.data.media

import android.content.Context

object AppMediaContextHolder {
    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun get(): Context? = appContext

    /**
     * Converts a `data:image/...` URI to a short persistent `file://...` URI when needed
     * (e.g., if Firestore rejects oversized URLs due to legacy strict length rules).
     */
    fun toShortPersistentUrlIfPossible(urlOrDataUri: String): String {
        val trimmed = urlOrDataUri.trim()
        if (!trimmed.startsWith("data:image/")) return trimmed
        val ctx = appContext ?: return ""
        return ImageUploadService.materializeDataUriToFileUrl(ctx, trimmed)
    }
}
