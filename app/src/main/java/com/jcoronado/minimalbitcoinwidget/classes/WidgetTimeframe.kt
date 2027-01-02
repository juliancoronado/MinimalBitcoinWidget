package com.jcoronado.minimalbitcoinwidget.classes

import androidx.annotation.StringRes
import com.jcoronado.minimalbitcoinwidget.R

enum class WidgetTimeframe(
    val key: String,
    @StringRes val labelResId: Int,
    @StringRes val shortLabelResId: Int?,
    val intervalIndex: Int?
) {
    APP_DEFAULT(
        key = "app_default",
        labelResId = R.string.widget_timeframe_app_default,
        shortLabelResId = null,
        intervalIndex = null
    ),
    H24(
        key = "24h",
        labelResId = R.string.cp_interval1,
        shortLabelResId = R.string.interval_24h,
        intervalIndex = 0
    ),
    D7(
        key = "7d",
        labelResId = R.string.cp_interval2,
        shortLabelResId = R.string.interval_7d,
        intervalIndex = 1
    ),
    D30(
        key = "30d",
        labelResId = R.string.cp_interval3,
        shortLabelResId = R.string.interval_30d,
        intervalIndex = 2
    );

    fun resolveInterval(globalInterval: Int): Int = intervalIndex ?: globalInterval

    companion object {
        val DEFAULT = APP_DEFAULT

        fun fromKey(key: String?): WidgetTimeframe {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DEFAULT
        }
    }
}
