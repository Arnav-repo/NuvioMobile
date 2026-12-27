@file:Suppress("unused")

package com.lagradost.cloudstream3

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.widget.Toast

/** Compatibility helper for CommonActivity referenced by CloudStream extensions. */
object CommonActivity {
    @JvmField
    var activity: Activity? = null

    private val mainHandler = Handler(Looper.getMainLooper())

    fun getActivity(): Activity? = activity

    fun showToast(message: String, duration: Int? = null) {
        showToast(activity, message, duration)
    }

    fun showToast(activity: Activity?, message: String, duration: Int? = null) {
        val ctx = activity ?: AcraApplication.context ?: return
        val toastDuration = duration ?: Toast.LENGTH_SHORT
        if (Looper.myLooper() == Looper.getMainLooper()) {
            Toast.makeText(ctx, message, toastDuration).show()
        } else {
            mainHandler.post {
                Toast.makeText(ctx, message, toastDuration).show()
            }
        }
    }
}
