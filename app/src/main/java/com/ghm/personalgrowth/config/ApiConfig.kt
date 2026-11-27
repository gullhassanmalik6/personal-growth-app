package com.ghm.personalgrowth.config

import com.ghm.personalgrowth.BuildConfig
import com.ghm.personalgrowth.utils.ApiRouting

/**
 * API configuration.
 *
 * Production: set [AI_PROXY_BASE_URL] and leave client keys blank.
 * Dev: put keys in local.properties or run `proxy/` locally.
 */
object ApiConfig {
    val EDAMAM_APP_ID: String get() = BuildConfig.EDAMAM_APP_ID
    val EDAMAM_APP_KEY: String get() = BuildConfig.EDAMAM_APP_KEY
    val OPENAI_API_KEY: String get() = BuildConfig.OPENAI_API_KEY
    val PRIVACY_POLICY_URL: String get() = BuildConfig.PRIVACY_POLICY_URL
    val AI_PROXY_BASE_URL: String get() = BuildConfig.AI_PROXY_BASE_URL

    const val EDAMAM_BASE_URL = "https://api.edamam.com/api/"
    const val EDAMAM_PUBLIC_BASE_URL = "https://api.edamam.com/"
    const val OPENAI_BASE_URL = ApiRouting.OPENAI_DIRECT_BASE

    const val REQUEST_TIMEOUT_SECONDS = 30L
    const val MAX_RETRY_ATTEMPTS = 3

    fun hasAiProxy(): Boolean = ApiRouting.usesProxy(AI_PROXY_BASE_URL)

    fun hasOpenAiKey(): Boolean = ApiRouting.hasOpenAiAccess(AI_PROXY_BASE_URL, OPENAI_API_KEY)

    fun hasEdamamKeys(): Boolean =
        ApiRouting.hasEdamamAccess(AI_PROXY_BASE_URL, EDAMAM_APP_ID, EDAMAM_APP_KEY)

    fun openAiBaseUrl(): String = ApiRouting.openAiBaseUrl(AI_PROXY_BASE_URL, OPENAI_BASE_URL)

    fun redactedOpenAiKey(): String = redact(OPENAI_API_KEY)

    fun redactedEdamamKey(): String = redact(EDAMAM_APP_KEY)

    private fun redact(value: String): String {
        if (value.isBlank()) return "(missing)"
        if (value.length <= 8) return "****"
        return value.take(4) + "…" + value.takeLast(4)
    }
}
