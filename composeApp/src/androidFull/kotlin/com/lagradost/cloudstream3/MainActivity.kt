@file:Suppress("unused")

package com.lagradost.cloudstream3

import com.lagradost.cloudstream3.utils.Event

/** Stub so plugins' `activity is MainActivity` and `MainActivity.afterPluginsLoadedEvent` checks resolve cleanly. */
open class MainActivity {
    companion object {
        val afterPluginsLoadedEvent = Event<Boolean>()
    }
}
