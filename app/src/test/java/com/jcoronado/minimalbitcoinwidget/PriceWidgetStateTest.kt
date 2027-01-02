package com.jcoronado.minimalbitcoinwidget

import com.jcoronado.minimalbitcoinwidget.classes.WidgetColorStyle
import com.jcoronado.minimalbitcoinwidget.classes.WidgetFont
import com.jcoronado.minimalbitcoinwidget.classes.WidgetPriceSize
import com.jcoronado.minimalbitcoinwidget.classes.WidgetShape
import com.jcoronado.minimalbitcoinwidget.classes.WidgetStyleConfig
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTheme
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTimeframe
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTransparentTextColor
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidgetState
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidgetStateDefinition
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class PriceWidgetStateTest {

    @Test
    fun `available state round-trips through serializer preserving custom style`() = runBlocking {
        val original = PriceWidgetState.Available(
            price = 94500.50,
            changePercentage = 3.25,
            intervalLabelResId = R.string.interval_24h,
            currency = "eur",
            fontKey = WidgetFont.SYSTEM_DEFAULT.key,
            priceSizeKey = WidgetPriceSize.LARGE.key,
            colorStyleKey = WidgetColorStyle.DYNAMIC.key,
            themeKey = WidgetTheme.DARK.key,
            transparentBackground = true,
            transparentTextColorKey = WidgetTransparentTextColor.DARK.key,
            sparklinePrices = listOf(91000.0, 93000.0, 94500.50)
        )

        val output = ByteArrayOutputStream()
        PriceWidgetStateDefinition.PriceWidgetStateSerializer.writeTo(original, output)
        val restored = PriceWidgetStateDefinition.PriceWidgetStateSerializer.readFrom(
            ByteArrayInputStream(output.toByteArray())
        )

        assertEquals(original, restored)
        assertEquals(WidgetColorStyle.DYNAMIC, restored.styleConfig().colorStyle)
        assertTrue(restored.styleConfig().transparentBackground)
        assertEquals(WidgetTransparentTextColor.DARK, restored.styleConfig().transparentTextColor)
    }

    @Test
    fun `loading state round-trips with custom style before price fetch completes`() = runBlocking {
        val customStyle = WidgetStyleConfig.fromEnums(
            font = WidgetFont.SYSTEM_DEFAULT,
            priceSize = WidgetPriceSize.SMALL,
            colorStyle = WidgetColorStyle.SOLID,
            theme = WidgetTheme.DARK
        )
        val original = PriceWidgetState.Loading().withStyle(customStyle)

        val output = ByteArrayOutputStream()
        PriceWidgetStateDefinition.PriceWidgetStateSerializer.writeTo(original, output)
        val restored = PriceWidgetStateDefinition.PriceWidgetStateSerializer.readFrom(
            ByteArrayInputStream(output.toByteArray())
        )

        assertTrue(restored is PriceWidgetState.Loading)
        assertEquals(customStyle, restored.styleConfig())
    }

    @Test
    fun `legacy json with unknown fields deserializes cleanly`() = runBlocking {
        val legacyJson = """
            {
                "type": "com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidgetState.Available",
                "price": 62000.0,
                "changePercentage": 1.5,
                "intervalLabelResId": 123,
                "currency": "usd",
                "fontKey": "app_default",
                "priceSizeKey": "large",
                "colorStyleKey": "solid",
                "themeKey": "dark",
                "transparentTextColorKey": "light",
                "sparklinePrices": [60000.0, 62000.0],
                "useCustomStyle": true
            }
        """.trimIndent()

        val restored = PriceWidgetStateDefinition.PriceWidgetStateSerializer.readFrom(
            ByteArrayInputStream(legacyJson.toByteArray())
        )

        assertTrue(restored is PriceWidgetState.Available)
        assertEquals(WidgetColorStyle.SOLID, restored.styleConfig().colorStyle)
        assertEquals(WidgetPriceSize.LARGE, restored.styleConfig().priceSize)
    }

    @Test
    fun `legacy loading json without style fields deserializes cleanly to APP_DEFAULT`() = runBlocking {
        val legacyJson = """
            {"type":"com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidgetState.Loading"}
        """.trimIndent()

        val restored = PriceWidgetStateDefinition.PriceWidgetStateSerializer.readFrom(
            ByteArrayInputStream(legacyJson.toByteArray())
        )

        assertTrue(restored is PriceWidgetState.Loading)
        assertEquals(WidgetStyleConfig.APP_DEFAULT, restored.styleConfig())
    }

    @Test
    fun `withStyle updates error state and nested lastValidState styling together`() {
        val lastValid = PriceWidgetState.Available(
            price = 80000.0,
            changePercentage = -1.2,
            intervalLabelResId = R.string.interval_7d,
            currency = "usd"
        )
        val errorState = PriceWidgetState.Error(
            message = "Network error",
            lastValidState = lastValid
        )

        val newStyle = WidgetStyleConfig.fromEnums(
            font = WidgetFont.SYSTEM_DEFAULT,
            priceSize = WidgetPriceSize.LARGE,
            colorStyle = WidgetColorStyle.SOLID,
            theme = WidgetTheme.LIGHT,
            transparentBackground = true,
            transparentTextColor = WidgetTransparentTextColor.DARK
        )

        val updated = errorState.withStyle(newStyle) as PriceWidgetState.Error
        assertEquals(newStyle, updated.styleConfig())
        assertEquals(newStyle, updated.lastValidState?.styleConfig())
    }

    @Test
    fun `shapeKey round-trips through serializer and defaults to DIAGONAL_PILL for legacy json`() = runBlocking {
        val original = PriceWidgetState.Available(
            price = 96400.0,
            changePercentage = 2.4,
            intervalLabelResId = R.string.interval_24h,
            currency = "usd",
            shapeKey = WidgetShape.COOKIE_4.key
        )

        val output = ByteArrayOutputStream()
        PriceWidgetStateDefinition.PriceWidgetStateSerializer.writeTo(original, output)
        val restored = PriceWidgetStateDefinition.PriceWidgetStateSerializer.readFrom(
            ByteArrayInputStream(output.toByteArray())
        )

        assertEquals(original, restored)
        assertEquals(WidgetShape.COOKIE_4, restored.styleConfig().shape)

        val legacyJsonWithoutShape = """
            {
                "type": "com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidgetState.Available",
                "price": 62000.0,
                "changePercentage": 1.5,
                "intervalLabelResId": 123,
                "currency": "usd"
            }
        """.trimIndent()
        val restoredLegacy = PriceWidgetStateDefinition.PriceWidgetStateSerializer.readFrom(
            ByteArrayInputStream(legacyJsonWithoutShape.toByteArray())
        )
        assertEquals(WidgetShape.DIAGONAL_PILL, restoredLegacy.styleConfig().shape)
    }

    @Test
    fun `withStyle updates shapeKey on all state variants`() {
        val style = WidgetStyleConfig.fromEnums(shape = WidgetShape.DIAGONAL_PILL)
        val loading = PriceWidgetState.Loading().withStyle(style)
        val available = PriceWidgetState.Available(
            price = 90000.0,
            changePercentage = 1.0,
            intervalLabelResId = R.string.interval_24h,
            currency = "usd"
        ).withStyle(style)
        val error = PriceWidgetState.Error(
            message = "err",
            lastValidState = available as PriceWidgetState.Available
        ).withStyle(WidgetStyleConfig.fromEnums(shape = WidgetShape.ROUNDED_SQUARE)) as PriceWidgetState.Error

        assertEquals(WidgetShape.DIAGONAL_PILL, loading.styleConfig().shape)
        assertEquals(WidgetShape.DIAGONAL_PILL, available.styleConfig().shape)
        assertEquals(WidgetShape.ROUNDED_SQUARE, error.styleConfig().shape)
        assertEquals(WidgetShape.ROUNDED_SQUARE, error.lastValidState?.styleConfig()?.shape)
    }

    @Test
    fun `WidgetTimeframe fromKey parses keys case-insensitively and falls back to APP_DEFAULT`() {
        assertEquals(WidgetTimeframe.APP_DEFAULT, WidgetTimeframe.fromKey("app_default"))
        assertEquals(WidgetTimeframe.H24, WidgetTimeframe.fromKey("24h"))
        assertEquals(WidgetTimeframe.H24, WidgetTimeframe.fromKey("24H"))
        assertEquals(WidgetTimeframe.D7, WidgetTimeframe.fromKey("7d"))
        assertEquals(WidgetTimeframe.D30, WidgetTimeframe.fromKey("30D"))
        assertEquals(WidgetTimeframe.APP_DEFAULT, WidgetTimeframe.fromKey(null))
        assertEquals(WidgetTimeframe.APP_DEFAULT, WidgetTimeframe.fromKey("unknown"))
    }

    @Test
    fun `WidgetTimeframe resolveInterval follows global for APP_DEFAULT and overrides otherwise`() {
        assertEquals(0, WidgetTimeframe.APP_DEFAULT.resolveInterval(0))
        assertEquals(1, WidgetTimeframe.APP_DEFAULT.resolveInterval(1))
        assertEquals(2, WidgetTimeframe.APP_DEFAULT.resolveInterval(2))

        assertEquals(0, WidgetTimeframe.H24.resolveInterval(1))
        assertEquals(0, WidgetTimeframe.H24.resolveInterval(2))
        assertEquals(1, WidgetTimeframe.D7.resolveInterval(0))
        assertEquals(1, WidgetTimeframe.D7.resolveInterval(2))
        assertEquals(2, WidgetTimeframe.D30.resolveInterval(0))
        assertEquals(2, WidgetTimeframe.D30.resolveInterval(1))
    }

    @Test
    fun `timeframeKey round-trips through serializer and defaults to APP_DEFAULT for legacy json`() = runBlocking {
        val original = PriceWidgetState.Available(
            price = 96400.0,
            changePercentage = 5.1,
            intervalLabelResId = R.string.interval_30d,
            currency = "usd",
            timeframeKey = WidgetTimeframe.D30.key
        )

        val output = ByteArrayOutputStream()
        PriceWidgetStateDefinition.PriceWidgetStateSerializer.writeTo(original, output)
        val restored = PriceWidgetStateDefinition.PriceWidgetStateSerializer.readFrom(
            ByteArrayInputStream(output.toByteArray())
        )

        assertEquals(original, restored)
        assertEquals(WidgetTimeframe.D30, restored.styleConfig().timeframe)

        val legacyJsonWithoutTimeframe = """
            {
                "type": "com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidgetState.Available",
                "price": 62000.0,
                "changePercentage": 1.5,
                "intervalLabelResId": 123,
                "currency": "usd",
                "shapeKey": "circle"
            }
        """.trimIndent()
        val restoredLegacy = PriceWidgetStateDefinition.PriceWidgetStateSerializer.readFrom(
            ByteArrayInputStream(legacyJsonWithoutTimeframe.toByteArray())
        )
        assertEquals(WidgetTimeframe.APP_DEFAULT, restoredLegacy.styleConfig().timeframe)
        assertEquals(WidgetShape.CIRCLE, restoredLegacy.styleConfig().shape)
    }

    @Test
    fun `withStyle updates timeframeKey on all state variants`() {
        val h24Style = WidgetStyleConfig.fromEnums(timeframe = WidgetTimeframe.H24)
        val d30Style = WidgetStyleConfig.fromEnums(timeframe = WidgetTimeframe.D30)

        val loading = PriceWidgetState.Loading().withStyle(h24Style)
        val available = PriceWidgetState.Available(
            price = 90000.0,
            changePercentage = 1.0,
            intervalLabelResId = R.string.interval_7d,
            currency = "usd"
        ).withStyle(h24Style)
        val error = PriceWidgetState.Error(
            message = "err",
            lastValidState = available as PriceWidgetState.Available
        ).withStyle(d30Style) as PriceWidgetState.Error

        assertEquals(WidgetTimeframe.H24, loading.styleConfig().timeframe)
        assertEquals(WidgetTimeframe.H24, available.styleConfig().timeframe)
        assertEquals(WidgetTimeframe.D30, error.styleConfig().timeframe)
        assertEquals(WidgetTimeframe.D30, error.lastValidState?.styleConfig()?.timeframe)
    }
}
