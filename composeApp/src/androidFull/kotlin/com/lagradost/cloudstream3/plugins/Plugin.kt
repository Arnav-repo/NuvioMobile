@file:Suppress("unused")

package com.lagradost.cloudstream3.plugins

import android.app.Activity
import android.content.Context
import android.content.res.Resources
import android.util.Log
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.utils.ExtractorApi
import com.lagradost.cloudstream3.utils.extractorApis

/**
 * Base class that CloudStream extensions extend.
 * Supports openSettings, resources, MainAPI and ExtractorApi registration.
 */
open class Plugin {
    private val _registeredMainAPIs = mutableListOf<MainAPI>()
    private val _registeredExtractorAPIs = mutableListOf<ExtractorApi>()

    val registeredMainAPIs: List<MainAPI> get() = _registeredMainAPIs
    val registeredExtractorAPIs: List<ExtractorApi> get() = _registeredExtractorAPIs

    /** Extensions set this to provide a custom settings UI callback. */
    var openSettings: ((Context) -> Unit)? = null

    /** Full file path to the loaded .cs3 plugin. */
    var filename: String? = null

    var __filename: String?
        get() = filename
        set(value) {
            filename = value
        }

    /** Android Resources loaded from the .cs3 APK for extensions using XML layouts/strings. */
    var resources: Resources? = null

    open fun beforeUnload() {}

    open fun load() {}

    @Suppress("UNUSED_PARAMETER")
    open fun load(activity: Activity?) {
        load()
    }

    fun registerMainAPI(element: MainAPI) {
        Log.d("CS3Plugin", "registerMainAPI called: ${element.name} (${element.javaClass.name})")
        _registeredMainAPIs.add(element)
        element.sourcePlugin = this.filename
        try {
            val providers = com.lagradost.cloudstream3.APIHolder.allProviders as? MutableList<MainAPI>
            if (providers != null) {
                synchronized(providers) {
                    if (element !in providers) {
                        providers.add(element)
                    }
                }
            }
            com.lagradost.cloudstream3.APIHolder.addPluginMapping(element)
        } catch (_: Exception) {}
    }

    fun registerExtractorAPI(element: ExtractorApi) {
        Log.d("CS3Plugin", "registerExtractorAPI called: ${element.name} (${element.javaClass.name})")
        _registeredExtractorAPIs.add(element)
        element.sourcePlugin = this.filename
        extractorApis.add(element)
    }

    open fun load(context: Context) {
        load(context as? Activity)
    }
}
