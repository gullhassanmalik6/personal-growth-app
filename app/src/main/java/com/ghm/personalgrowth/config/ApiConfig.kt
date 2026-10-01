package com.ghm.personalgrowth.config

import com.ghm.personalgrowth.BuildConfig

/**
 * Non-secret API configuration.
 * Keys are loaded from BuildConfig (local.properties) — never hardcode secrets here.
 */
object ApiConfig {
    val PEXELS_API_KEY: String get() = BuildConfig.PEXELS_API_KEY
    val EDAMAM_APP_ID: String get() = BuildConfig.EDAMAM_APP_ID
    val EDAMAM_APP_KEY: String get() = BuildConfig.EDAMAM_APP_KEY
    val OPENAI_API_KEY: String get() = BuildConfig.OPENAI_API_KEY
    val PRIVACY_POLICY_URL: String get() = BuildConfig.PRIVACY_POLICY_URL

    const val PEXELS_BASE_URL = "https://api.pexels.com/v1/"
    const val ZEN_QUOTES_BASE_URL = "https://zenquotes.io/api/"
    const val EDAMAM_BASE_URL = "https://api.edamam.com/api/"

    const val REQUEST_TIMEOUT_SECONDS = 30L
    const val MAX_RETRY_ATTEMPTS = 3

    fun hasOpenAiKey(): Boolean = OPENAI_API_KEY.isNotBlank()
    fun hasPexelsKey(): Boolean = PEXELS_API_KEY.isNotBlank()
    fun hasEdamamKeys(): Boolean = EDAMAM_APP_ID.isNotBlank() && EDAMAM_APP_KEY.isNotBlank()
}
