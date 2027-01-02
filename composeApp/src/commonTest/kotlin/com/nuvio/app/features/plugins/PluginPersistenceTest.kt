package com.nuvio.app.features.plugins

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PluginPersistenceTest {
    private val json = Json { encodeDefaults = true }

    @Test
    fun recentRepositoryDoesNotRequireRefresh() {
        val now = 10 * PLUGIN_REPOSITORY_REFRESH_INTERVAL_MS

        assertFalse(
            isPluginRepositoryRefreshDue(
                lastUpdatedEpochMs = now - PLUGIN_REPOSITORY_REFRESH_INTERVAL_MS + 1L,
                nowEpochMs = now,
            ),
        )
    }

    @Test
    fun staleOrUninitializedRepositoryRequiresRefresh() {
        val now = 10 * PLUGIN_REPOSITORY_REFRESH_INTERVAL_MS

        assertTrue(
            isPluginRepositoryRefreshDue(
                lastUpdatedEpochMs = now - PLUGIN_REPOSITORY_REFRESH_INTERVAL_MS,
                nowEpochMs = now,
            ),
        )
        assertTrue(isPluginRepositoryRefreshDue(lastUpdatedEpochMs = 0L, nowEpochMs = now))
    }

    @Test
    fun metadataStateDoesNotSerializeScraperSourceCode() {
        val sourceCode = "module.exports = " + "x".repeat(4 * 1024 * 1024)
        val stored = PluginsUiState(
            scrapers = listOf(pluginScraper(sourceCode)),
        ).toStoredPluginsState()

        val encoded = json.encodeToString(stored)

        assertNull(stored.scrapers.single().code)
        assertTrue(encoded.length < 2_048)
        assertFalse(sourceCode in encoded)
    }

    @Test
    fun cachedScraperCodeRestoresOfflineWithoutMigration() {
        val sourceCode = "offline scraper source"
        val stored = pluginScraper(sourceCode).toStoredPluginScraper()

        val restored = stored.restorePluginScraper { scraperId ->
            if (scraperId == stored.id) sourceCode else null
        }

        assertEquals(sourceCode, restored?.scraper?.code)
        assertFalse(restored?.requiresMigration ?: true)
    }

    @Test
    fun legacyEmbeddedScraperCodeIsPreservedForMigration() {
        val sourceCode = "legacy scraper source"
        val stored = pluginScraper(sourceCode)
            .toStoredPluginScraper()
            .copy(code = sourceCode)

        val restored = stored.restorePluginScraper { null }

        assertEquals(sourceCode, restored?.scraper?.code)
        assertTrue(restored?.requiresMigration == true)
    }

    @Test
    fun legacyStoredStateDefaultsCloudStreamAndRepoEnabledToTrue() {
        val legacyJson = """
            {
              "pluginsEnabled": true,
              "groupStreamsByRepository": false,
              "repositories": [
                {
                  "manifestUrl": "https://example.com/repo.json",
                  "name": "Legacy CS Repo",
                  "version": "CS3",
                  "scraperCount": 1,
                  "lastUpdated": 123
                }
              ],
              "scrapers": []
            }
        """.trimIndent()
        val decoded = Json { ignoreUnknownKeys = true }.decodeFromString<StoredPluginsState>(legacyJson)

        assertTrue(decoded.cloudStreamEnabled)
        assertFalse(decoded.groupCloudStreamByRepository)
        assertTrue(decoded.repositories.single().enabled)
        assertFalse(decoded.repositories.single().isCloudStream)
    }

    @Test
    fun cloudStreamAndPluginTogglesAreIndependentAndRespectRepoEnabled() {
        val jsRepo = PluginRepositoryItem(
            manifestUrl = "https://plugins.example/manifest.json",
            name = "JS Repo",
            enabled = true,
            isCloudStream = false,
        )
        val csRepoEnabled = PluginRepositoryItem(
            manifestUrl = "https://cs.example/repo.json",
            name = "CS Repo",
            enabled = true,
            isCloudStream = true,
        )
        val csRepoDisabled = PluginRepositoryItem(
            manifestUrl = "https://cs2.example/repo.json",
            name = "Disabled CS Repo",
            enabled = false,
            isCloudStream = true,
        )
        val jsScraper = pluginScraper("module.exports = {}")
        val csScraperActive = jsScraper.copy(
            id = "cs1",
            repositoryUrl = csRepoEnabled.manifestUrl,
            filename = "https://cs.example/ext.cs3",
            formats = listOf("cs3"),
            code = "CS3::https://cs.example/ext.cs3||Ext||1",
        )
        val csScraperInDisabledRepo = csScraperActive.copy(
            id = "cs2",
            repositoryUrl = csRepoDisabled.manifestUrl,
            enabled = true,
        )

        assertFalse(jsScraper.isCloudStream())
        assertTrue(csScraperActive.isCloudStream())
        assertTrue(csRepoEnabled.isCloudStreamRepo())
        assertFalse(jsRepo.isCloudStreamRepo())

        val state = PluginsUiState(
            pluginsEnabled = false,
            cloudStreamEnabled = true,
            repositories = listOf(jsRepo, csRepoEnabled, csRepoDisabled),
            scrapers = listOf(jsScraper, csScraperActive, csScraperInDisabledRepo),
        )
        assertEquals(listOf("cs1"), state.effectiveEnabledScrapers("movie").map { it.id })

        val csOffState = state.copy(pluginsEnabled = true, cloudStreamEnabled = false)
        assertEquals(listOf(jsScraper.id), csOffState.effectiveEnabledScrapers("movie").map { it.id })
    }

    private fun pluginScraper(code: String): PluginScraper = PluginScraper(
        id = "https://plugins.example/manifest.json:scraper",
        repositoryUrl = "https://plugins.example/manifest.json",
        name = "Scraper",
        description = "",
        version = "1.0.0",
        filename = "scraper.js",
        supportedTypes = listOf("movie", "tv"),
        enabled = true,
        manifestEnabled = true,
        code = code,
    )
}
