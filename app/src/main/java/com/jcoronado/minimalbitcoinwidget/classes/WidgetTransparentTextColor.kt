package com.jcoronado.minimalbitcoinwidget.classes

import androidx.annotation.StringRes
import com.jcoronado.minimalbitcoinwidget.R

enum class WidgetTransparentTextColor(
    val key: String,
    @StringRes val labelResId: Int
) {
    LIGHT("light", R.string.widget_text_color_light),
    DARK("dark", R.string.widget_text_color_dark);

    companion object {
        val DEFAULT = LIGHT

        fun fromKey(key: String?): WidgetTransparentTextColor {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DEFAULT
        }
    }
}
