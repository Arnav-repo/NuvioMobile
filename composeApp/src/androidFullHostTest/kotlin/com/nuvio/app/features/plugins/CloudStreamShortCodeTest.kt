package com.nuvio.app.features.plugins

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudStreamShortCodeTest {
    @Test
    fun parsesCuttlyAndPymdShortCodes() {
        assertEquals(
            CloudStreamRepoInput.ShortCode("Multi", "https://cutt.ly/Multi"),
            parseCloudStreamRepoInput("Multi"),
        )
        assertEquals(
            CloudStreamRepoInput.ShortCode("!my_repo-1", "https://py.md/my_repo-1"),
            parseCloudStreamRepoInput("!my_repo-1"),
        )
        assertTrue(isCloudStreamRepoSchemeOrShortCode("Multi"))
        assertTrue(isCloudStreamRepoSchemeOrShortCode("!mycode"))
    }

    @Test
    fun parsesShortLinksAndCustomSchemes() {
        assertEquals(
            CloudStreamRepoInput.ShortCode("n7IQBDM", "https://cutt.ly/n7IQBDM"),
            parseCloudStreamRepoInput("https://cutt.ly/n7IQBDM"),
        )
        assertEquals(
            CloudStreamRepoInput.DirectUrl("https://example.com/repo.json"),
            parseCloudStreamRepoInput("cloudstreamrepo://https://example.com/repo.json"),
        )
        assertEquals(
            CloudStreamRepoInput.DirectUrl("https://example.com/repo.json"),
            parseCloudStreamRepoInput("cloudstreamrepo://example.com/repo.json"),
        )
        assertEquals(
            CloudStreamRepoInput.DirectUrl("https://example.com/repo.json"),
            parseCloudStreamRepoInput("https://cs.repo/?https://example.com/repo.json"),
        )
        assertEquals(
            CloudStreamRepoInput.ShortCode("Multi", "https://cutt.ly/Multi"),
            parseCloudStreamRepoInput("https://cs.repo/?Multi"),
        )
    }

    @Test
    fun leavesRegularUrlsAloneAndRejectsBadRedirects() {
        assertFalse(isCloudStreamRepoSchemeOrShortCode("https://example.com/repo.json"))
        assertFalse(isCloudStreamRepoSchemeOrShortCode("example.com/repo.json"))
        assertEquals(
            CloudStreamRepoInput.DirectUrl("https://example.com/repo.json"),
            parseCloudStreamRepoInput("example.com/repo.json#frag"),
        )
        assertTrue(isInvalidShortCodeRedirect("https://cutt.ly/"))
        assertTrue(isInvalidShortCodeRedirect("https://cutt.ly/404"))
        assertTrue(isInvalidShortCodeRedirect("https://py.md"))
        assertTrue(isInvalidShortCodeRedirect("https://py.md/404"))
        assertFalse(isInvalidShortCodeRedirect("https://raw.githubusercontent.com/user/repo/master/repo.json"))
    }
}
