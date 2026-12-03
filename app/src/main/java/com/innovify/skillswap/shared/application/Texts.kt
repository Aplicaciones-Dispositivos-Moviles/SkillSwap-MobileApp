package com.innovify.skillswap.shared.application

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes

/**
 * Reads the visible text from the string resources: res/values (en-US, the default language) and
 * res/values-b+es+419 (Latin American Spanish). The label functions receive it as a parameter, so the unit tests
 * resolve the same resource files without a device.
 */
interface Texts {
    fun get(@StringRes id: Int, vararg args: Any): String

    fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String
}

/** Texts of the phone's current language. */
class ContextTexts(private val context: Context) : Texts {
    override fun get(id: Int, vararg args: Any): String = context.getString(id, *args)

    override fun plural(id: Int, count: Int, vararg args: Any): String =
        context.resources.getQuantityString(id, count, *args)
}

fun Context.texts(): Texts = ContextTexts(this)
