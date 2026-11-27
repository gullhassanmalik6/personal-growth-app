package com.ghm.personalgrowth.utils

/**
 * Pure URL / capability rules for OpenAI + Edamam client routing.
 * Keeps [com.ghm.personalgrowth.config.ApiConfig] thin and unit-testable.
 */
object ApiRouting {
    const val OPENAI_DIRECT_BASE = "https://api.openai.com/"

    fun usesProxy(proxyBaseUrl: String): Boolean = proxyBaseUrl.trim().isNotBlank()

    fun normalizeBaseUrl(url: String): String = url.trim().trimEnd('/') + "/"

    fun openAiBaseUrl(proxyBaseUrl: String, directBaseUrl: String = OPENAI_DIRECT_BASE): String =
        if (usesProxy(proxyBaseUrl)) normalizeBaseUrl(proxyBaseUrl) else normalizeBaseUrl(directBaseUrl)

    fun hasOpenAiAccess(proxyBaseUrl: String, openAiKey: String): Boolean =
        usesProxy(proxyBaseUrl) || openAiKey.isNotBlank()

    fun hasEdamamAccess(proxyBaseUrl: String, appId: String, appKey: String): Boolean =
        usesProxy(proxyBaseUrl) || (appId.isNotBlank() && appKey.isNotBlank())
}
