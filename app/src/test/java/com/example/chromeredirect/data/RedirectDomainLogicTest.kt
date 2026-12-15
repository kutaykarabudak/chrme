package com.example.chromeredirect.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RedirectDomainLogicTest {

    private val ornekRule = mapOf("ornek.com" to "https://google.com")

    @Test
    fun `matches exact domain and keeps destination fixed`() {
        assertEquals(
            "https://google.com",
            RedirectDomainLogic.findRedirectTarget("ornek.com", ornekRule)
        )
    }

    @Test
    fun `matches arbitrary subpages and query parameters without forwarding path`() {
        val inputs = listOf(
            "ornek.com/asffgasdasgfasda",
            "ornek.com/login",
            "ornek.com/rapor?id=12345",
            "https://ornek.com/abc.pdf",
            "http://ornek.com/dosya/test.html#bolum"
        )
        for (url in inputs) {
            assertEquals(
                "Expected fixed redirect for $url",
                "https://google.com",
                RedirectDomainLogic.findRedirectTarget(url, ornekRule)
            )
        }
    }

    @Test
    fun `matches subdomains such as www and mobil`() {
        assertEquals(
            "https://google.com",
            RedirectDomainLogic.findRedirectTarget("www.ornek.com", ornekRule)
        )
        assertEquals(
            "https://google.com",
            RedirectDomainLogic.findRedirectTarget("mobil.ornek.com/hesap", ornekRule)
        )
        assertEquals(
            "https://google.com",
            RedirectDomainLogic.findRedirectTarget("HTTPS://ALT.MOBIL.ORNEK.COM/profil", ornekRule)
        )
    }

    @Test
    fun `does not match partial lookalike domains`() {
        assertNull(RedirectDomainLogic.findRedirectTarget("baskaornek.com", ornekRule))
        assertNull(RedirectDomainLogic.findRedirectTarget("baskaornek.com/login", ornekRule))
        assertNull(RedirectDomainLogic.findRedirectTarget("ornek.com.sahte.net", ornekRule))
    }

    @Test
    fun `does not match Chrome omnibox search phrases containing domain text`() {
        assertNull(RedirectDomainLogic.findRedirectTarget("ornek.com nedir", ornekRule))
        assertNull(RedirectDomainLogic.findRedirectTarget("ornek", ornekRule))
    }

    @Test
    fun `handles port numbers and trailing dots in Chrome bar`() {
        assertEquals(
            "https://google.com",
            RedirectDomainLogic.findRedirectTarget("ornek.com:8443/panel", ornekRule)
        )
        assertEquals(
            "https://google.com",
            RedirectDomainLogic.findRedirectTarget("ornek.com./index", ornekRule)
        )
    }

    @Test
    fun `prefers most specific subdomain rule when both parent and subdomain rules exist`() {
        val rules = mapOf(
            "ornek.com" to "https://google.com",
            "mobil.ornek.com" to "https://duckduckgo.com"
        )
        assertEquals(
            "https://duckduckgo.com",
            RedirectDomainLogic.findRedirectTarget("mobil.ornek.com/hesap", rules)
        )
        assertEquals(
            "https://google.com",
            RedirectDomainLogic.findRedirectTarget("www.ornek.com/hesap", rules)
        )
    }

    @Test
    fun `prevents redirect loops across rules`() {
        val loopingRules = mapOf(
            "a.com" to "https://b.com",
            "b.com" to "https://c.com"
        )
        assertNull(RedirectDomainLogic.findRedirectTarget("a.com/sayfa", loopingRules))
        assertEquals("https://c.com", RedirectDomainLogic.findRedirectTarget("b.com/sayfa", loopingRules))
    }

    @Test
    fun `validateRule normalizes source host and HTTPS destination`() {
        val result = RedirectDomainLogic.validateRule("https://ORNEK.com/eski-sayfa", "google.com")
        assertTrue(result is RuleValidationResult.Valid)
        val rule = (result as RuleValidationResult.Valid).rule
        assertEquals("ornek.com", rule.sourceHost)
        assertEquals("https://google.com", rule.destinationUrl)
    }

    @Test
    fun `validateRule normalizes uppercase HTTPS scheme and rejects HTTP or self-redirect`() {
        val uppercaseHttps = RedirectDomainLogic.validateRule("ornek.com", "HTTPS://google.com")
        assertTrue(uppercaseHttps is RuleValidationResult.Valid)
        assertEquals("https://google.com", (uppercaseHttps as RuleValidationResult.Valid).rule.destinationUrl)

        assertEquals(
            RuleValidationResult.InvalidOrSameAddress,
            RedirectDomainLogic.validateRule("ornek.com", "http://google.com")
        )
        assertEquals(
            RuleValidationResult.InvalidOrSameAddress,
            RedirectDomainLogic.validateRule("ornek.com", "https://www.ornek.com")
        )
    }
}
