@file:Suppress("unused")

package com.lagradost.cloudstream3

import android.app.Activity
import android.content.Context
import com.lagradost.api.setContext
import com.lagradost.api.setCtx
import com.lagradost.cloudstream3.utils.DataStore
import com.lagradost.cloudstream3.utils.DataStore.getKeyUnchecked
import com.lagradost.cloudstream3.utils.DataStore.removeKey
import com.lagradost.cloudstream3.utils.DataStore.removeKeys
import com.lagradost.cloudstream3.utils.DataStore.setKey
import java.lang.ref.WeakReference

/**
 * Compatibility implementation for CloudStream's AcraApplication.
 * Persists extension settings via DataStore SharedPreferences so provider settings
 * configured in openSettings survive across sessions.
 */
open class AcraApplication {
    companion object {
        @JvmStatic
        var context: Context? = null
            set(value) {
                field = value
                CloudStreamApp.context = value
                if (value != null) {
                    setContext(WeakReference(value))
                    setCtx(WeakReference(value))
                }
            }

        private var activityRef: WeakReference<Activity>? = null

        @JvmStatic
        fun getActivity(): Activity? = activityRef?.get()

        @JvmStatic
        fun setActivity(activity: Activity?) {
            activityRef = if (activity != null) WeakReference(activity) else null
            CommonActivity.activity = activity
            if (activity != null) {
                setContext(WeakReference(activity))
                setCtx(WeakReference(activity))
            }
        }

        @JvmStatic
        fun <T> getKey(path: String, key: String, default: T? = null): T? {
            val ctx = context ?: return default
            return ctx.getKeyUnchecked(DataStore.getFolderName(path, key), default)
        }

        @JvmStatic
        fun <T> getKey(key: String, default: T? = null): T? {
            val ctx = context ?: return default
            return ctx.getKeyUnchecked(key, default)
        }

        @JvmStatic
        fun setKey(path: String, key: String, value: Any?) {
            context?.setKey(path, key, value)
        }

        @JvmStatic
        fun setKey(key: String, value: Any?) {
            context?.setKey(key, value)
        }

        @JvmStatic
        fun removeKeys(prefix: String) {
            context?.removeKeys(prefix)
        }

        @JvmStatic
        fun removeKey(path: String, key: String) {
            context?.removeKey(path, key)
        }

        @JvmStatic
        fun removeKey(key: String) {
            context?.removeKey(key)
        }
    }
}
