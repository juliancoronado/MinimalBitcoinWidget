package com.jcoronado.minimalbitcoinwidget

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Resources
import androidx.compose.ui.text.font.FontFamily
import com.jcoronado.minimalbitcoinwidget.classes.WidgetFont
import com.jcoronado.minimalbitcoinwidget.ui.components.SystemWidgetTypography
import com.jcoronado.minimalbitcoinwidget.ui.components.resolveSystemWidgetTypography
import com.jcoronado.minimalbitcoinwidget.ui.components.resolveWidgetTypography
import com.jcoronado.minimalbitcoinwidget.ui.theme.googleSansRoundedFontFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveWidgetTypographyTest {

    @Test
    fun `APP_DEFAULT uses bundled rounded font with tight bitmap padding and ignores system overrides`() {
        val systemTypography = SystemWidgetTypography(
            fontFamily = FontFamily.Serif,
            letterSpacingEm = 0.08f,
            fontFeatureSettings = "tnum"
        )

        val resolved = resolveWidgetTypography(WidgetFont.APP_DEFAULT, systemTypography)

        assertEquals(googleSansRoundedFontFamily, resolved.fontFamily)
        assertEquals(WidgetFont.APP_DEFAULT.letterSpacingEm, resolved.letterSpacingEm, 0.0f)
        assertNull(resolved.fontFeatureSettings)
        assertFalse(resolved.includeFontPadding)
    }

    @Test
    fun `SYSTEM_DEFAULT mirrors probed TextView typography with includeFontPadding enabled`() {
        val systemTypography = SystemWidgetTypography(
            fontFamily = FontFamily.Monospace,
            letterSpacingEm = 0.015f,
            fontFeatureSettings = "ss01"
        )

        val resolved = resolveWidgetTypography(WidgetFont.SYSTEM_DEFAULT, systemTypography)

        assertEquals(FontFamily.Monospace, resolved.fontFamily)
        assertEquals(0.015f, resolved.letterSpacingEm, 0.0f)
        assertEquals("ss01", resolved.fontFeatureSettings)
        assertTrue(resolved.includeFontPadding)
    }

    @Test
    fun `WidgetFont getFontFamily defaults SYSTEM_DEFAULT to FontFamily Default and accepts resolved override`() {
        assertEquals(googleSansRoundedFontFamily, WidgetFont.APP_DEFAULT.getFontFamily(FontFamily.Serif))
        assertEquals(FontFamily.Default, WidgetFont.SYSTEM_DEFAULT.getFontFamily())
        assertEquals(FontFamily.Serif, WidgetFont.SYSTEM_DEFAULT.getFontFamily(FontFamily.Serif))
    }

    @Test
    fun `resolveSystemWidgetTypography falls back gracefully when platform theme lookup fails`() {
        val throwingContext: Context = object : ContextWrapper(null) {
            override fun getResources(): Resources {
                throw UnsupportedOperationException("No Android resources in JVM test")
            }
        }

        val resolved = resolveSystemWidgetTypography(throwingContext)

        assertEquals(FontFamily.Default, resolved.fontFamily)
        assertEquals(0f, resolved.letterSpacingEm, 0.0f)
        assertNull(resolved.fontFeatureSettings)
    }
}
