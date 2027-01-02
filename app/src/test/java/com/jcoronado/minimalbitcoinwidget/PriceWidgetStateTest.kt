package com.jcoronado.minimalbitcoinwidget

import com.jcoronado.minimalbitcoinwidget.classes.WidgetColorStyle
import com.jcoronado.minimalbitcoinwidget.classes.WidgetFont
import com.jcoronado.minimalbitcoinwidget.classes.WidgetPriceSize
import com.jcoronado.minimalbitcoinwidget.classes.WidgetStyleConfig
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTheme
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
}
