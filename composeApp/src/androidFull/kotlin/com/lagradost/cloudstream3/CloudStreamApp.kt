@file:Suppress("unused")

package com.lagradost.cloudstream3

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import com.lagradost.cloudstream3.utils.DataStore.getKey
import com.lagradost.cloudstream3.utils.DataStore.getKeys
import com.lagradost.cloudstream3.utils.DataStore.removeKey
import com.lagradost.cloudstream3.utils.DataStore.removeKeys
import com.lagradost.cloudstream3.utils.DataStore.setKey
import java.lang.ref.WeakReference

/**
 * Compatibility implementation for CloudStream's CloudStreamApp class.
 * Delegates key/value persistence to DataStore SharedPreferences.
 */
open class CloudStreamApp {
    companion object {
        @JvmStatic
        var cfUserAgent: String = try {
            USER_AGENT
        } catch (_: Throwable) {
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        }

        private var _context: WeakReference<Context>? = null

        @JvmStatic
        var context: Context?
            get() = _context?.get()
            set(value) {
                _context = if (value != null) WeakReference(value) else null
            }

        @JvmStatic
        fun Context.getActivity(): Activity? {
            var ctx: Context? = this
            while (ctx != null) {
                if (ctx is Activity) return ctx
                ctx = (ctx as? ContextWrapper)?.baseContext
            }
            return null
        }

        @JvmStatic
        fun removeKeys(folder: String): Int? = context?.removeKeys(folder)

        @JvmStatic
        fun <T> setKey(path: String, value: T) {
            context?.setKey(path, value)
        }

        @JvmStatic
        fun <T> setKey(folder: String, path: String, value: T) {
            context?.setKey(folder, path, value)
        }

        @JvmStatic
        inline fun <reified T : Any> getKey(path: String, defVal: T?): T? {
            return context?.getKey(path, defVal) ?: defVal
        }

        @JvmStatic
        inline fun <reified T : Any> getKey(path: String): T? {
            return context?.getKey<T>(path)
        }

        @JvmStatic
        inline fun <reified T : Any> getKey(folder: String, path: String): T? {
            return context?.getKey<T>(folder, path)
        }

        @JvmStatic
        inline fun <reified T : Any> getKey(folder: String, path: String, defVal: T?): T? {
            return context?.getKey(folder, path, defVal) ?: defVal
        }

        @JvmStatic
        fun getKeys(folder: String): List<String>? = context?.getKeys(folder)

        @JvmStatic
        fun removeKey(folder: String, path: String) {
            context?.removeKey(folder, path)
        }

        @JvmStatic
        fun removeKey(path: String) {
            context?.removeKey(path)
        }

        @JvmStatic
        fun openBrowser(url: String, fallbackWebView: Boolean = false) {
            val target = AcraApplication.getActivity() ?: context ?: return
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    if (target !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                target.startActivity(intent)
            }
        }
    }
}
