@file:Suppress("unused")

package com.lagradost.cloudstream3.plugins

import java.util.concurrent.ConcurrentHashMap

/** Top-level CloudStream PluginData model matching app signature. */
data class PluginData(
    val internalName: String = "",
    val url: String? = null,
    val isOnline: Boolean = true,
    val filePath: String = "",
    val version: Int = 0,
)

/** Compatibility stub for CloudStream PluginManager referenced by extensions. */
object PluginManager {
    private val onlinePlugins = ConcurrentHashMap<String, PluginData>()
    private val loadedPluginsByPath = ConcurrentHashMap<String, Plugin>()

    fun registerLoadedPlugin(data: PluginData, plugin: Plugin?) {
        if (data.filePath.isNotBlank()) {
            onlinePlugins[data.filePath] = data
            if (plugin != null) {
                loadedPluginsByPath[data.filePath] = plugin
            }
        }
    }

    fun getPluginsOnline(): Array<PluginData> = onlinePlugins.values.toTypedArray()

    fun getPluginsLocal(): Array<PluginData> = emptyArray()

    fun unloadPlugin(absolutePath: String) {
        onlinePlugins.remove(absolutePath)
        val plugin = loadedPluginsByPath.remove(absolutePath) ?: return
        runCatching { plugin.beforeUnload() }
    }
}
