package com.ghm.personalgrowth

import com.ghm.personalgrowth.utils.ApiRouting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiRoutingTest {

    @Test
    fun blankProxyMeansDirectOpenAi() {
        assertFalse(ApiRouting.usesProxy(""))
        assertFalse(ApiRouting.usesProxy("   "))
        assertEquals(
            "https://api.openai.com/",
            ApiRouting.openAiBaseUrl("")
        )
    }

    @Test
    fun proxyUrlIsNormalizedWithTrailingSlash() {
        assertTrue(ApiRouting.usesProxy("https://proxy.example"))
        assertEquals(
            "https://proxy.example/",
            ApiRouting.openAiBaseUrl("https://proxy.example")
        )
        assertEquals(
            "http://10.0.2.2:8787/",
            ApiRouting.openAiBaseUrl("http://10.0.2.2:8787/")
        )
    }

    @Test
    fun openAiAccessAllowsProxyOrLocalKey() {
        assertTrue(ApiRouting.hasOpenAiAccess("https://proxy", ""))
        assertTrue(ApiRouting.hasOpenAiAccess("", "sk-test"))
        assertFalse(ApiRouting.hasOpenAiAccess("", ""))
    }

    @Test
    fun edamamAccessRequiresBothKeysUnlessProxy() {
        assertTrue(ApiRouting.hasEdamamAccess("https://proxy", "", ""))
        assertTrue(ApiRouting.hasEdamamAccess("", "id", "key"))
        assertFalse(ApiRouting.hasEdamamAccess("", "id", ""))
        assertFalse(ApiRouting.hasEdamamAccess("", "", "key"))
    }
}
