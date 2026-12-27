@file:Suppress("unused")

package com.lagradost.cloudstream3.utils

import android.content.Context
import androidx.annotation.StringRes

/** Compatibility UiText implementation matching CloudStream app API. */
sealed class UiText {
    data class DynamicString(val value: String) : UiText() {
        override fun toString(): String = value
    }

    class StringResource(
        @StringRes val resId: Int,
        val args: List<Any> = emptyList(),
    ) : UiText() {
        override fun equals(other: Any?): Boolean {
            if (other !is StringResource) return false
            return resId == other.resId && args == other.args
        }

        override fun hashCode(): Int {
            var result = resId
            result = 31 * result + args.hashCode()
            return result
        }
    }

    fun asStringNull(context: Context?): String? {
        if (context == null) return null
        return runCatching { asString(context) }.getOrNull()
    }

    fun asString(context: Context): String {
        return when (this) {
            is DynamicString -> value
            is StringResource -> {
                val str = context.getString(resId)
                if (args.isEmpty()) {
                    str
                } else {
                    str.format(
                        *args.map {
                            when (it) {
                                is UiText -> it.asString(context)
                                else -> it
                            }
                        }.toTypedArray()
                    )
                }
            }
        }
    }
}

fun txt(value: String): UiText = UiText.DynamicString(value)

@JvmName("txtNull")
fun txt(value: String?): UiText? = value?.let(UiText::DynamicString)

fun txt(@StringRes resId: Int, vararg args: Any): UiText =
    UiText.StringResource(resId, args.toList())
