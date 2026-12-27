package com.nuvio.app.features.plugins

internal object CloudStreamBridge {
    fun isSupported(): Boolean = false

    fun isCloudStreamScraper(scraper: PluginScraper): Boolean = false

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
    ): List<PluginRuntimeResult> = emptyList()
}
