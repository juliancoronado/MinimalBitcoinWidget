package com.jcoronado.minimalbitcoinwidget.classes

import androidx.annotation.StringRes
import com.jcoronado.minimalbitcoinwidget.R

/**
 * Material 3 Expressive container shapes supported by
 * [com.jcoronado.minimalbitcoinwidget.widgets.glance.ShapePriceWidget].
 */
enum class WidgetShape(
    val key: String,
    @StringRes val labelResId: Int
) {
    DIAGONAL_PILL("diagonal_pill", R.string.widget_shape_diagonal_pill),
    CIRCLE("circle", R.string.widget_shape_circle),
    ROUNDED_SQUARE("rounded_square", R.string.widget_shape_rounded_square),
    COOKIE_4("cookie_4", R.string.widget_shape_cookie_4),
    COOKIE_9("cookie_9", R.string.widget_shape_scallop);

    companion object {
        val DEFAULT = DIAGONAL_PILL

        fun fromKey(key: String?): WidgetShape {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DEFAULT
        }
    }
}
