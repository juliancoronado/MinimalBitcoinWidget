package com.jcoronado.minimalbitcoinwidget

import android.view.ContextThemeWrapper
import android.widget.TextView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jcoronado.minimalbitcoinwidget.ui.components.resolveSystemWidgetTypography
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LiveWidgetTypographyInstrumentedTest {

    @Test
    fun resolveSystemWidgetTypography_matchesDeviceDefaultTextView() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val cleanTheme = context.resources.newTheme().apply {
            applyStyle(android.R.style.Theme_DeviceDefault, true)
        }
        val expectedTextView = TextView(ContextThemeWrapper(context, cleanTheme))

        val resolved = resolveSystemWidgetTypography(context)

        val expectedLetterSpacing = expectedTextView.letterSpacing.takeIf { it.isFinite() } ?: 0f
        val expectedFeatures = expectedTextView.fontFeatureSettings?.takeIf { it.isNotEmpty() }
        assertEquals(expectedLetterSpacing, resolved.letterSpacingEm, 0.0f)
        assertEquals(expectedFeatures, resolved.fontFeatureSettings)

        val expectedTypeface = expectedTextView.typeface
        if (expectedTypeface != null) {
            val resolver = createFontFamilyResolver(context)
            val resolvedTypeface = resolver.resolve(
                fontFamily = resolved.fontFamily,
                fontWeight = FontWeight.Normal,
                fontStyle = FontStyle.Normal
            ).value
            assertEquals(expectedTypeface, resolvedTypeface)
        } else {
            assertEquals(FontFamily.Default, resolved.fontFamily)
        }
    }
}
