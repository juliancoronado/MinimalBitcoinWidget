package com.jcoronado.minimalbitcoinwidget.classes

import androidx.annotation.StringRes
import com.jcoronado.minimalbitcoinwidget.R

enum class WidgetColorStyle(
    val key: String,
    @StringRes val labelResId: Int
) {
    DYNAMIC("dynamic", R.string.widget_colors_dynamic),
    SOLID("solid", R.string.widget_colors_solid),
    TRANSPARENT("transparent", R.string.widget_colors_transparent);

    companion object {
        val DEFAULT = DYNAMIC

        fun fromKey(key: String?): WidgetColorStyle {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DEFAULT
        }
    }
}
