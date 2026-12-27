package com.nuvio.app.features.plugins

internal actual object CloudStreamBridge {
    actual fun isSupported(): Boolean = false

    actual fun isCloudStreamScraper(scraper: PluginScraper): Boolean = false

    actual suspend fun openPluginSettings(scraper: PluginScraper): CloudStreamSettingsOutcome =
        CloudStreamSettingsOutcome.Error("CloudStream extensions are not supported on iOS")

    actual suspend fun tryFetchCloudStreamRepo(
        manifestUrl: String,
        payload: String,
        previousScrapers: Map<String, PluginScraper>,
        httpGetText: suspend (String) -> String,
    ): Pair<PluginRepositoryItem, List<PluginScraper>>? = null

    actual suspend fun executeCloudStreamScraper(
        scraper: PluginScraper,
        tmdbId: String,
        mediaType: String,
        season: Int?,
        episode: Int?,
    ): List<PluginRuntimeResult> = emptyList()
}
