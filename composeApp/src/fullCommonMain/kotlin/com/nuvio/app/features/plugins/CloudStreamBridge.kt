package com.nuvio.app.features.plugins

internal sealed interface CloudStreamSettingsOutcome {
    data object OpenedNative : CloudStreamSettingsOutcome
    data class OpenFallbackDialog(val layoutJson: String) : CloudStreamSettingsOutcome
    data class Error(val message: String) : CloudStreamSettingsOutcome
}

internal expect object CloudStreamBridge {
    fun isSupported(): Boolean

    fun isCloudStreamScraper(scraper: PluginScraper): Boolean

    suspend fun openPluginSettings(scraper: PluginScraper): CloudStreamSettingsOutcome

    suspend fun tryFetchCloudStreamRepo(
        manifestUrl: String,
        payload: String,
        previousScrapers: Map<String, PluginScraper>,
        httpGetText: suspend (String) -> String,
    ): Pair<PluginRepositoryItem, List<PluginScraper>>?

    suspend fun executeCloudStreamScraper(
        scraper: PluginScraper,
        tmdbId: String,
        mediaType: String,
        season: Int?,
        episode: Int?,
    ): List<PluginRuntimeResult>
}
