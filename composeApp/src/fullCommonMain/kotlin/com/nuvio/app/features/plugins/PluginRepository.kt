package com.nuvio.app.features.plugins

import co.touchlab.kermit.Logger
import com.nuvio.app.core.network.SupabaseProvider
import com.nuvio.app.features.addons.httpGetText
import com.nuvio.app.features.profiles.NuvioProfile
import com.nuvio.app.features.profiles.ProfilePreload
import com.nuvio.app.features.profiles.ProfileRepository
import com.nuvio.app.features.tmdb.TmdbService
import com.nuvio.app.features.plugins.runtime.PluginRuntime
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.plugins_error_enter_repo_url
import nuvio.composeapp.generated.resources.plugins_error_enter_valid_url
import nuvio.composeapp.generated.resources.plugins_error_provider_not_found
import nuvio.composeapp.generated.resources.plugins_repository_already_installed
import nuvio.composeapp.generated.resources.plugins_repository_install_failed
import nuvio.composeapp.generated.resources.plugins_repository_refresh_failed
import org.jetbrains.compose.resources.getString

@Serializable
private data class PluginRow(
    val url: String,
    val name: String? = null,
    val enabled: Boolean = true,
    @SerialName("sort_order") val sortOrder: Int = 0,
)

@Serializable
private data class PluginPushItem(
    val url: String,
    val name: String = "",
    val enabled: Boolean = true,
    @SerialName("sort_order") val sortOrder: Int = 0,
)

private data class PluginPersistenceSnapshot(
    val profileId: Int,
    val generation: Long,
    val revision: Long,
    val state: PluginsUiState,
)

private data class LoadedPluginState(
    val state: PluginsUiState,
    val requiresMigration: Boolean,
)

actual object PluginRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val log = Logger.withTag("PluginRepository")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _uiState = MutableStateFlow(PluginsUiState())
    actual val uiState: StateFlow<PluginsUiState> = _uiState.asStateFlow()

    private var initialized = false
    private var currentProfileId = 1
    private val statePreload = ProfilePreload<LoadedPluginState>()
    private var preloadedState: LoadedPluginState? = null
    private val activeRefreshJobs = mutableMapOf<String, Job>()
    private val refreshLock = SynchronizedObject()
    private var refreshSession = 0
    private var settingsProbeJob: Job? = null
    private val persistenceGeneration = atomic(0L)
    private val persistenceRevision = atomic(0L)
    private val persistenceLock = SynchronizedObject()
    private val persistedRevisionByProfile = mutableMapOf<Int, Long>()

    init {
        CloudStreamBridge.setSettingsSupportListener { scraperId, supported ->
            applySettingsSupportUpdates(mapOf(scraperId to supported))
        }
    }

    actual fun initialize() {
        val effectiveProfileId = resolveEffectiveProfileId(ProfileRepository.activeProfileId)
        val shouldRefreshStoredRepos = !initialized || currentProfileId != effectiveProfileId
        ensureStateLoadedForProfile(effectiveProfileId)
        if (!shouldRefreshStoredRepos) return

        val state = _uiState.value
        val nowEpochMs = currentEpochMillis()
        state.repositories.filter { repo ->
            shouldRefreshRepository(repo, state.scrapers, nowEpochMs)
        }.forEach { repo ->
            refreshRepositoryInternal(repo.manifestUrl, pushAfterRefresh = false, ensureInitialized = false)
        }
    }

    actual suspend fun preload(profileId: Int) {
        val profile = ProfileRepository.state.value.profiles.firstOrNull { it.profileIndex == profileId }
        val effectiveProfileId = effectiveProfileId(profile, profileId)
        val loadedState = withContext(Dispatchers.Default) { loadStateAsUiState(effectiveProfileId) }
        statePreload.put(effectiveProfileId, loadedState)
    }

    actual fun onProfileChanged(profileId: Int) {
        val effectiveProfileId = resolveEffectiveProfileId(profileId)
        val preloaded = statePreload.take(effectiveProfileId)
        if (effectiveProfileId == currentProfileId && initialized) return

        cancelActiveRefreshes()
        currentProfileId = effectiveProfileId
        initialized = false
        preloadedState = preloaded
        _uiState.value = PluginsUiState()
    }

    actual fun clearLocalState() {
        cancelActiveRefreshes()
        persistenceGeneration.incrementAndGet()
        currentProfileId = 1
        initialized = false
        preloadedState = null
        _uiState.value = PluginsUiState()
    }

    actual suspend fun pullFromServer(profileId: Int) {
        val effectiveProfileId = resolveEffectiveProfileId(profileId)
        ensureStateLoadedForProfile(effectiveProfileId)
        runCatching {
            val rows = SupabaseProvider.client.postgrest
                .from("plugins")
                .select {
                    filter { eq("profile_id", currentProfileId) }
                    order("sort_order", Order.ASCENDING)
                }
                .decodeList<PluginRow>()

            val rowsByUrl = rows.associateBy { ensureManifestSuffix(it.url) }
            val urls = dedupeManifestUrls(rows.map { it.url })
            val existingState = _uiState.value
            val existingReposByUrl = existingState.repositories.associateBy { it.manifestUrl }
            val nowEpochMs = currentEpochMillis()
            val nextRepos = urls.map { url ->
                val existing = existingReposByUrl[url]
                if (existing == null) {
                    val isDirectCs3 = url.isDirectCs3Url()
                    PluginRepositoryItem(
                        manifestUrl = url,
                        name = url.substringBefore("?").substringAfterLast('/'),
                        isRefreshing = true,
                        enabled = rowsByUrl[url]?.enabled ?: true,
                        isCloudStream = isDirectCs3,
                    )
                } else {
                    val shouldRefresh = shouldRefreshRepository(
                        repository = existing,
                        scrapers = existingState.scrapers,
                        nowEpochMs = nowEpochMs,
                    )
                    existing.copy(
                        isRefreshing = shouldRefresh,
                        errorMessage = if (shouldRefresh) null else existing.errorMessage,
                    )
                }
            }
            val nextScrapers = existingState.scrapers.filter { scraper ->
                urls.contains(scraper.repositoryUrl)
            }

            _uiState.value = PluginsUiState(
                pluginsEnabled = existingState.pluginsEnabled,
                cloudStreamEnabled = existingState.cloudStreamEnabled,
                groupStreamsByRepository = existingState.groupStreamsByRepository,
                groupCloudStreamByRepository = existingState.groupCloudStreamByRepository,
                repositories = nextRepos,
                scrapers = nextScrapers,
            )
            persist()

            nextRepos.filter(PluginRepositoryItem::isRefreshing).forEach { repository ->
                refreshRepository(repository.manifestUrl, pushAfterRefresh = false)
            }

            initialized = true
        }.onFailure { error ->
            log.e(error) { "pullFromServer failed" }
        }
    }

    actual suspend fun addRepository(
        rawUrl: String,
        enableOnInstall: Boolean,
        cloudStreamOnly: Boolean?,
    ): AddPluginRepositoryResult {
        initialize()
        val manifestUrl = try {
            val trimmed = rawUrl.trim()
            require(trimmed.isNotEmpty()) { getString(Res.string.plugins_error_enter_repo_url) }
            val shouldResolveCs = CloudStreamBridge.isSupported() &&
                (cloudStreamOnly == true || isCloudStreamRepoSchemeOrShortCode(trimmed))
            if (shouldResolveCs) {
                if (cloudStreamOnly == false) {
                    return AddPluginRepositoryResult.Error(
                        "This looks like a CloudStream shortcode or repo link. Add it from the CloudStream section.",
                    )
                }
                CloudStreamBridge.resolveRepoInput(trimmed)
            } else {
                normalizeManifestUrl(trimmed)
            }
        } catch (error: Throwable) {
            return AddPluginRepositoryResult.Error(error.message ?: getString(Res.string.plugins_error_enter_valid_url))
        }

        if (_uiState.value.repositories.any { it.manifestUrl.equals(manifestUrl, ignoreCase = true) }) {
            return AddPluginRepositoryResult.Error(getString(Res.string.plugins_repository_already_installed))
        }

        return try {
            val previousById = _uiState.value.scrapers.associateBy { it.id }
            val (fetchedRepo, fetchedScrapers) = fetchRepositoryData(
                manifestUrl = manifestUrl,
                previousScrapers = previousById,
                cloudStreamOnly = cloudStreamOnly,
            )
            val repo = if (enableOnInstall) fetchedRepo else fetchedRepo.copy(enabled = false)
            val scrapers = if (enableOnInstall) {
                fetchedScrapers
            } else {
                fetchedScrapers.map { it.copy(enabled = false) }
            }
            _uiState.update { state ->
                state.copy(
                    repositories = state.repositories + repo,
                    scrapers = state.scrapers.filterNot { it.repositoryUrl == manifestUrl } + scrapers,
                )
            }
            persist()
            if (repo.isCloudStream && enableOnInstall) {
                scheduleCloudStreamSettingsProbe(scrapers)
            }
            pushToServer()
            AddPluginRepositoryResult.Success(repo)
        } catch (error: Throwable) {
            AddPluginRepositoryResult.Error(error.message ?: getString(Res.string.plugins_repository_install_failed))
        }
    }

    actual fun removeRepository(manifestUrl: String) {
        initialize()
        synchronized(refreshLock) {
            activeRefreshJobs.remove(manifestUrl)?.cancel()
        }
        _uiState.update { state ->
            state.copy(
                repositories = state.repositories.filterNot { it.manifestUrl == manifestUrl },
                scrapers = state.scrapers.filterNot { it.repositoryUrl == manifestUrl },
            )
        }
        persist()
        pushToServer()
    }

    actual fun refreshAll() {
        initialize()
        _uiState.value.repositories.forEach { repo ->
            refreshRepositoryInternal(repo.manifestUrl, pushAfterRefresh = false, ensureInitialized = false)
        }
    }

    actual fun refreshRepository(manifestUrl: String, pushAfterRefresh: Boolean) {
        refreshRepositoryInternal(manifestUrl, pushAfterRefresh, ensureInitialized = true)
    }

    private fun refreshRepositoryInternal(
        manifestUrl: String,
        pushAfterRefresh: Boolean,
        ensureInitialized: Boolean,
    ) {
        if (ensureInitialized) {
            initialize()
        }
        val session = synchronized(refreshLock) {
            val existingJob = activeRefreshJobs[manifestUrl]
            if (existingJob?.isActive == true) return
            refreshSession
        }

        markRefreshing(manifestUrl)
        var refreshJob: Job? = null
        refreshJob = scope.launch {
            try {
                val result = runCatching {
                    val previous = _uiState.value.scrapers.associateBy { it.id }
                    fetchRepositoryData(manifestUrl, previous, cloudStreamOnly = null)
                }
                var refreshedCsScrapers: List<PluginScraper> = emptyList()
                synchronized(refreshLock) {
                    // After a profile switch the state belongs to the next profile, whose plugins this
                    // would overwrite. That includes a cancelled refresh, which runCatching lets continue.
                    if (session != refreshSession) return@synchronized
                    _uiState.update { state ->
                        if (state.repositories.none { it.manifestUrl == manifestUrl }) return@update state
                        result.fold(
                            onSuccess = { (repo, scrapers) ->
                                val updatedRepos = state.repositories.map { existing ->
                                    if (existing.manifestUrl == manifestUrl) {
                                        repo.copy(enabled = existing.enabled)
                                    } else {
                                        existing
                                    }
                                }
                                if (repo.isCloudStream) {
                                    refreshedCsScrapers = scrapers
                                }
                                state.copy(
                                    repositories = updatedRepos,
                                    scrapers = state.scrapers.filterNot { it.repositoryUrl == manifestUrl } + scrapers,
                                )
                            },
                            onFailure = { error ->
                                state.copy(
                                    repositories = state.repositories.map { existing ->
                                        if (existing.manifestUrl == manifestUrl) {
                                            existing.copy(
                                                isRefreshing = false,
                                                errorMessage = error.message ?: runBlocking { getString(Res.string.plugins_repository_refresh_failed) },
                                            )
                                        } else {
                                            existing
                                        }
                                    },
                                )
                            },
                        )
                    }
                    persist()
                    if (pushAfterRefresh) {
                        pushToServer()
                    }
                }
                if (refreshedCsScrapers.isNotEmpty()) {
                    scheduleCloudStreamSettingsProbe(refreshedCsScrapers)
                }
            } finally {
                synchronized(refreshLock) {
                    if (activeRefreshJobs[manifestUrl] === refreshJob) {
                        activeRefreshJobs.remove(manifestUrl)
                    }
                }
            }
        }
        synchronized(refreshLock) {
            if (session == refreshSession) {
                activeRefreshJobs[manifestUrl] = refreshJob
            } else {
                refreshJob.cancel()
            }
        }
    }

    actual fun setRepositoryEnabled(manifestUrl: String, enabled: Boolean) {
        initialize()
        var toggledRepoIsCloudStream = false
        var repoScrapers: List<PluginScraper> = emptyList()
        _uiState.update { state ->
            var changed = false
            val nextRepos = state.repositories.map { repo ->
                if (repo.manifestUrl == manifestUrl && repo.enabled != enabled) {
                    changed = true
                    toggledRepoIsCloudStream = repo.isCloudStreamRepo()
                    repo.copy(enabled = enabled)
                } else {
                    repo
                }
            }
            if (!changed) return@update state
            if (enabled && toggledRepoIsCloudStream) {
                repoScrapers = state.scrapers.filter { it.repositoryUrl == manifestUrl }
            }
            state.copy(repositories = nextRepos)
        }
        persist()
        pushToServer()
        if (enabled && repoScrapers.isNotEmpty()) {
            scheduleCloudStreamSettingsProbe(repoScrapers)
        }
    }

    actual fun setRepositoryScrapersEnabled(manifestUrl: String, enabled: Boolean) {
        initialize()
        var updatedCsScrapers: List<PluginScraper> = emptyList()
        _uiState.update { state ->
            var changed = false
            val nextScrapers = state.scrapers.map { scraper ->
                if (scraper.repositoryUrl == manifestUrl) {
                    val target = if (scraper.manifestEnabled) enabled else false
                    if (scraper.enabled != target) {
                        changed = true
                        scraper.copy(enabled = target)
                    } else {
                        scraper
                    }
                } else {
                    scraper
                }
            }
            if (!changed) return@update state
            if (enabled) {
                updatedCsScrapers = nextScrapers.filter {
                    it.repositoryUrl == manifestUrl && CloudStreamBridge.isCloudStreamScraper(it)
                }
            }
            state.copy(scrapers = nextScrapers)
        }
        persist()
        if (enabled && updatedCsScrapers.isNotEmpty()) {
            scheduleCloudStreamSettingsProbe(updatedCsScrapers)
        }
    }

    actual fun toggleScraper(scraperId: String, enabled: Boolean) {
        initialize()
        var enabledCsScraper: PluginScraper? = null
        _uiState.update { state ->
            state.copy(
                scrapers = state.scrapers.map { scraper ->
                    if (scraper.id == scraperId) {
                        val nextEnabled = if (scraper.manifestEnabled) enabled else false
                        scraper.copy(enabled = nextEnabled).also { updated ->
                            if (nextEnabled && CloudStreamBridge.isCloudStreamScraper(updated)) {
                                enabledCsScraper = updated
                            }
                        }
                    } else {
                        scraper
                    }
                },
            )
        }
        persist()
        enabledCsScraper?.let { scraper ->
            scheduleCloudStreamSettingsProbe(listOf(scraper))
        }
    }

    actual fun setPluginsEnabled(enabled: Boolean) {
        initialize()
        _uiState.update { it.copy(pluginsEnabled = enabled) }
        persist()
    }

    actual fun setCloudStreamEnabled(enabled: Boolean) {
        initialize()
        _uiState.update { it.copy(cloudStreamEnabled = enabled) }
        persist()
        if (enabled) {
            scheduleCloudStreamSettingsProbe(_uiState.value.scrapers)
        }
    }

    actual fun setGroupStreamsByRepository(enabled: Boolean) {
        initialize()
        _uiState.update { it.copy(groupStreamsByRepository = enabled) }
        persist()
    }

    actual fun setGroupCloudStreamByRepository(enabled: Boolean) {
        initialize()
        _uiState.update { it.copy(groupCloudStreamByRepository = enabled) }
        persist()
    }

    actual fun setLocalPluginSearchPaused(paused: Boolean) {
        PluginRuntime.setSearchPaused(paused)
    }

    actual fun getEnabledScrapersForType(type: String): List<PluginScraper> {
        initialize()
        return _uiState.value.effectiveEnabledScrapers(type)
    }

    actual suspend fun testScraper(scraperId: String): Result<List<PluginRuntimeResult>> {
        initialize()
        val scraper = _uiState.value.scrapers.find { it.id == scraperId }
            ?: return Result.failure(IllegalArgumentException(getString(Res.string.plugins_error_provider_not_found)))

        val mediaType = if (scraper.supportsType("movie")) "movie" else "tv"
        val tmdbId = if (mediaType == "movie") "603" else "1399"
        val season = if (mediaType == "tv") 1 else null
        val episode = if (mediaType == "tv") 1 else null
        return executeScraperInternal(
            scraper = scraper,
            tmdbId = tmdbId,
            mediaType = mediaType,
            season = season,
            episode = episode,
            respectSearchPause = false,
        )
    }

    actual suspend fun executeScraper(
        scraper: PluginScraper,
        tmdbId: String,
        mediaType: String,
        season: Int?,
        episode: Int?,
    ): Result<List<PluginRuntimeResult>> = executeScraperInternal(
        scraper = scraper,
        tmdbId = tmdbId,
        mediaType = mediaType,
        season = season,
        episode = episode,
        respectSearchPause = true,
    )

    private suspend fun executeScraperInternal(
        scraper: PluginScraper,
        tmdbId: String,
        mediaType: String,
        season: Int?,
        episode: Int?,
        respectSearchPause: Boolean,
    ): Result<List<PluginRuntimeResult>> {
        val resolvedTmdbId = resolvePluginTmdbId(
            tmdbId = tmdbId,
            mediaType = mediaType,
        )

        if (CloudStreamBridge.isCloudStreamScraper(scraper)) {
            return runCatching {
                CloudStreamBridge.executeCloudStreamScraper(
                    scraper = scraper,
                    tmdbId = resolvedTmdbId,
                    mediaType = mediaType,
                    season = season,
                    episode = episode,
                    throwOnEmpty = !respectSearchPause,
                )
            }
        }

        return runCatching {
            PluginRuntime.executePlugin(
                code = scraper.code,
                tmdbId = resolvedTmdbId,
                mediaType = jsPluginMediaType(normalizePluginType(mediaType), scraper.supportedTypes, season, episode),
                season = season,
                episode = episode,
                scraperId = scraper.id,
                respectSearchPause = respectSearchPause,
            )
        }
    }

    private suspend fun resolvePluginTmdbId(
        tmdbId: String,
        mediaType: String,
    ): String {
        val trimmed = tmdbId.trim()
        if (trimmed.isBlank()) return tmdbId

        return TmdbService.ensureTmdbId(
            videoId = trimmed,
            mediaType = mediaType,
        ) ?: trimmed
    }

    private suspend fun fetchRepositoryData(
        manifestUrl: String,
        previousScrapers: Map<String, PluginScraper>,
        cloudStreamOnly: Boolean?,
    ): Pair<PluginRepositoryItem, List<PluginScraper>> {
        val storageProfileId = currentProfileId
        return withContext(Dispatchers.Default) {
            val isDirectCs3 = manifestUrl.isDirectCs3Url()
            if (isDirectCs3 && cloudStreamOnly == false) {
                error("This is a CloudStream (.cs3) extension. Add it from the CloudStream section.")
            }
            if (isDirectCs3 && !CloudStreamBridge.isSupported()) {
                error("CloudStream extensions are not supported on this platform.")
            }
            val payload = if (isDirectCs3) {
                ""
            } else {
                runCatching { httpGetText(manifestUrl) }.getOrElse { primaryError ->
                    if (CloudStreamBridge.isSupported()) {
                        runCatching { CloudStreamBridge.httpGetTextWithDoh(manifestUrl) }
                            .getOrElse { throw primaryError }
                    } else {
                        throw primaryError
                    }
                }
            }
            if (CloudStreamBridge.isSupported()) {
                val cs3Repo = CloudStreamBridge.tryFetchCloudStreamRepo(
                    manifestUrl = manifestUrl,
                    payload = payload,
                    previousScrapers = previousScrapers,
                    httpGetText = ::httpGetText,
                )
                if (cs3Repo != null) {
                    if (cloudStreamOnly == false) {
                        error("This is a CloudStream repository. Add it from the CloudStream section.")
                    }
                    cs3Repo.second.forEach { csScraper ->
                        val previousCode = previousScrapers[csScraper.id]?.code
                        if (previousCode != csScraper.code || !PluginStorage.hasScraperCode(storageProfileId, csScraper.id)) {
                            PluginStorage.saveScraperCode(
                                profileId = storageProfileId,
                                scraperId = csScraper.id,
                                code = csScraper.code,
                                overwrite = true,
                            )
                        }
                    }
                    return@withContext cs3Repo
                }
            }
            if (cloudStreamOnly == true) {
                error("This URL is not a valid CloudStream repository or .cs3 extension.")
            }
            val manifest = PluginManifestParser.parse(payload)
            val baseUrl = manifestUrl.substringBefore("?").removeSuffix("/manifest.json")

            val scrapers = manifest.scrapers
                .filter { scraper -> scraper.isSupportedOnCurrentPlatform() }
                .mapNotNull { info ->
                    val codeUrl = if (info.filename.startsWith("http://") || info.filename.startsWith("https://")) {
                        info.filename
                    } else {
                        "$baseUrl/${info.filename.trimStart('/')}"
                    }
                    runCatching {
                        val code = httpGetText(codeUrl)
                        val scraperId = "${manifestUrl.lowercase()}:${info.id}"
                        val cached = PluginStorage.saveScraperCode(
                            profileId = storageProfileId,
                            scraperId = scraperId,
                            code = code,
                            overwrite = true,
                        )
                        if (!cached) {
                            log.w { "Failed to cache plugin scraper $scraperId" }
                        }
                        val previous = previousScrapers[scraperId]
                        val enabled = when {
                            !info.enabled -> false
                            previous != null -> previous.enabled
                            else -> info.enabled
                        }

                        PluginScraper(
                            id = scraperId,
                            repositoryUrl = manifestUrl,
                            name = info.name,
                            description = info.description.orEmpty(),
                            version = info.version,
                            filename = info.filename,
                            supportedTypes = info.supportedTypes,
                            enabled = enabled,
                            manifestEnabled = info.enabled,
                            hasSettings = info.hasSettings,
                            logo = info.logo,
                            contentLanguage = info.contentLanguage ?: emptyList(),
                            formats = info.formats ?: info.supportedFormats,
                            code = code,
                        )
                    }.getOrNull()
                }

            val repo = PluginRepositoryItem(
                manifestUrl = manifestUrl,
                name = manifest.name,
                description = manifest.description,
                version = manifest.version,
                scraperCount = scrapers.size,
                lastUpdated = currentEpochMillis(),
                isRefreshing = false,
                errorMessage = null,
                isCloudStream = false,
            )
            repo to scrapers
        }
    }

    private fun PluginManifestScraper.isSupportedOnCurrentPlatform(): Boolean {
        val platform = currentPluginPlatform().lowercase()
        val supported = supportedPlatforms?.map { it.lowercase() }?.toSet().orEmpty()
        val disabled = disabledPlatforms?.map { it.lowercase() }?.toSet().orEmpty()
        if (supported.isNotEmpty() && platform !in supported) return false
        if (platform in disabled) return false
        return true
    }

    private fun shouldRefreshRepository(
        repository: PluginRepositoryItem,
        scrapers: List<PluginScraper>,
        nowEpochMs: Long,
    ): Boolean = isPluginRepositoryRefreshDue(repository.lastUpdated, nowEpochMs) ||
        scrapers.count { scraper -> scraper.repositoryUrl == repository.manifestUrl } < repository.scraperCount

    private fun markRefreshing(manifestUrl: String) {
        _uiState.update { state ->
            state.copy(
                repositories = state.repositories.map { repo ->
                    if (repo.manifestUrl == manifestUrl) {
                        repo.copy(isRefreshing = true, errorMessage = null)
                    } else {
                        repo
                    }
                },
            )
        }
    }

    private fun pushToServer() {
        // Read before the launch: a profile switch could pair one profile's list with another's id.
        val profileId = currentProfileId
        val repositories = _uiState.value.repositories
        scope.launch {
            runCatching {
                val repos = repositories.mapIndexed { index, repo ->
                    PluginPushItem(
                        url = repo.manifestUrl,
                        name = repo.name,
                        enabled = repo.enabled,
                        sortOrder = index,
                    )
                }

                val params = buildJsonObject {
                    put("p_profile_id", profileId)
                    put("p_plugins", json.encodeToJsonElement(repos))
                }
                SupabaseProvider.client.postgrest.rpc("sync_push_plugins", params)
            }.onFailure { error ->
                log.e(error) { "pushToServer failed" }
            }
        }
    }

    private fun persist() {
        val snapshot = PluginPersistenceSnapshot(
            profileId = currentProfileId,
            generation = persistenceGeneration.value,
            revision = persistenceRevision.incrementAndGet(),
            state = _uiState.value,
        )
        val requiresCodeWrite = snapshot.state.scrapers.any { scraper ->
            !PluginStorage.hasScraperCode(snapshot.profileId, scraper.id)
        }
        if (requiresCodeWrite) {
            scope.launch { persist(snapshot) }
        } else {
            persist(snapshot)
        }
    }

    private fun persist(snapshot: PluginPersistenceSnapshot) {
        if (snapshot.generation != persistenceGeneration.value) return
        var cached = true
        snapshot.state.scrapers.forEach { scraper ->
            val scraperCached = PluginStorage.saveScraperCode(
                profileId = snapshot.profileId,
                scraperId = scraper.id,
                code = scraper.code,
                overwrite = false,
            )
            cached = scraperCached && cached
        }
        if (!cached || snapshot.generation != persistenceGeneration.value) {
            if (!cached) {
                log.w { "Failed to persist plugin scraper cache for profile ${snapshot.profileId}" }
            }
            return
        }

        synchronized(persistenceLock) {
            if (snapshot.generation != persistenceGeneration.value) return@synchronized
            val persistedRevision = persistedRevisionByProfile[snapshot.profileId] ?: Long.MIN_VALUE
            if (snapshot.revision < persistedRevision) return@synchronized
            val payload = snapshot.state.toStoredPluginsState()
            PluginStorage.saveState(snapshot.profileId, json.encodeToString(payload))
            persistedRevisionByProfile[snapshot.profileId] = snapshot.revision
        }
    }

    private fun loadStoredState(profileId: Int): StoredPluginsState? {
        val raw = PluginStorage.loadState(profileId)?.trim().orEmpty()
        if (raw.isBlank()) return null
        return runCatching {
            json.decodeFromString<StoredPluginsState>(raw)
        }.getOrNull()
    }

    private fun cancelActiveRefreshes() {
        val jobsToCancel = synchronized(refreshLock) {
            refreshSession++
            activeRefreshJobs.values.toList().also { activeRefreshJobs.clear() }
        }
        settingsProbeJob?.cancel()
        settingsProbeJob = null
        jobsToCancel.forEach(Job::cancel)
    }

    private fun ensureStateLoadedForProfile(profileId: Int) {
        if (initialized && currentProfileId == profileId) return

        if (currentProfileId != profileId) {
            cancelActiveRefreshes()
        }

        val preloaded = preloadedState.takeIf { currentProfileId == profileId }
        preloadedState = null
        currentProfileId = profileId
        val loadedState = preloaded ?: loadStateAsUiState(profileId)
        val cachedUpdates = CloudStreamBridge.resolveCachedSettingsFlags(loadedState.state.scrapers)
        val reconciledScrapers = if (cachedUpdates.isEmpty()) {
            loadedState.state.scrapers
        } else {
            loadedState.state.scrapers.map { scraper ->
                val resolved = cachedUpdates[scraper.id]
                if (resolved != null && scraper.hasSettings != resolved) {
                    scraper.copy(hasSettings = resolved)
                } else {
                    scraper
                }
            }
        }
        _uiState.value = loadedState.state.copy(scrapers = reconciledScrapers)
        initialized = true
        if (loadedState.requiresMigration || cachedUpdates.isNotEmpty()) persist()
        scheduleCloudStreamSettingsProbe(reconciledScrapers)
    }

    private fun scheduleCloudStreamSettingsProbe(scrapers: List<PluginScraper>) {
        if (!CloudStreamBridge.isSupported()) return
        val currentState = _uiState.value
        val enabledCsScrapers = currentState.scrapers.filter { scraper ->
            CloudStreamBridge.isCloudStreamScraper(scraper) && currentState.isScraperEffectivelyEnabled(scraper)
        }
        if (enabledCsScrapers.isEmpty()) return
        val session = synchronized(refreshLock) { refreshSession }
        val expectedProfileId = currentProfileId
        settingsProbeJob?.cancel()
        settingsProbeJob = scope.launch {
            CloudStreamBridge.probeMissingSettingsSupport(enabledCsScrapers) { batchUpdates ->
                val isCurrentSession = synchronized(refreshLock) {
                    session == refreshSession && currentProfileId == expectedProfileId
                }
                if (!isCurrentSession || batchUpdates.isEmpty()) return@probeMissingSettingsSupport
                applySettingsSupportUpdates(batchUpdates)
            }
        }
    }

    private fun applySettingsSupportUpdates(updates: Map<String, Boolean>) {
        if (updates.isEmpty()) return
        var anyChanged = false
        _uiState.update { state ->
            var modified = false
            val nextScrapers = state.scrapers.map { scraper ->
                val next = updates[scraper.id]
                if (next != null && scraper.hasSettings != next) {
                    modified = true
                    scraper.copy(hasSettings = next)
                } else {
                    scraper
                }
            }
            if (modified) {
                anyChanged = true
                state.copy(scrapers = nextScrapers)
            } else {
                state
            }
        }
        if (anyChanged) {
            persist()
        }
    }

    private fun loadStateAsUiState(profileId: Int): LoadedPluginState {
        val stored = loadStoredState(profileId)
        var requiresMigration = false
        val scrapers = stored?.scrapers
            ?.mapNotNull { storedScraper ->
                storedScraper.restorePluginScraper { scraperId ->
                    PluginStorage.loadScraperCode(profileId, scraperId)
                }?.also { restored ->
                    requiresMigration = requiresMigration || restored.requiresMigration
                }?.scraper
            }
            ?: emptyList()
        val csRepoUrls = scrapers
            .filter(PluginScraper::isCloudStream)
            .mapTo(mutableSetOf()) { it.repositoryUrl }
        return LoadedPluginState(
            state = PluginsUiState(
                pluginsEnabled = stored?.pluginsEnabled ?: true,
                cloudStreamEnabled = stored?.cloudStreamEnabled ?: true,
                groupStreamsByRepository = stored?.groupStreamsByRepository ?: false,
                groupCloudStreamByRepository = stored?.groupCloudStreamByRepository ?: false,
                repositories = stored?.repositories
                    ?.map {
                        val inferredCs = it.isCloudStream ||
                            it.version.equals("CS3", ignoreCase = true) ||
                            it.manifestUrl.isDirectCs3Url() ||
                            it.manifestUrl in csRepoUrls
                        PluginRepositoryItem(
                            manifestUrl = it.manifestUrl,
                            name = it.name,
                            description = it.description,
                            version = it.version,
                            scraperCount = it.scraperCount,
                            lastUpdated = it.lastUpdated,
                            isRefreshing = false,
                            errorMessage = null,
                            enabled = it.enabled,
                            isCloudStream = inferredCs,
                        )
                    }
                    ?: emptyList(),
                scrapers = scrapers,
            ),
            requiresMigration = requiresMigration,
        )
    }

    private fun String.isDirectCs3Url(): Boolean =
        substringBefore("?").substringBefore("#").endsWith(".cs3", ignoreCase = true)

    private fun dedupeManifestUrls(urls: List<String>): List<String> =
        urls.map(::ensureManifestSuffix).distinct()

    private fun ensureManifestSuffix(url: String): String {
        val withoutFragment = url.trim().substringBefore("#")
        val path = withoutFragment.substringBefore("?").trimEnd('/')
        val query = withoutFragment.substringAfter("?", "")
        val withSuffix = if (path.endsWith(".json", ignoreCase = true) || path.endsWith(".cs3", ignoreCase = true)) {
            path
        } else {
            "$path/manifest.json"
        }
        return if (query.isEmpty()) withSuffix else "$withSuffix?$query"
    }

    private fun normalizeManifestUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        require(trimmed.isNotEmpty()) { runBlocking { getString(Res.string.plugins_error_enter_repo_url) } }

        val normalizedScheme = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            else -> "https://$trimmed"
        }

        val withoutFragment = normalizedScheme.substringBefore("#")
        val query = withoutFragment.substringAfter("?", "")
        val path = withoutFragment.substringBefore("?").trimEnd('/')
        val manifestPath = if (path.endsWith(".json", ignoreCase = true) || path.endsWith(".cs3", ignoreCase = true)) path else "$path/manifest.json"
        return if (query.isEmpty()) manifestPath else "$manifestPath?$query"
    }

    private fun resolveEffectiveProfileId(profileId: Int): Int =
        effectiveProfileId(ProfileRepository.state.value.activeProfile, profileId)

    private fun effectiveProfileId(profile: NuvioProfile?, profileId: Int): Int =
        if (profile != null && !profile.id.isBlank() && profile.usesPrimaryPlugins) 1 else profileId
}
