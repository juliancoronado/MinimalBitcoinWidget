package com.jcoronado.minimalbitcoinwidget.widgets.glance

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.color.ColorProviders as GlanceColorProviders
import androidx.glance.color.colorProviders
import androidx.glance.material3.ColorProviders
import androidx.glance.unit.ResourceColorProvider
import com.jcoronado.minimalbitcoinwidget.R
import com.jcoronado.minimalbitcoinwidget.classes.WidgetColorStyle
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTheme
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTransparentTextColor
import com.jcoronado.minimalbitcoinwidget.ui.theme.darkScheme
import com.jcoronado.minimalbitcoinwidget.ui.theme.lightScheme

object GlanceColorScheme {

    val solidLightScheme: ColorScheme = lightColorScheme(
        surface = Color.White,
        onSurface = Color.Black,
        surfaceContainer = Color.White,
        secondary = Color(0xFF44474E),
        primary = Color(0xFF00875A),
        primaryContainer = Color(0xFFD3F2E5),
        onPrimaryContainer = Color(0xFF004D32),
        error = Color(0xFFDE350B),
        errorContainer = Color(0xFFFFDAD2),
        onErrorContainer = Color(0xFF7A1700),
        surfaceVariant = Color(0xFFE6E8EE),
        onSurfaceVariant = Color(0xFF44474E)
    )

    val solidDarkScheme: ColorScheme = darkColorScheme(
        surface = Color.Black,
        onSurface = Color.White,
        surfaceContainer = Color.Black,
        secondary = Color(0xFFC4C6D0),
        primary = Color(0xFF36B37E),
        primaryContainer = Color(0xFF0A3D29),
        onPrimaryContainer = Color(0xFF7CE8B7),
        error = Color(0xFFFF5630),
        errorContainer = Color(0xFF5C1504),
        onErrorContainer = Color(0xFFFFB4A1),
        surfaceVariant = Color(0xFF2B2D33),
        onSurfaceVariant = Color(0xFFC4C6D0)
    )

    val solidLightColors = ColorProviders(light = solidLightScheme, dark = solidLightScheme)
    val solidDarkColors = ColorProviders(light = solidDarkScheme, dark = solidDarkScheme)
    val solidSystemColors = ColorProviders(light = solidLightScheme, dark = solidDarkScheme)

    val transparentSolidLightTextScheme: ColorScheme = solidDarkScheme.copy(
        secondary = Color.White
    )
    val transparentSolidDarkTextScheme: ColorScheme = solidLightScheme.copy(
        secondary = Color.Black
    )
    val transparentSolidLightTextColors = ColorProviders(
        light = transparentSolidLightTextScheme,
        dark = transparentSolidLightTextScheme
    )
    val transparentSolidDarkTextColors = ColorProviders(
        light = transparentSolidDarkTextScheme,
        dark = transparentSolidDarkTextScheme
    )

    val transparentDynamicFallbackLightTextScheme: ColorScheme = darkScheme.copy(
        secondary = darkScheme.onSurface
    )
    val transparentDynamicFallbackDarkTextScheme: ColorScheme = lightScheme.copy(
        secondary = lightScheme.onSurface
    )
    val transparentDynamicFallbackLightTextColors = ColorProviders(
        light = transparentDynamicFallbackLightTextScheme,
        dark = transparentDynamicFallbackLightTextScheme
    )
    val transparentDynamicFallbackDarkTextColors = ColorProviders(
        light = transparentDynamicFallbackDarkTextScheme,
        dark = transparentDynamicFallbackDarkTextScheme
    )

    val defaultLightColors = ColorProviders(light = lightScheme, dark = lightScheme)
    val defaultDarkColors = ColorProviders(light = darkScheme, dark = darkScheme)
    val colors = ColorProviders(light = lightScheme, dark = darkScheme)

    val solidLightBackground = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFFFFFFFF))
    val solidDarkBackground = ColorProvider(day = Color(0xFF000000), night = Color(0xFF000000))
    val solidSystemBackground = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF000000))

    val bitcoinOrangeLight = Color(0xFFF7931A)
    val bitcoinOrangeDark = Color(0xFFFFA726)
    val bitcoinOrangeLightProvider = ColorProvider(day = bitcoinOrangeLight, night = bitcoinOrangeLight)
    val bitcoinOrangeDarkProvider = ColorProvider(day = bitcoinOrangeDark, night = bitcoinOrangeDark)
    val bitcoinOrangeSystemProvider = ColorProvider(day = bitcoinOrangeLight, night = bitcoinOrangeDark)

    @SuppressLint("RestrictedApi")
    private fun buildDynamicLightColors(
        secondaryRes: Int = R.color.widget_dynamic_light_secondary
    ) = colorProviders(
        primary = ResourceColorProvider(R.color.widget_dynamic_light_primary),
        onPrimary = ResourceColorProvider(R.color.widget_dynamic_light_on_primary),
        primaryContainer = ResourceColorProvider(R.color.widget_dynamic_light_primary_container),
        onPrimaryContainer = ResourceColorProvider(R.color.widget_dynamic_light_on_primary_container),
        secondary = ResourceColorProvider(secondaryRes),
        onSecondary = ResourceColorProvider(R.color.widget_dynamic_light_on_secondary),
        secondaryContainer = ResourceColorProvider(R.color.widget_dynamic_light_secondary_container),
        onSecondaryContainer = ResourceColorProvider(R.color.widget_dynamic_light_on_secondary_container),
        tertiary = ResourceColorProvider(R.color.widget_dynamic_light_tertiary),
        onTertiary = ResourceColorProvider(R.color.widget_dynamic_light_on_tertiary),
        tertiaryContainer = ResourceColorProvider(R.color.widget_dynamic_light_tertiary_container),
        onTertiaryContainer = ResourceColorProvider(R.color.widget_dynamic_light_on_tertiary_container),
        error = ResourceColorProvider(R.color.widget_dynamic_light_error),
        errorContainer = ResourceColorProvider(R.color.widget_dynamic_light_error_container),
        onError = ResourceColorProvider(R.color.widget_dynamic_light_on_error),
        onErrorContainer = ResourceColorProvider(R.color.widget_dynamic_light_on_error_container),
        background = ResourceColorProvider(R.color.widget_dynamic_light_background),
        onBackground = ResourceColorProvider(R.color.widget_dynamic_light_on_background),
        surface = ResourceColorProvider(R.color.widget_dynamic_light_surface),
        onSurface = ResourceColorProvider(R.color.widget_dynamic_light_on_surface),
        surfaceVariant = ResourceColorProvider(R.color.widget_dynamic_light_surface_variant),
        onSurfaceVariant = ResourceColorProvider(R.color.widget_dynamic_light_on_surface_variant),
        outline = ResourceColorProvider(R.color.widget_dynamic_light_outline),
        inverseOnSurface = ResourceColorProvider(R.color.widget_dynamic_light_inverse_on_surface),
        inverseSurface = ResourceColorProvider(R.color.widget_dynamic_light_inverse_surface),
        inversePrimary = ResourceColorProvider(R.color.widget_dynamic_light_inverse_primary),
        widgetBackground = ResourceColorProvider(R.color.widget_dynamic_light_widget_background),
    )

    @SuppressLint("RestrictedApi")
    private fun buildDynamicDarkColors(
        secondaryRes: Int = R.color.widget_dynamic_dark_secondary
    ) = colorProviders(
        primary = ResourceColorProvider(R.color.widget_dynamic_dark_primary),
        onPrimary = ResourceColorProvider(R.color.widget_dynamic_dark_on_primary),
        primaryContainer = ResourceColorProvider(R.color.widget_dynamic_dark_primary_container),
        onPrimaryContainer = ResourceColorProvider(R.color.widget_dynamic_dark_on_primary_container),
        secondary = ResourceColorProvider(secondaryRes),
        onSecondary = ResourceColorProvider(R.color.widget_dynamic_dark_on_secondary),
        secondaryContainer = ResourceColorProvider(R.color.widget_dynamic_dark_secondary_container),
        onSecondaryContainer = ResourceColorProvider(R.color.widget_dynamic_dark_on_secondary_container),
        tertiary = ResourceColorProvider(R.color.widget_dynamic_dark_tertiary),
        onTertiary = ResourceColorProvider(R.color.widget_dynamic_dark_on_tertiary),
        tertiaryContainer = ResourceColorProvider(R.color.widget_dynamic_dark_tertiary_container),
        onTertiaryContainer = ResourceColorProvider(R.color.widget_dynamic_dark_on_tertiary_container),
        error = ResourceColorProvider(R.color.widget_dynamic_dark_error),
        errorContainer = ResourceColorProvider(R.color.widget_dynamic_dark_error_container),
        onError = ResourceColorProvider(R.color.widget_dynamic_dark_on_error),
        onErrorContainer = ResourceColorProvider(R.color.widget_dynamic_dark_on_error_container),
        background = ResourceColorProvider(R.color.widget_dynamic_dark_background),
        onBackground = ResourceColorProvider(R.color.widget_dynamic_dark_on_background),
        surface = ResourceColorProvider(R.color.widget_dynamic_dark_surface),
        onSurface = ResourceColorProvider(R.color.widget_dynamic_dark_on_surface),
        surfaceVariant = ResourceColorProvider(R.color.widget_dynamic_dark_surface_variant),
        onSurfaceVariant = ResourceColorProvider(R.color.widget_dynamic_dark_on_surface_variant),
        outline = ResourceColorProvider(R.color.widget_dynamic_dark_outline),
        inverseOnSurface = ResourceColorProvider(R.color.widget_dynamic_dark_inverse_on_surface),
        inverseSurface = ResourceColorProvider(R.color.widget_dynamic_dark_inverse_surface),
        inversePrimary = ResourceColorProvider(R.color.widget_dynamic_dark_inverse_primary),
        widgetBackground = ResourceColorProvider(R.color.widget_dynamic_dark_widget_background),
    )

    val dynamicLightColors = buildDynamicLightColors()
    val dynamicDarkColors = buildDynamicDarkColors()
    val transparentDynamicDarkTextColors = buildDynamicLightColors(
        secondaryRes = R.color.widget_dynamic_light_on_surface
    )
    val transparentDynamicLightTextColors = buildDynamicDarkColors(
        secondaryRes = R.color.widget_dynamic_dark_on_surface
    )

    /**
     * Resolves the appropriate [ColorProviders] based on [WidgetColorStyle], [WidgetTheme],
     * [transparentBackground], and [WidgetTransparentTextColor].
     */
    @Composable
    fun colorsFor(
        context: Context,
        colorStyle: WidgetColorStyle,
        widgetTheme: WidgetTheme,
        transparentBackground: Boolean = false,
        transparentTextColor: WidgetTransparentTextColor = WidgetTransparentTextColor.DEFAULT
    ): GlanceColorProviders {
        if (transparentBackground) {
            return when (colorStyle) {
                WidgetColorStyle.SOLID -> when (transparentTextColor) {
                    WidgetTransparentTextColor.LIGHT -> transparentSolidLightTextColors
                    WidgetTransparentTextColor.DARK -> transparentSolidDarkTextColors
                }
                WidgetColorStyle.DYNAMIC -> {
                    if (Build.VERSION.SDK_INT >= 31) {
                        when (transparentTextColor) {
                            WidgetTransparentTextColor.LIGHT -> transparentDynamicLightTextColors
                            WidgetTransparentTextColor.DARK -> transparentDynamicDarkTextColors
                        }
                    } else {
                        when (transparentTextColor) {
                            WidgetTransparentTextColor.LIGHT -> transparentDynamicFallbackLightTextColors
                            WidgetTransparentTextColor.DARK -> transparentDynamicFallbackDarkTextColors
                        }
                    }
                }
            }
        }

        return when (colorStyle) {
            WidgetColorStyle.SOLID -> when (widgetTheme) {
                WidgetTheme.LIGHT -> solidLightColors
                WidgetTheme.DARK -> solidDarkColors
                WidgetTheme.SYSTEM -> {
                    if (Build.VERSION.SDK_INT >= 31) {
                        solidSystemColors
                    } else {
                        val sysUiMode = Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                        if (sysUiMode == Configuration.UI_MODE_NIGHT_YES) solidDarkColors else solidLightColors
                    }
                }
            }
            WidgetColorStyle.DYNAMIC -> {
                if (Build.VERSION.SDK_INT >= 31) {
                    when (widgetTheme) {
                        WidgetTheme.LIGHT -> dynamicLightColors
                        WidgetTheme.DARK -> dynamicDarkColors
                        WidgetTheme.SYSTEM -> GlanceTheme.colors
                    }
                } else {
                    when (widgetTheme) {
                        WidgetTheme.LIGHT -> defaultLightColors
                        WidgetTheme.DARK -> defaultDarkColors
                        WidgetTheme.SYSTEM -> {
                            val sysUiMode = Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                            if (sysUiMode == Configuration.UI_MODE_NIGHT_YES) defaultDarkColors else defaultLightColors
                        }
                    }
                }
            }
        }
    }

    /**
     * Applies the appropriate background modifier based on [WidgetColorStyle], [WidgetTheme],
     * [transparentBackground], and system corner radius support.
     */
    @Composable
    fun applyBackground(
        modifier: GlanceModifier,
        colorStyle: WidgetColorStyle,
        widgetTheme: WidgetTheme,
        transparentBackground: Boolean = false,
        systemCornerRadiusDefined: Boolean
    ): GlanceModifier {
        if (transparentBackground) {
            return modifier.background(Color.Transparent)
        }

        // On Android 12+ (API 31+) with system corner radius, use native dynamic theme backgrounds
        if (Build.VERSION.SDK_INT >= 31 && systemCornerRadiusDefined) {
            return when (colorStyle) {
                WidgetColorStyle.SOLID -> {
                    val solidBg = when (widgetTheme) {
                        WidgetTheme.LIGHT -> solidLightBackground
                        WidgetTheme.DARK -> solidDarkBackground
                        WidgetTheme.SYSTEM -> solidSystemBackground
                    }
                    modifier.background(solidBg)
                }
                WidgetColorStyle.DYNAMIC -> {
                    modifier.background(GlanceTheme.colors.widgetBackground)
                }
            }
        }

        // On API < 31, determine night mode at composition time so background, text, and sparkline
        // stay in lockstep without contrast clashes when the system theme changes.
        val isNight = when (widgetTheme) {
            WidgetTheme.DARK -> true
            WidgetTheme.LIGHT -> false
            WidgetTheme.SYSTEM -> {
                val sysUiMode = Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                sysUiMode == Configuration.UI_MODE_NIGHT_YES
            }
        }

        val bgDrawable = when (colorStyle) {
            WidgetColorStyle.SOLID -> {
                if (isNight) R.drawable.glance_widget_bg_solid_dark else R.drawable.glance_widget_bg_solid_light
            }
            WidgetColorStyle.DYNAMIC -> {
                if (isNight) R.drawable.glance_widget_bg_dynamic_dark else R.drawable.glance_widget_bg_dynamic_light
            }
        }

        return modifier.background(ImageProvider(bgDrawable))
    }

    /**
     * Resolves the fill [androidx.glance.unit.ColorProvider] used to tint the white polygon
     * mask bitmap in [ShapePriceWidget], preserving native Dynamic Color and day/night updates.
     */
    @Composable
    fun shapeBackgroundColorProvider(
        colorStyle: WidgetColorStyle,
        widgetTheme: WidgetTheme
    ): androidx.glance.unit.ColorProvider {
        return when (colorStyle) {
            WidgetColorStyle.SOLID -> when (widgetTheme) {
                WidgetTheme.LIGHT -> solidLightBackground
                WidgetTheme.DARK -> solidDarkBackground
                WidgetTheme.SYSTEM -> solidSystemBackground
            }
            WidgetColorStyle.DYNAMIC -> {
                if (Build.VERSION.SDK_INT >= 31) {
                    GlanceTheme.colors.widgetBackground
                } else {
                    when (widgetTheme) {
                        WidgetTheme.LIGHT -> ColorProvider(
                            day = lightScheme.surfaceContainer,
                            night = lightScheme.surfaceContainer
                        )
                        WidgetTheme.DARK -> ColorProvider(
                            day = darkScheme.surfaceContainer,
                            night = darkScheme.surfaceContainer
                        )
                        WidgetTheme.SYSTEM -> ColorProvider(
                            day = lightScheme.surfaceContainer,
                            night = darkScheme.surfaceContainer
                        )
                    }
                }
            }
        }
    }

    /**
     * Resolves the expressive accent [androidx.glance.unit.ColorProvider] for the hero Bitcoin
     * icon in [ShapePriceWidget]: Material You Dynamic `primary` in Dynamic mode, and iconic
     * Bitcoin Orange in Solid mode.
     */
    @Composable
    fun shapeHeroAccentColorProvider(
        colorStyle: WidgetColorStyle,
        widgetTheme: WidgetTheme
    ): androidx.glance.unit.ColorProvider {
        return when (colorStyle) {
            WidgetColorStyle.DYNAMIC -> GlanceTheme.colors.primary
            WidgetColorStyle.SOLID -> when (widgetTheme) {
                WidgetTheme.LIGHT -> bitcoinOrangeLightProvider
                WidgetTheme.DARK -> bitcoinOrangeDarkProvider
                WidgetTheme.SYSTEM -> bitcoinOrangeSystemProvider
            }
        }
    }
}