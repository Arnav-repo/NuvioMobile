package com.nuvio.app.features.plugins

internal object CloudStreamBridge {
    fun isSupported(): Boolean = false

    fun isCloudStreamScraper(scraper: PluginScraper): Boolean = false

    fun setSettingsSupportListener(listener: (String, Boolean) -> Unit) = Unit

    fun resolveCachedSettingsFlags(scrapers: List<PluginScraper>): Map<String, Boolean> = emptyMap()

    suspend fun probeMissingSettingsSupport(
        scrapers: List<PluginScraper>,
        onBatchUpdated: suspend (Map<String, Boolean>) -> Unit,
    ) = Unit

    suspend fun httpGetTextWithDoh(url: String): String =
        error("CloudStream extensions are not supported on iOS")

    suspend fun resolveRepoInput(rawInput: String): String =
        rawInput.trim()

    suspend fun openPluginSettings(scraper: PluginScraper): CloudStreamSettingsOutcome =
        CloudStreamSettingsOutcome.Error("CloudStream extensions are not supported on iOS")

    suspend fun tryFetchCloudStreamRepo(
        manifestUrl: String,
        payload: String,
        previousScrapers: Map<String, PluginScraper>,
        httpGetText: suspend (String) -> String,
    ): Pair<PluginRepositoryItem, List<PluginScraper>>? = null

    suspend fun executeCloudStreamScraper(
        scraper: PluginScraper,
        tmdbId: String,
        mediaType: String,
        season: Int?,
        episode: Int?,
        throwOnEmpty: Boolean = false,
    ): List<PluginRuntimeResult> = emptyList()
}
