package com.example.ui.components

import androidx.compose.ui.platform.UriHandler

fun normalizeExternalUri(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    val lower = trimmed.lowercase()
    if (lower.startsWith("javascript:") || lower.startsWith("vbscript:") || lower.startsWith("data:")) {
        return ""
    }
    if (
        lower.startsWith("https://") ||
        lower.startsWith("http://") ||
        lower.startsWith("mailto:") ||
        lower.startsWith("tel:") ||
        lower.startsWith("geo:") ||
        lower.startsWith("livebaclass:")
    ) {
        return trimmed
    }
    return "https://$trimmed"
}

fun openSafeExternalUri(
    uriHandler: UriHandler,
    rawUrl: String,
    onError: (String) -> Unit = {}
) {
    val normalized = normalizeExternalUri(rawUrl)
    if (normalized.isEmpty()) {
        onError("Invalid or unsupported link.")
        return
    }
    runCatching {
        uriHandler.openUri(normalized)
    }.onFailure {
        onError("No app available to open link: $normalized")
    }
}
