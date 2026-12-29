package com.taxirobot.app

import java.net.URI

internal object TrustedUrlPolicy {
    private const val TRUSTED_HOST = "taxi-robot.lovable.app"

    fun isTrusted(url: String): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        return uri.scheme.equals("https", ignoreCase = true) &&
            uri.host.equals(TRUSTED_HOST, ignoreCase = true) &&
            uri.userInfo == null
    }
}
