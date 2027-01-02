package com.jcoronado.minimalbitcoinwidget.widgets.glance

import com.jcoronado.minimalbitcoinwidget.classes.WidgetColorStyle
import com.jcoronado.minimalbitcoinwidget.classes.WidgetFont
import com.jcoronado.minimalbitcoinwidget.classes.WidgetPriceSize
import com.jcoronado.minimalbitcoinwidget.classes.WidgetShape
import com.jcoronado.minimalbitcoinwidget.classes.WidgetStyleConfig
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTheme
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTransparentTextColor
import kotlinx.serialization.Serializable

@Serializable
sealed class PriceWidgetState {
    abstract val fontKey: String
    abstract val priceSizeKey: String
    abstract val colorStyleKey: String
    abstract val themeKey: String
    abstract val transparentBackground: Boolean
    abstract val transparentTextColorKey: String
    abstract val shapeKey: String

    fun styleConfig(): WidgetStyleConfig = WidgetStyleConfig(
        fontKey = fontKey,
        priceSizeKey = priceSizeKey,
        colorStyleKey = colorStyleKey,
        themeKey = themeKey,
        transparentBackground = transparentBackground,
        transparentTextColorKey = transparentTextColorKey,
        shapeKey = shapeKey
    )

    fun withStyle(style: WidgetStyleConfig): PriceWidgetState = when (this) {
        is Loading -> copy(
            fontKey = style.fontKey,
            priceSizeKey = style.priceSizeKey,
            colorStyleKey = style.colorStyleKey,
            themeKey = style.themeKey,
            transparentBackground = style.transparentBackground,
            transparentTextColorKey = style.transparentTextColorKey,
            shapeKey = style.shapeKey
        )
        is Available -> copy(
            fontKey = style.fontKey,
            priceSizeKey = style.priceSizeKey,
            colorStyleKey = style.colorStyleKey,
            themeKey = style.themeKey,
            transparentBackground = style.transparentBackground,
            transparentTextColorKey = style.transparentTextColorKey,
            shapeKey = style.shapeKey
        )
        is Error -> copy(
            lastValidState = lastValidState?.copy(
                fontKey = style.fontKey,
                priceSizeKey = style.priceSizeKey,
                colorStyleKey = style.colorStyleKey,
                themeKey = style.themeKey,
                transparentBackground = style.transparentBackground,
                transparentTextColorKey = style.transparentTextColorKey,
                shapeKey = style.shapeKey
            ),
            fontKey = style.fontKey,
            priceSizeKey = style.priceSizeKey,
            colorStyleKey = style.colorStyleKey,
            themeKey = style.themeKey,
            transparentBackground = style.transparentBackground,
            transparentTextColorKey = style.transparentTextColorKey,
            shapeKey = style.shapeKey
        )
    }

    @Serializable
    data class Loading(
        override val fontKey: String = WidgetFont.DEFAULT.key,
        override val priceSizeKey: String = WidgetPriceSize.DEFAULT.key,
        override val colorStyleKey: String = WidgetColorStyle.DEFAULT.key,
        override val themeKey: String = WidgetTheme.DEFAULT.key,
        override val transparentBackground: Boolean = false,
        override val transparentTextColorKey: String = WidgetTransparentTextColor.DEFAULT.key,
        override val shapeKey: String = WidgetShape.DEFAULT.key
    ) : PriceWidgetState()

    @Serializable
    data class Available(
        val price: Double,
        val changePercentage: Double,
        val intervalLabelResId: Int,
        val currency: String,
        override val fontKey: String = WidgetFont.DEFAULT.key,
        override val priceSizeKey: String = WidgetPriceSize.DEFAULT.key,
        override val colorStyleKey: String = WidgetColorStyle.DEFAULT.key,
        override val themeKey: String = WidgetTheme.DEFAULT.key,
        override val transparentBackground: Boolean = false,
        override val transparentTextColorKey: String = WidgetTransparentTextColor.DEFAULT.key,
        val sparklinePrices: List<Double> = emptyList(),
        override val shapeKey: String = WidgetShape.DEFAULT.key
    ) : PriceWidgetState()

    @Serializable
    data class Error(
        val message: String,
        val lastValidState: Available? = null,
        override val fontKey: String = WidgetFont.DEFAULT.key,
        override val priceSizeKey: String = WidgetPriceSize.DEFAULT.key,
        override val colorStyleKey: String = WidgetColorStyle.DEFAULT.key,
        override val themeKey: String = WidgetTheme.DEFAULT.key,
        override val transparentBackground: Boolean = false,
        override val transparentTextColorKey: String = WidgetTransparentTextColor.DEFAULT.key,
        override val shapeKey: String = WidgetShape.DEFAULT.key
    ) : PriceWidgetState()
}
