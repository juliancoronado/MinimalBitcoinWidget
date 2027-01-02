package com.jcoronado.minimalbitcoinwidget.classes

import android.content.SharedPreferences
import kotlinx.serialization.Serializable

/**
 * Encapsulates the visual styling options shared across global widget defaults
 * and per-instance Glance widget configurations.
 */
@Serializable
data class WidgetStyleConfig(
    val fontKey: String = WidgetFont.DEFAULT.key,
    val priceSizeKey: String = WidgetPriceSize.DEFAULT.key,
    val colorStyleKey: String = WidgetColorStyle.DEFAULT.key,
    val themeKey: String = WidgetTheme.DEFAULT.key,
    val transparentBackground: Boolean = false,
    val transparentTextColorKey: String = WidgetTransparentTextColor.DEFAULT.key,
    val shapeKey: String = WidgetShape.DEFAULT.key,
    val timeframeKey: String = WidgetTimeframe.DEFAULT.key
) {
    val font: WidgetFont
        get() = WidgetFont.fromKey(fontKey)

    val priceSize: WidgetPriceSize
        get() = WidgetPriceSize.fromKey(priceSizeKey)

    val colorStyle: WidgetColorStyle
        get() = WidgetColorStyle.fromKey(colorStyleKey)

    val theme: WidgetTheme
        get() = WidgetTheme.fromKey(themeKey)

    val transparentTextColor: WidgetTransparentTextColor
        get() = WidgetTransparentTextColor.fromKey(transparentTextColorKey)

    val shape: WidgetShape
        get() = WidgetShape.fromKey(shapeKey)

    val timeframe: WidgetTimeframe
        get() = WidgetTimeframe.fromKey(timeframeKey)

    companion object {
        val APP_DEFAULT = WidgetStyleConfig()

        fun fromEnums(
            font: WidgetFont = WidgetFont.DEFAULT,
            priceSize: WidgetPriceSize = WidgetPriceSize.DEFAULT,
            colorStyle: WidgetColorStyle = WidgetColorStyle.DEFAULT,
            theme: WidgetTheme = WidgetTheme.DEFAULT,
            transparentBackground: Boolean = false,
            transparentTextColor: WidgetTransparentTextColor = WidgetTransparentTextColor.DEFAULT,
            shape: WidgetShape = WidgetShape.DEFAULT,
            timeframe: WidgetTimeframe = WidgetTimeframe.DEFAULT
        ): WidgetStyleConfig {
            return WidgetStyleConfig(
                fontKey = font.key,
                priceSizeKey = priceSize.key,
                colorStyleKey = colorStyle.key,
                themeKey = theme.key,
                transparentBackground = transparentBackground,
                transparentTextColorKey = transparentTextColor.key,
                shapeKey = shape.key,
                timeframeKey = timeframe.key
            )
        }

        fun fromSharedPreferences(prefs: SharedPreferences): WidgetStyleConfig {
            return WidgetStyleConfig(
                fontKey = prefs.getString(Prefs.SELECTED_WIDGET_FONT, WidgetFont.DEFAULT.key)
                    ?: WidgetFont.DEFAULT.key,
                priceSizeKey = prefs.getString(Prefs.WIDGET_PRICE_SIZE, WidgetPriceSize.DEFAULT.key)
                    ?: WidgetPriceSize.DEFAULT.key,
                colorStyleKey = prefs.getString(Prefs.WIDGET_COLOR_STYLE, WidgetColorStyle.DEFAULT.key)
                    ?: WidgetColorStyle.DEFAULT.key,
                themeKey = prefs.getString(Prefs.WIDGET_THEME, WidgetTheme.DEFAULT.key)
                    ?: WidgetTheme.DEFAULT.key,
                transparentTextColorKey = prefs.getString(
                    Prefs.WIDGET_TRANSPARENT_TEXT_COLOR,
                    WidgetTransparentTextColor.DEFAULT.key
                ) ?: WidgetTransparentTextColor.DEFAULT.key
            )
        }
    }
}
