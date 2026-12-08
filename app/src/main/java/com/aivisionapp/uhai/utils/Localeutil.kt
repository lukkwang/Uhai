package com.aivisionapp.uhai.utils

import android.content.Context
import android.os.Build
import java.util.Locale

fun getCurrentAppLanguage(context: Context): String {
    val configuration = context.resources.configuration
    val locale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        configuration.locales.get(0)
    } else {
        @Suppress("DEPRECATION")
        configuration.locale
    }

    return locale?.language ?: Locale.getDefault().language
}