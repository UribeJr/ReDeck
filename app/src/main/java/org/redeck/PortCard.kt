package org.redeck

import java.net.URI

internal data class PortReference(val url: String, val release: String, val checked: String, val note: String)

internal fun portReference(packageName: String): PortReference? = when (packageName) {
    "org.kartkrew.ringracers" -> PortReference(
        "https://github.com/thegreatbbd94-ux/ring-racers-srb2-port/releases/tag/v2.4-android-6",
        "2.4-android-6 (2406)", "2026-12-19",
        "This community build changed signing keys. Read its release notes before switching builds; uninstalling may erase saves."
    )
    else -> null
}

internal fun safeProjectLink(value: String): String? {
    val text = value.trim()
    if (text.length !in 1..512) return null
    val uri = runCatching { URI(text) }.getOrNull() ?: return null
    return uri.takeIf { it.scheme.equals("https", ignoreCase = true) && it.host != null && it.rawUserInfo == null }
        ?.toASCIIString()
}

internal fun Installed.buildLabel(): String = when {
    !versionName.isNullOrBlank() && versionCode != null -> "$versionName ($versionCode)"
    !versionName.isNullOrBlank() -> versionName
    versionCode != null -> "Build $versionCode"
    else -> "Not reported"
}
