package com.nuvio.app.features.plugins

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.NuvioIconActionButton
import com.nuvio.app.core.ui.NuvioInfoBadge
import com.nuvio.app.core.ui.NuvioInputField
import com.nuvio.app.core.ui.NuvioPrimaryButton
import com.nuvio.app.core.ui.NuvioSectionLabel
import com.nuvio.app.core.ui.NuvioSurfaceCard
import com.nuvio.app.features.plugins.runtime.PluginRuntime
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.cloudstream_action_hide_extensions
import nuvio.composeapp.generated.resources.cloudstream_action_show_extensions
import nuvio.composeapp.generated.resources.cloudstream_badge_disabled
import nuvio.composeapp.generated.resources.cloudstream_badge_enabled
import nuvio.composeapp.generated.resources.cloudstream_badge_extensions
import nuvio.composeapp.generated.resources.cloudstream_badge_off
import nuvio.composeapp.generated.resources.cloudstream_button_install_repo
import nuvio.composeapp.generated.resources.cloudstream_cd_toggle_repo
import nuvio.composeapp.generated.resources.cloudstream_empty_extensions
import nuvio.composeapp.generated.resources.cloudstream_empty_filtered
import nuvio.composeapp.generated.resources.cloudstream_empty_repos_subtitle
import nuvio.composeapp.generated.resources.cloudstream_empty_repos_title
import nuvio.composeapp.generated.resources.cloudstream_enable_globally_desc
import nuvio.composeapp.generated.resources.cloudstream_enable_globally_title
import nuvio.composeapp.generated.resources.cloudstream_group_by_repo_desc
import nuvio.composeapp.generated.resources.cloudstream_group_by_repo_title
import nuvio.composeapp.generated.resources.cloudstream_input_placeholder
import nuvio.composeapp.generated.resources.cloudstream_message_installed_disabled
import nuvio.composeapp.generated.resources.cloudstream_repo_fallback_label
import nuvio.composeapp.generated.resources.cloudstream_search_placeholder
import nuvio.composeapp.generated.resources.cloudstream_section_add_repo
import nuvio.composeapp.generated.resources.cloudstream_section_extensions
import nuvio.composeapp.generated.resources.cloudstream_section_installed_repos
import nuvio.composeapp.generated.resources.plugins_action_disable_all
import nuvio.composeapp.generated.resources.plugins_action_enable_all
import nuvio.composeapp.generated.resources.plugins_action_show_more
import nuvio.composeapp.generated.resources.plugins_badge_active_count
import nuvio.composeapp.generated.resources.plugins_badge_disabled
import nuvio.composeapp.generated.resources.plugins_badge_enabled
import nuvio.composeapp.generated.resources.plugins_badge_providers
import nuvio.composeapp.generated.resources.plugins_badge_refreshing
import nuvio.composeapp.generated.resources.plugins_badge_repo_off
import nuvio.composeapp.generated.resources.plugins_badge_repos
import nuvio.composeapp.generated.resources.plugins_button_install_repo
import nuvio.composeapp.generated.resources.plugins_button_installing
import nuvio.composeapp.generated.resources.plugins_button_test_provider
import nuvio.composeapp.generated.resources.plugins_button_testing
import nuvio.composeapp.generated.resources.plugins_cd_delete_repo
import nuvio.composeapp.generated.resources.plugins_cd_refresh_repo
import nuvio.composeapp.generated.resources.plugins_empty_providers
import nuvio.composeapp.generated.resources.plugins_empty_repos_subtitle
import nuvio.composeapp.generated.resources.plugins_empty_repos_title
import nuvio.composeapp.generated.resources.plugins_enable_globally_desc
import nuvio.composeapp.generated.resources.plugins_enable_globally_title
import nuvio.composeapp.generated.resources.plugins_error_enter_repo_url
import nuvio.composeapp.generated.resources.plugins_filter_all
import nuvio.composeapp.generated.resources.plugins_filter_disabled
import nuvio.composeapp.generated.resources.plugins_filter_enabled
import nuvio.composeapp.generated.resources.plugins_group_by_repo_desc
import nuvio.composeapp.generated.resources.plugins_group_by_repo_title
import nuvio.composeapp.generated.resources.plugins_input_manifest_placeholder
import nuvio.composeapp.generated.resources.plugins_install_enable_desc
import nuvio.composeapp.generated.resources.plugins_install_enable_title
import nuvio.composeapp.generated.resources.plugins_message_installed
import nuvio.composeapp.generated.resources.plugins_provider_disabled_by_repo
import nuvio.composeapp.generated.resources.plugins_provider_no_description
import nuvio.composeapp.generated.resources.plugins_provider_version
import nuvio.composeapp.generated.resources.plugins_repo_fallback_label
import nuvio.composeapp.generated.resources.plugins_repo_version
import nuvio.composeapp.generated.resources.plugins_section_add_repo
import nuvio.composeapp.generated.resources.plugins_section_installed_repos
import nuvio.composeapp.generated.resources.plugins_section_overview
import nuvio.composeapp.generated.resources.plugins_section_providers
import nuvio.composeapp.generated.resources.plugins_tab_cloudstream
import nuvio.composeapp.generated.resources.plugins_tab_plugins
import nuvio.composeapp.generated.resources.plugins_test_failed
import nuvio.composeapp.generated.resources.plugins_test_results_count
import org.jetbrains.compose.resources.stringResource

private const val INITIAL_VISIBLE_SCRAPERS = 25
private const val VISIBLE_SCRAPERS_STEP = 25

private enum class PluginsSectionTab {
    Plugins,
    CloudStream,
}

private enum class ScraperFilterMode {
    All,
    Enabled,
    Disabled,
}

@Composable
fun PluginsSettingsPageContent(
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) {
        PluginRepository.initialize()
    }

    val uiState by PluginRepository.uiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val cloudStreamSupported = remember { CloudStreamBridge.isSupported() }

    var selectedTabName by rememberSaveable { mutableStateOf(PluginsSectionTab.Plugins.name) }
    val selectedTab = remember(selectedTabName, cloudStreamSupported) {
        if (!cloudStreamSupported) {
            PluginsSectionTab.Plugins
        } else {
            runCatching { PluginsSectionTab.valueOf(selectedTabName) }
                .getOrDefault(PluginsSectionTab.Plugins)
        }
    }

    // Regular Plugins tab state
    var pluginRepoUrl by rememberSaveable { mutableStateOf("") }
    var pluginMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var pluginEnableOnInstall by rememberSaveable { mutableStateOf(true) }
    var isAddingPlugin by remember { mutableStateOf(false) }
    var pluginSearchQuery by rememberSaveable { mutableStateOf("") }
    var pluginFilterName by rememberSaveable { mutableStateOf(ScraperFilterMode.All.name) }
    var pluginVisibleLimit by rememberSaveable { mutableIntStateOf(INITIAL_VISIBLE_SCRAPERS) }

    // CloudStream tab state
    var csRepoUrl by rememberSaveable { mutableStateOf("") }
    var csMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var csEnableOnInstall by rememberSaveable { mutableStateOf(false) }
    var isAddingCs by remember { mutableStateOf(false) }
    var csSearchQuery by rememberSaveable { mutableStateOf("") }
    var csFilterName by rememberSaveable { mutableStateOf(ScraperFilterMode.All.name) }
    var csSelectedRepoFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var csVisibleLimit by rememberSaveable { mutableIntStateOf(INITIAL_VISIBLE_SCRAPERS) }

    val testingScraperIds = remember { mutableStateMapOf<String, Boolean>() }
    val testResults = remember { mutableStateMapOf<String, List<PluginRuntimeResult>>() }

    var configuringScraper by remember { mutableStateOf<PluginScraper?>(null) }
    var configuringLayout by remember { mutableStateOf<String?>(null) }

    // Partition repos & scrapers strictly into Plugins vs CloudStream
    val csScraperRepoUrls = remember(uiState.scrapers) {
        uiState.scrapers
            .filter(PluginScraper::isCloudStream)
            .mapTo(mutableSetOf()) { it.repositoryUrl }
    }
    val (cloudStreamRepos, pluginRepos) = remember(uiState.repositories, csScraperRepoUrls) {
        val cs = mutableListOf<PluginRepositoryItem>()
        val js = mutableListOf<PluginRepositoryItem>()
        uiState.repositories
            .sortedBy { it.name.lowercase() }
            .forEach { repo ->
                if (repo.isCloudStreamRepo(csScraperRepoUrls)) cs += repo else js += repo
            }
        cs to js
    }
    val repositoryByUrl = remember(uiState.repositories) {
        uiState.repositories.associateBy { it.manifestUrl }
    }
    val repositoryNameByUrl = remember(uiState.repositories) {
        uiState.repositories.associate { it.manifestUrl to it.name }
    }

    val (cloudStreamScrapers, pluginScrapers) = remember(uiState.scrapers, repositoryNameByUrl) {
        val cs = mutableListOf<PluginScraper>()
        val js = mutableListOf<PluginScraper>()
        uiState.scrapers
            .sortedWith(
                compareBy<PluginScraper>(
                    { repositoryNameByUrl[it.repositoryUrl]?.lowercase() ?: it.repositoryUrl.lowercase() },
                    { it.name.lowercase() },
                ),
            )
            .forEach { scraper ->
                if (scraper.isCloudStream()) cs += scraper else js += scraper
            }
        cs to js
    }

    val scraperCountsByRepo = remember(uiState.scrapers) {
        val total = mutableMapOf<String, Int>()
        val enabled = mutableMapOf<String, Int>()
        uiState.scrapers.forEach { scraper ->
            total[scraper.repositoryUrl] = (total[scraper.repositoryUrl] ?: 0) + 1
            if (scraper.enabled && scraper.manifestEnabled) {
                enabled[scraper.repositoryUrl] = (enabled[scraper.repositoryUrl] ?: 0) + 1
            }
        }
        total to enabled
    }
    val totalCountByRepo = scraperCountsByRepo.first
    val enabledCountByRepo = scraperCountsByRepo.second

    // Reset repo filter if that repo was removed
    LaunchedEffect(cloudStreamRepos, csSelectedRepoFilter) {
        if (csSelectedRepoFilter != null && cloudStreamRepos.none { it.manifestUrl == csSelectedRepoFilter }) {
            csSelectedRepoFilter = null
        }
    }

    val repoFallbackLabel = stringResource(Res.string.plugins_repo_fallback_label)
    val csRepoFallbackLabel = stringResource(Res.string.cloudstream_repo_fallback_label)
    val testFailedDefault = stringResource(Res.string.plugins_test_failed)
    val installedTemplate = stringResource(Res.string.plugins_message_installed)
    val installedDisabledTemplate = stringResource(Res.string.cloudstream_message_installed_disabled)
    val enterRepoUrlError = stringResource(Res.string.plugins_error_enter_repo_url)

    fun clearRepoTestState(manifestUrl: String) {
        val removedIds = uiState.scrapers
            .filter { it.repositoryUrl == manifestUrl }
            .map { it.id }
        removedIds.forEach { id ->
            testResults.remove(id)
            testingScraperIds.remove(id)
        }
    }

    fun openScraperSettings(scraper: PluginScraper) {
        coroutineScope.launch {
            if (CloudStreamBridge.isCloudStreamScraper(scraper)) {
                when (val outcome = CloudStreamBridge.openPluginSettings(scraper)) {
                    CloudStreamSettingsOutcome.OpenedNative -> Unit
                    is CloudStreamSettingsOutcome.OpenFallbackDialog -> {
                        configuringScraper = scraper
                        configuringLayout = outcome.layoutJson
                    }
                    is CloudStreamSettingsOutcome.Error -> {
                        testResults[scraper.id] = listOf(
                            PluginRuntimeResult(
                                title = outcome.message,
                                name = outcome.message,
                                url = "about:settings",
                            ),
                        )
                    }
                }
                return@launch
            }
            val layout = PluginRuntime.getPluginSettingsLayout(scraper.code, scraper.id)
            if (layout != null) {
                configuringScraper = scraper
                configuringLayout = layout
            }
        }
    }

    fun runScraperTest(scraperId: String) {
        if (testingScraperIds[scraperId] == true) return
        testingScraperIds[scraperId] = true
        coroutineScope.launch {
            try {
                PluginRepository.testScraper(scraperId)
                    .onSuccess { results ->
                        testResults[scraperId] = results
                    }
                    .onFailure { error ->
                        val detail = error.message?.takeIf { it.isNotBlank() } ?: testFailedDefault
                        testResults[scraperId] = listOf(
                            PluginRuntimeResult(
                                title = detail,
                                name = detail,
                                url = "about:error",
                            ),
                        )
                    }
            } finally {
                testingScraperIds.remove(scraperId)
            }
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (cloudStreamSupported) {
            SectionTabSwitcher(
                selectedTab = selectedTab,
                pluginRepoCount = pluginRepos.size,
                cloudStreamRepoCount = cloudStreamRepos.size,
                onSelect = { selectedTabName = it.name },
            )
        }

        when (selectedTab) {
            PluginsSectionTab.Plugins -> {
                val activePluginFilter = runCatching { ScraperFilterMode.valueOf(pluginFilterName) }
                    .getOrDefault(ScraperFilterMode.All)
                val filteredPluginScrapers = remember(pluginScrapers, pluginSearchQuery, activePluginFilter, repositoryNameByUrl) {
                    filterScrapers(
                        scrapers = pluginScrapers,
                        query = pluginSearchQuery,
                        filterMode = activePluginFilter,
                        repoFilterUrl = null,
                        repositoryNameByUrl = repositoryNameByUrl,
                    )
                }

                NuvioSectionLabel(stringResource(Res.string.plugins_section_overview))
                NuvioSurfaceCard {
                    BadgeFlowRow(
                        badges = listOf(
                            stringResource(Res.string.plugins_badge_repos, pluginRepos.size),
                            stringResource(Res.string.plugins_badge_providers, pluginScrapers.size),
                            if (uiState.pluginsEnabled) {
                                stringResource(Res.string.plugins_badge_enabled)
                            } else {
                                stringResource(Res.string.plugins_badge_disabled)
                            },
                        ),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsToggleRow(
                        title = stringResource(Res.string.plugins_enable_globally_title),
                        description = stringResource(Res.string.plugins_enable_globally_desc),
                        checked = uiState.pluginsEnabled,
                        onCheckedChange = { PluginRepository.setPluginsEnabled(it) },
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsToggleRow(
                        title = stringResource(Res.string.plugins_group_by_repo_title),
                        description = stringResource(Res.string.plugins_group_by_repo_desc),
                        checked = uiState.groupStreamsByRepository,
                        onCheckedChange = { PluginRepository.setGroupStreamsByRepository(it) },
                    )
                }

                NuvioSectionLabel(stringResource(Res.string.plugins_section_add_repo))
                AddRepositoryCard(
                    url = pluginRepoUrl,
                    onUrlChange = {
                        pluginRepoUrl = it
                        pluginMessage = null
                    },
                    placeholder = stringResource(Res.string.plugins_input_manifest_placeholder),
                    enableOnInstall = pluginEnableOnInstall,
                    onEnableOnInstallChange = { pluginEnableOnInstall = it },
                    isAdding = isAddingPlugin,
                    buttonLabel = stringResource(Res.string.plugins_button_install_repo),
                    message = pluginMessage,
                    onInstallClick = {
                        val requested = pluginRepoUrl.trim()
                        if (requested.isBlank()) {
                            pluginMessage = enterRepoUrlError
                            return@AddRepositoryCard
                        }
                        isAddingPlugin = true
                        pluginMessage = null
                        coroutineScope.launch {
                            when (
                                val result = PluginRepository.addRepository(
                                    rawUrl = requested,
                                    enableOnInstall = pluginEnableOnInstall,
                                    cloudStreamOnly = if (cloudStreamSupported) false else null,
                                )
                            ) {
                                is AddPluginRepositoryResult.Success -> {
                                    pluginRepoUrl = ""
                                    pluginMessage = if (pluginEnableOnInstall) {
                                        installedTemplate.replace("%1\$s", result.repository.name)
                                    } else {
                                        installedDisabledTemplate.replace("%1\$s", result.repository.name)
                                    }
                                }
                                is AddPluginRepositoryResult.Error -> {
                                    pluginMessage = result.message
                                }
                            }
                            isAddingPlugin = false
                        }
                    },
                )

                NuvioSectionLabel(stringResource(Res.string.plugins_section_installed_repos))
                if (pluginRepos.isEmpty()) {
                    EmptyCard(
                        title = stringResource(Res.string.plugins_empty_repos_title),
                        subtitle = stringResource(Res.string.plugins_empty_repos_subtitle),
                    )
                } else {
                    pluginRepos.forEach { repo ->
                        val repoTotal = totalCountByRepo[repo.manifestUrl] ?: repo.scraperCount
                        val repoActive = enabledCountByRepo[repo.manifestUrl] ?: 0
                        RepositoryCard(
                            repo = repo,
                            totalCount = repoTotal,
                            countBadge = stringResource(Res.string.plugins_badge_providers, repoTotal),
                            activeCount = repoActive,
                            showBulkActions = repoTotal > 1,
                            isRepoFiltered = false,
                            onToggleRepoEnabled = { enabled ->
                                PluginRepository.setRepositoryEnabled(repo.manifestUrl, enabled)
                            },
                            onRefresh = {
                                PluginRepository.refreshRepository(repo.manifestUrl, pushAfterRefresh = true)
                            },
                            onDelete = {
                                clearRepoTestState(repo.manifestUrl)
                                PluginRepository.removeRepository(repo.manifestUrl)
                            },
                            onEnableAll = {
                                PluginRepository.setRepositoryScrapersEnabled(repo.manifestUrl, true)
                            },
                            onDisableAll = {
                                PluginRepository.setRepositoryScrapersEnabled(repo.manifestUrl, false)
                            },
                            onToggleFilterByRepo = null,
                        )
                    }
                }

                NuvioSectionLabel(stringResource(Res.string.plugins_section_providers))
                if (pluginScrapers.size > 8) {
                    SearchAndFilterBar(
                        query = pluginSearchQuery,
                        onQueryChange = {
                            pluginSearchQuery = it
                            pluginVisibleLimit = INITIAL_VISIBLE_SCRAPERS
                        },
                        placeholder = stringResource(Res.string.cloudstream_search_placeholder),
                        activeFilter = activePluginFilter,
                        onFilterSelected = {
                            pluginFilterName = it.name
                            pluginVisibleLimit = INITIAL_VISIBLE_SCRAPERS
                        },
                        repoFilterName = null,
                        onClearRepoFilter = null,
                    )
                }

                if (pluginScrapers.isEmpty()) {
                    NuvioSurfaceCard {
                        Text(
                            text = stringResource(Res.string.plugins_empty_providers),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else if (filteredPluginScrapers.isEmpty()) {
                    NuvioSurfaceCard {
                        Text(
                            text = stringResource(Res.string.cloudstream_empty_filtered),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val visible = if (pluginSearchQuery.isNotBlank()) {
                        filteredPluginScrapers
                    } else {
                        filteredPluginScrapers.take(pluginVisibleLimit)
                    }
                    visible.forEach { scraper ->
                        val parentRepo = repositoryByUrl[scraper.repositoryUrl]
                        val repositoryName = parentRepo?.name
                            ?: scraper.repositoryUrl.fallbackRepositoryLabel(repoFallbackLabel)
                        ScraperCard(
                            scraper = scraper,
                            repositoryName = repositoryName,
                            isRepoEnabled = parentRepo?.enabled ?: true,
                            isGlobalSectionEnabled = uiState.pluginsEnabled,
                            isCloudStream = false,
                            isTesting = testingScraperIds[scraper.id] == true,
                            testResults = testResults[scraper.id],
                            onToggle = { PluginRepository.toggleScraper(scraper.id, it) },
                            onOpenSettings = { openScraperSettings(scraper) },
                            onTest = { runScraperTest(scraper.id) },
                        )
                    }
                    val remaining = filteredPluginScrapers.size - visible.size
                    if (remaining > 0) {
                        ShowMoreButton(
                            remaining = remaining,
                            onClick = { pluginVisibleLimit += VISIBLE_SCRAPERS_STEP },
                        )
                    }
                }
            }

            PluginsSectionTab.CloudStream -> {
                val activeCsFilter = runCatching { ScraperFilterMode.valueOf(csFilterName) }
                    .getOrDefault(ScraperFilterMode.All)
                val filteredCsScrapers = remember(
                    cloudStreamScrapers,
                    csSearchQuery,
                    activeCsFilter,
                    csSelectedRepoFilter,
                    repositoryNameByUrl,
                ) {
                    filterScrapers(
                        scrapers = cloudStreamScrapers,
                        query = csSearchQuery,
                        filterMode = activeCsFilter,
                        repoFilterUrl = csSelectedRepoFilter,
                        repositoryNameByUrl = repositoryNameByUrl,
                    )
                }

                NuvioSectionLabel(stringResource(Res.string.plugins_section_overview))
                NuvioSurfaceCard {
                    BadgeFlowRow(
                        badges = listOf(
                            stringResource(Res.string.plugins_badge_repos, cloudStreamRepos.size),
                            stringResource(Res.string.cloudstream_badge_extensions, cloudStreamScrapers.size),
                            if (uiState.cloudStreamEnabled) {
                                stringResource(Res.string.cloudstream_badge_enabled)
                            } else {
                                stringResource(Res.string.cloudstream_badge_disabled)
                            },
                        ),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsToggleRow(
                        title = stringResource(Res.string.cloudstream_enable_globally_title),
                        description = stringResource(Res.string.cloudstream_enable_globally_desc),
                        checked = uiState.cloudStreamEnabled,
                        onCheckedChange = { PluginRepository.setCloudStreamEnabled(it) },
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsToggleRow(
                        title = stringResource(Res.string.cloudstream_group_by_repo_title),
                        description = stringResource(Res.string.cloudstream_group_by_repo_desc),
                        checked = uiState.groupCloudStreamByRepository,
                        onCheckedChange = { PluginRepository.setGroupCloudStreamByRepository(it) },
                    )
                }

                NuvioSectionLabel(stringResource(Res.string.cloudstream_section_add_repo))
                AddRepositoryCard(
                    url = csRepoUrl,
                    onUrlChange = {
                        csRepoUrl = it
                        csMessage = null
                    },
                    placeholder = stringResource(Res.string.cloudstream_input_placeholder),
                    enableOnInstall = csEnableOnInstall,
                    onEnableOnInstallChange = { csEnableOnInstall = it },
                    isAdding = isAddingCs,
                    buttonLabel = stringResource(Res.string.cloudstream_button_install_repo),
                    message = csMessage,
                    onInstallClick = {
                        val requested = csRepoUrl.trim()
                        if (requested.isBlank()) {
                            csMessage = enterRepoUrlError
                            return@AddRepositoryCard
                        }
                        isAddingCs = true
                        csMessage = null
                        coroutineScope.launch {
                            when (
                                val result = PluginRepository.addRepository(
                                    rawUrl = requested,
                                    enableOnInstall = csEnableOnInstall,
                                    cloudStreamOnly = true,
                                )
                            ) {
                                is AddPluginRepositoryResult.Success -> {
                                    csRepoUrl = ""
                                    csMessage = if (csEnableOnInstall) {
                                        installedTemplate.replace("%1\$s", result.repository.name)
                                    } else {
                                        installedDisabledTemplate.replace("%1\$s", result.repository.name)
                                    }
                                }
                                is AddPluginRepositoryResult.Error -> {
                                    csMessage = result.message
                                }
                            }
                            isAddingCs = false
                        }
                    },
                )

                NuvioSectionLabel(stringResource(Res.string.cloudstream_section_installed_repos))
                if (cloudStreamRepos.isEmpty()) {
                    EmptyCard(
                        title = stringResource(Res.string.cloudstream_empty_repos_title),
                        subtitle = stringResource(Res.string.cloudstream_empty_repos_subtitle),
                    )
                } else {
                    cloudStreamRepos.forEach { repo ->
                        val repoTotal = totalCountByRepo[repo.manifestUrl] ?: repo.scraperCount
                        val repoActive = enabledCountByRepo[repo.manifestUrl] ?: 0
                        RepositoryCard(
                            repo = repo,
                            totalCount = repoTotal,
                            countBadge = stringResource(Res.string.cloudstream_badge_extensions, repoTotal),
                            activeCount = repoActive,
                            showBulkActions = repoTotal > 1,
                            isRepoFiltered = csSelectedRepoFilter == repo.manifestUrl,
                            onToggleRepoEnabled = { enabled ->
                                PluginRepository.setRepositoryEnabled(repo.manifestUrl, enabled)
                            },
                            onRefresh = {
                                PluginRepository.refreshRepository(repo.manifestUrl, pushAfterRefresh = true)
                            },
                            onDelete = {
                                clearRepoTestState(repo.manifestUrl)
                                if (csSelectedRepoFilter == repo.manifestUrl) {
                                    csSelectedRepoFilter = null
                                }
                                PluginRepository.removeRepository(repo.manifestUrl)
                            },
                            onEnableAll = {
                                PluginRepository.setRepositoryScrapersEnabled(repo.manifestUrl, true)
                            },
                            onDisableAll = {
                                PluginRepository.setRepositoryScrapersEnabled(repo.manifestUrl, false)
                            },
                            onToggleFilterByRepo = if (cloudStreamRepos.size > 1) {
                                {
                                    csSelectedRepoFilter = if (csSelectedRepoFilter == repo.manifestUrl) {
                                        null
                                    } else {
                                        repo.manifestUrl
                                    }
                                    csVisibleLimit = INITIAL_VISIBLE_SCRAPERS
                                }
                            } else {
                                null
                            },
                        )
                    }
                }

                NuvioSectionLabel(stringResource(Res.string.cloudstream_section_extensions))
                if (cloudStreamScrapers.isNotEmpty()) {
                    SearchAndFilterBar(
                        query = csSearchQuery,
                        onQueryChange = {
                            csSearchQuery = it
                            csVisibleLimit = INITIAL_VISIBLE_SCRAPERS
                        },
                        placeholder = stringResource(Res.string.cloudstream_search_placeholder),
                        activeFilter = activeCsFilter,
                        onFilterSelected = {
                            csFilterName = it.name
                            csVisibleLimit = INITIAL_VISIBLE_SCRAPERS
                        },
                        repoFilterName = csSelectedRepoFilter?.let { repositoryNameByUrl[it] },
                        onClearRepoFilter = {
                            csSelectedRepoFilter = null
                            csVisibleLimit = INITIAL_VISIBLE_SCRAPERS
                        },
                    )
                }

                if (cloudStreamScrapers.isEmpty()) {
                    NuvioSurfaceCard {
                        Text(
                            text = stringResource(Res.string.cloudstream_empty_extensions),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else if (filteredCsScrapers.isEmpty()) {
                    NuvioSurfaceCard {
                        Text(
                            text = stringResource(Res.string.cloudstream_empty_filtered),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val visible = if (csSearchQuery.isNotBlank()) {
                        filteredCsScrapers
                    } else {
                        filteredCsScrapers.take(csVisibleLimit)
                    }
                    visible.forEach { scraper ->
                        val parentRepo = repositoryByUrl[scraper.repositoryUrl]
                        val repositoryName = parentRepo?.name
                            ?: scraper.repositoryUrl.fallbackRepositoryLabel(csRepoFallbackLabel)
                        ScraperCard(
                            scraper = scraper,
                            repositoryName = repositoryName,
                            isRepoEnabled = parentRepo?.enabled ?: true,
                            isGlobalSectionEnabled = uiState.cloudStreamEnabled,
                            isCloudStream = true,
                            isTesting = testingScraperIds[scraper.id] == true,
                            testResults = testResults[scraper.id],
                            onToggle = { PluginRepository.toggleScraper(scraper.id, it) },
                            onOpenSettings = { openScraperSettings(scraper) },
                            onTest = { runScraperTest(scraper.id) },
                        )
                    }
                    val remaining = filteredCsScrapers.size - visible.size
                    if (remaining > 0) {
                        ShowMoreButton(
                            remaining = remaining,
                            onClick = { csVisibleLimit += VISIBLE_SCRAPERS_STEP },
                        )
                    }
                }
            }
        }
    }

    if (configuringScraper != null && configuringLayout != null) {
        PluginSettingsDialog(
            scraperId = configuringScraper!!.id,
            scraperName = configuringScraper!!.name,
            layoutJson = configuringLayout!!,
            onDismiss = {
                configuringScraper = null
                configuringLayout = null
            },
        )
    }
}

@Composable
private fun SectionTabSwitcher(
    selectedTab: PluginsSectionTab,
    pluginRepoCount: Int,
    cloudStreamRepoCount: Int,
    onSelect: (PluginsSectionTab) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SectionTabPill(
                label = if (pluginRepoCount > 0) {
                    "${stringResource(Res.string.plugins_tab_plugins)} ($pluginRepoCount)"
                } else {
                    stringResource(Res.string.plugins_tab_plugins)
                },
                icon = Icons.Rounded.Extension,
                selected = selectedTab == PluginsSectionTab.Plugins,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(PluginsSectionTab.Plugins) },
            )
            SectionTabPill(
                label = if (cloudStreamRepoCount > 0) {
                    "${stringResource(Res.string.plugins_tab_cloudstream)} ($cloudStreamRepoCount)"
                } else {
                    stringResource(Res.string.plugins_tab_cloudstream)
                },
                icon = Icons.Rounded.CloudDownload,
                selected = selectedTab == PluginsSectionTab.CloudStream,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(PluginsSectionTab.CloudStream) },
            )
        }
    }
}

@Composable
private fun SectionTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val containerColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = containerColor,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun AddRepositoryCard(
    url: String,
    onUrlChange: (String) -> Unit,
    placeholder: String,
    enableOnInstall: Boolean,
    onEnableOnInstallChange: (Boolean) -> Unit,
    isAdding: Boolean,
    buttonLabel: String,
    message: String?,
    onInstallClick: () -> Unit,
) {
    NuvioSurfaceCard {
        NuvioInputField(
            value = url,
            onValueChange = onUrlChange,
            placeholder = placeholder,
        )
        Spacer(modifier = Modifier.height(12.dp))
        SettingsToggleRow(
            title = stringResource(Res.string.plugins_install_enable_title),
            description = stringResource(Res.string.plugins_install_enable_desc),
            checked = enableOnInstall,
            onCheckedChange = onEnableOnInstallChange,
        )
        Spacer(modifier = Modifier.height(14.dp))
        NuvioPrimaryButton(
            text = if (isAdding) {
                stringResource(Res.string.plugins_button_installing)
            } else {
                buttonLabel
            },
            enabled = url.isNotBlank() && !isAdding,
            onClick = onInstallClick,
        )
        message?.let { text ->
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyCard(
    title: String,
    subtitle: String,
) {
    NuvioSurfaceCard {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RepositoryCard(
    repo: PluginRepositoryItem,
    totalCount: Int,
    countBadge: String,
    activeCount: Int,
    showBulkActions: Boolean,
    isRepoFiltered: Boolean,
    onToggleRepoEnabled: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit,
    onEnableAll: () -> Unit,
    onDisableAll: () -> Unit,
    onToggleFilterByRepo: (() -> Unit)?,
) {
    NuvioSurfaceCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = repo.name,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                repo.version?.let { version ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(Res.string.plugins_repo_version, version),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = repo.manifestUrl,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = repo.enabled,
                    onCheckedChange = onToggleRepoEnabled,
                )
                NuvioIconActionButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = stringResource(Res.string.plugins_cd_refresh_repo),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onRefresh,
                )
                NuvioIconActionButton(
                    icon = Icons.Rounded.Delete,
                    contentDescription = stringResource(Res.string.plugins_cd_delete_repo),
                    tint = MaterialTheme.colorScheme.error,
                    onClick = onDelete,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        BadgeFlowRow(
            badges = buildList {
                add(countBadge)
                add(stringResource(Res.string.plugins_badge_active_count, activeCount))
                if (!repo.enabled) {
                    add(stringResource(Res.string.plugins_badge_repo_off))
                }
                if (repo.isRefreshing) {
                    add(stringResource(Res.string.plugins_badge_refreshing))
                }
            },
        )
        if (showBulkActions || onToggleFilterByRepo != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBulkActions) {
                    TextButton(onClick = onEnableAll) {
                        Text(text = stringResource(Res.string.plugins_action_enable_all))
                    }
                    TextButton(onClick = onDisableAll) {
                        Text(text = stringResource(Res.string.plugins_action_disable_all))
                    }
                }
                if (onToggleFilterByRepo != null) {
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = onToggleFilterByRepo) {
                        Text(
                            text = if (isRepoFiltered) {
                                stringResource(Res.string.cloudstream_action_hide_extensions)
                            } else {
                                stringResource(Res.string.cloudstream_action_show_extensions, totalCount)
                            },
                        )
                    }
                }
            }
        }
        repo.errorMessage?.let { errorMessage ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchAndFilterBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    activeFilter: ScraperFilterMode,
    onFilterSelected: (ScraperFilterMode) -> Unit,
    repoFilterName: String?,
    onClearRepoFilter: (() -> Unit)?,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        NuvioInputField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = placeholder,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilterChip(
                selected = activeFilter == ScraperFilterMode.All,
                onClick = { onFilterSelected(ScraperFilterMode.All) },
                label = { Text(stringResource(Res.string.plugins_filter_all)) },
            )
            FilterChip(
                selected = activeFilter == ScraperFilterMode.Enabled,
                onClick = { onFilterSelected(ScraperFilterMode.Enabled) },
                label = { Text(stringResource(Res.string.plugins_filter_enabled)) },
            )
            FilterChip(
                selected = activeFilter == ScraperFilterMode.Disabled,
                onClick = { onFilterSelected(ScraperFilterMode.Disabled) },
                label = { Text(stringResource(Res.string.plugins_filter_disabled)) },
            )
            if (!repoFilterName.isNullOrBlank() && onClearRepoFilter != null) {
                FilterChip(
                    selected = true,
                    onClick = onClearRepoFilter,
                    label = {
                        Text(
                            text = "$repoFilterName ×",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun ScraperCard(
    scraper: PluginScraper,
    repositoryName: String,
    isRepoEnabled: Boolean,
    isGlobalSectionEnabled: Boolean,
    isCloudStream: Boolean,
    isTesting: Boolean,
    testResults: List<PluginRuntimeResult>?,
    onToggle: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onTest: () -> Unit,
) {
    val effectivelyActive = scraper.enabled && scraper.manifestEnabled && isRepoEnabled && isGlobalSectionEnabled

    NuvioSurfaceCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (isCloudStream) Icons.Rounded.CloudDownload else Icons.Rounded.Extension,
                    contentDescription = null,
                    tint = if (effectivelyActive) Color(0xFF68B76A) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = repositoryName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = scraper.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = scraper.description.ifBlank {
                            stringResource(Res.string.plugins_provider_no_description)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (scraper.hasSettings) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Provider settings",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Switch(
                    checked = scraper.enabled,
                    onCheckedChange = onToggle,
                    enabled = scraper.manifestEnabled,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        BadgeFlowRow(
            badges = buildList {
                add(scraper.supportedTypes.joinToString(" | "))
                add(stringResource(Res.string.plugins_provider_version, scraper.version))
                if (!scraper.manifestEnabled) {
                    add(stringResource(Res.string.plugins_provider_disabled_by_repo))
                } else if (!isRepoEnabled) {
                    add(stringResource(Res.string.plugins_badge_repo_off))
                } else if (!isGlobalSectionEnabled && isCloudStream) {
                    add(stringResource(Res.string.cloudstream_badge_off))
                }
            },
        )

        Spacer(modifier = Modifier.height(12.dp))
        NuvioPrimaryButton(
            text = if (isTesting) {
                stringResource(Res.string.plugins_button_testing)
            } else {
                stringResource(Res.string.plugins_button_test_provider)
            },
            enabled = !isTesting,
            onClick = onTest,
        )

        if (!testResults.isNullOrEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(Res.string.plugins_test_results_count, testResults.size),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            testResults.take(8).forEach { result ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = result.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = result.url,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BadgeFlowRow(badges: List<String>) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        badges.forEach { badge ->
            NuvioInfoBadge(text = badge)
        }
    }
}

@Composable
private fun ShowMoreButton(
    remaining: Int,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.plugins_action_show_more, remaining),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun filterScrapers(
    scrapers: List<PluginScraper>,
    query: String,
    filterMode: ScraperFilterMode,
    repoFilterUrl: String?,
    repositoryNameByUrl: Map<String, String>,
): List<PluginScraper> {
    val normalizedQuery = query.trim().lowercase()
    return scrapers.filter { scraper ->
        if (repoFilterUrl != null && scraper.repositoryUrl != repoFilterUrl) return@filter false
        when (filterMode) {
            ScraperFilterMode.All -> Unit
            ScraperFilterMode.Enabled -> if (!scraper.enabled || !scraper.manifestEnabled) return@filter false
            ScraperFilterMode.Disabled -> if (scraper.enabled && scraper.manifestEnabled) return@filter false
        }
        if (normalizedQuery.isEmpty()) return@filter true
        val repoName = repositoryNameByUrl[scraper.repositoryUrl].orEmpty()
        scraper.name.contains(normalizedQuery, ignoreCase = true) ||
            scraper.description.contains(normalizedQuery, ignoreCase = true) ||
            repoName.contains(normalizedQuery, ignoreCase = true)
    }
}

private fun String.fallbackRepositoryLabel(fallback: String): String {
    val withoutQuery = substringBefore("?")
    val withoutManifest = withoutQuery.removeSuffix("/manifest.json")
    val host = withoutManifest.substringAfter("://", withoutManifest).substringBefore('/')
    return host.ifBlank {
        withoutManifest.substringAfterLast('/').ifBlank { fallback }
    }
}
