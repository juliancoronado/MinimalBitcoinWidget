package com.jcoronado.minimalbitcoinwidget.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.ContextThemeWrapper
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.jcoronado.minimalbitcoinwidget.R
import com.jcoronado.minimalbitcoinwidget.classes.WidgetColorStyle
import com.jcoronado.minimalbitcoinwidget.classes.WidgetFont
import com.jcoronado.minimalbitcoinwidget.classes.WidgetPriceSize
import com.jcoronado.minimalbitcoinwidget.classes.WidgetShape
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTheme
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTransparentTextColor
import com.jcoronado.minimalbitcoinwidget.screens.PreviewWidgetType
import com.jcoronado.minimalbitcoinwidget.ui.theme.darkScheme
import com.jcoronado.minimalbitcoinwidget.ui.theme.lightScheme
import com.jcoronado.minimalbitcoinwidget.utils.FormatUtils
import com.jcoronado.minimalbitcoinwidget.utils.FormattedPrice
import com.jcoronado.minimalbitcoinwidget.widgets.glance.ChartBitmapRenderer
import com.jcoronado.minimalbitcoinwidget.widgets.glance.ChartFillStyle
import com.jcoronado.minimalbitcoinwidget.widgets.glance.ChartLayoutMode
import com.jcoronado.minimalbitcoinwidget.widgets.glance.GlanceColorScheme
import com.jcoronado.minimalbitcoinwidget.widgets.glance.ShapeGeometryUtils
import com.jcoronado.minimalbitcoinwidget.widgets.glance.ShapeLayoutMode
import com.jcoronado.minimalbitcoinwidget.widgets.glance.WidgetBitmapUtils
import com.jcoronado.minimalbitcoinwidget.widgets.glance.WidgetLayoutSpec

private const val COLOR_ANIMATION_MS = 250

internal data class SystemWidgetTypography(
    val fontFamily: FontFamily = FontFamily.Default,
    val boldFontFamily: FontFamily = FontFamily.Default,
    val letterSpacingEm: Float = 0f,
    val fontFeatureSettings: String? = null
)

internal data class ResolvedWidgetTypography(
    val fontFamily: FontFamily,
    val boldFontFamily: FontFamily,
    val letterSpacingEm: Float,
    val fontFeatureSettings: String?,
    val includeFontPadding: Boolean
)

private val LocalSystemWidgetTypography = staticCompositionLocalOf { SystemWidgetTypography() }

/**
 * Probes an off-screen [TextView] inflated against a clean [android.R.style.Theme_DeviceDefault]
 * theme — matching the parent theme applied by Glance's `Glance.AppWidget.Theme` root layout — so
 * [WidgetFont.SYSTEM_DEFAULT] renders the device's real launcher/OEM widget typeface (e.g. Pixel's
 * Google Sans Text/Flex RRO, Samsung One UI / FlipFont, Accessibility Bold Text
 * `fontWeightAdjustment`, plus theme letter spacing and font feature settings) instead of Compose's
 * generic `sans-serif` (Roboto).
 */
internal fun resolveSystemWidgetTypography(context: Context): SystemWidgetTypography {
    return try {
        val cleanTheme = context.resources.newTheme().apply {
            applyStyle(android.R.style.Theme_DeviceDefault, true)
        }
        val themedContext = ContextThemeWrapper(context, cleanTheme)
        val probeTextView = TextView(themedContext)
        val baseTypeface = probeTextView.typeface
        val fontFamily = baseTypeface?.let { FontFamily(it) } ?: FontFamily.Default
        val boldFontFamily = baseTypeface?.let {
            FontFamily(android.graphics.Typeface.create(it, 700, false))
        } ?: FontFamily.Default
        val letterSpacingEm = probeTextView.letterSpacing.takeIf { it.isFinite() } ?: 0f
        val fontFeatureSettings = probeTextView.fontFeatureSettings?.takeIf { it.isNotEmpty() }
        SystemWidgetTypography(
            fontFamily = fontFamily,
            boldFontFamily = boldFontFamily,
            letterSpacingEm = letterSpacingEm,
            fontFeatureSettings = fontFeatureSettings
        )
    } catch (_: Throwable) {
        SystemWidgetTypography()
    }
}

internal fun resolveWidgetTypography(
    font: WidgetFont,
    systemTypography: SystemWidgetTypography
): ResolvedWidgetTypography {
    return when (font) {
        WidgetFont.APP_DEFAULT -> {
            val appFamily = font.getFontFamily()
            ResolvedWidgetTypography(
                fontFamily = appFamily,
                boldFontFamily = appFamily,
                letterSpacingEm = font.letterSpacingEm,
                fontFeatureSettings = null,
                includeFontPadding = false
            )
        }
        WidgetFont.SYSTEM_DEFAULT -> ResolvedWidgetTypography(
            fontFamily = font.getFontFamily(systemTypography.fontFamily),
            boldFontFamily = font.getFontFamily(systemTypography.boldFontFamily),
            letterSpacingEm = systemTypography.letterSpacingEm,
            fontFeatureSettings = systemTypography.fontFeatureSettings,
            includeFontPadding = true
        )
    }
}

@Composable
private fun rememberSystemWidgetTypography(): SystemWidgetTypography {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration) {
        resolveSystemWidgetTypography(context)
    }
}

private data class PreviewWidgetPalette(
    val widgetBackground: Color,
    val onSurface: Color,
    val secondary: Color,
    val primary: Color,
    val error: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color
)

/**
 * Native Jetpack Compose live preview mirroring [com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidget]
 * and [com.jcoronado.minimalbitcoinwidget.widgets.glance.ChartPriceWidget] with Material 3 Expressive motion:
 * - Price size changes spring spatially via [MaterialTheme.motionScheme.defaultSpatialSpec]
 * - Font changes morph text-only with a subtle spatial settle while background, icons, and chart stay anchored
 * - Color and theme changes morph directly via [animateColorAsState] in lockstep with the wallpaper backdrop
 */
@Composable
internal fun LiveWidgetPreview(
    widgetType: PreviewWidgetType,
    previewSize: DpSize,
    widgetShape: Shape,
    selectedFont: WidgetFont,
    selectedPriceSize: WidgetPriceSize,
    selectedColorStyle: WidgetColorStyle,
    selectedTheme: WidgetTheme,
    selectedTransparentBackground: Boolean = false,
    selectedTransparentTextColor: WidgetTransparentTextColor,
    selectedShape: WidgetShape = WidgetShape.DEFAULT,
    price: Double,
    percentageChange: Double,
    currency: String,
    @StringRes intervalLabelResId: Int,
    sparklinePrices: List<Double>,
    modifier: Modifier = Modifier
) {
    val effectiveTransparent = if (widgetType == PreviewWidgetType.SHAPE) false else selectedTransparentBackground
    val targetPalette = resolvePreviewPalette(
        colorStyle = selectedColorStyle,
        widgetTheme = selectedTheme,
        transparentBackground = effectiveTransparent,
        transparentTextColor = selectedTransparentTextColor
    )
    val palette = animatePreviewPalette(targetPalette)
    val effectiveSparkline = remember(sparklinePrices) {
        sparklinePrices.ifEmpty { PLACEHOLDER_SPARKLINE_PRICES }
    }

    val systemTypography = rememberSystemWidgetTypography()

    CompositionLocalProvider(LocalSystemWidgetTypography provides systemTypography) {
        if (widgetType == PreviewWidgetType.SHAPE) {
            val isDark = when (selectedTheme) {
                WidgetTheme.DARK -> true
                WidgetTheme.LIGHT -> false
                WidgetTheme.SYSTEM -> isSystemInDarkTheme()
            }
            val targetHeroAccent = when (selectedColorStyle) {
                WidgetColorStyle.DYNAMIC -> targetPalette.primary
                WidgetColorStyle.SOLID -> if (isDark) GlanceColorScheme.bitcoinOrangeDark else GlanceColorScheme.bitcoinOrangeLight
            }
            val heroAccentColor by animateColorAsState(
                targetValue = targetHeroAccent,
                animationSpec = tween(durationMillis = COLOR_ANIMATION_MS),
                label = "shapeHeroAccent"
            )
            ShapeWidgetLiveContent(
                size = previewSize,
                shape = selectedShape,
                price = price,
                changePercentage = percentageChange,
                currency = currency,
                intervalLabelResId = intervalLabelResId,
                font = selectedFont,
                priceSize = selectedPriceSize,
                palette = palette,
                heroAccentColor = heroAccentColor,
                modifier = modifier
            )
        } else {
            Box(
                modifier = modifier
                    .clip(widgetShape)
                    .background(palette.widgetBackground)
            ) {
                when (widgetType) {
                    PreviewWidgetType.PRICE -> {
                        PriceWidgetLiveContent(
                            price = price,
                            changePercentage = percentageChange,
                            currency = currency,
                            intervalLabelResId = intervalLabelResId,
                            font = selectedFont,
                            priceSize = selectedPriceSize,
                            palette = palette
                        )
                    }
                    PreviewWidgetType.CHART -> {
                        ChartWidgetLiveContent(
                            size = previewSize,
                            price = price,
                            changePercentage = percentageChange,
                            currency = currency,
                            intervalLabelResId = intervalLabelResId,
                            sparklinePrices = effectiveSparkline,
                            font = selectedFont,
                            priceSize = selectedPriceSize,
                            palette = palette
                        )
                    }
                    PreviewWidgetType.SHAPE -> Unit
                }
            }
        }
    }
}

@Composable
private fun resolvePreviewPalette(
    colorStyle: WidgetColorStyle,
    widgetTheme: WidgetTheme,
    transparentBackground: Boolean,
    transparentTextColor: WidgetTransparentTextColor
): PreviewWidgetPalette {
    val isSystemDark = isSystemInDarkTheme()
    val isDarkTheme = when (widgetTheme) {
        WidgetTheme.LIGHT -> false
        WidgetTheme.DARK -> true
        WidgetTheme.SYSTEM -> isSystemDark
    }
    val useLightElements = transparentTextColor == WidgetTransparentTextColor.LIGHT

    return when (colorStyle) {
        WidgetColorStyle.SOLID -> {
            val scheme = if (transparentBackground) {
                if (useLightElements) {
                    GlanceColorScheme.transparentSolidLightTextScheme
                } else {
                    GlanceColorScheme.transparentSolidDarkTextScheme
                }
            } else {
                if (isDarkTheme) GlanceColorScheme.solidDarkScheme else GlanceColorScheme.solidLightScheme
            }
            PreviewWidgetPalette(
                widgetBackground = when {
                    transparentBackground -> Color.Transparent
                    isDarkTheme -> Color.Black
                    else -> Color.White
                },
                onSurface = scheme.onSurface,
                secondary = scheme.secondary,
                primary = scheme.primary,
                error = scheme.error,
                primaryContainer = scheme.primaryContainer,
                onPrimaryContainer = scheme.onPrimaryContainer,
                errorContainer = scheme.errorContainer,
                onErrorContainer = scheme.onErrorContainer,
                surfaceVariant = scheme.surfaceVariant,
                onSurfaceVariant = scheme.onSurfaceVariant
            )
        }
        WidgetColorStyle.DYNAMIC -> dynamicPreviewPalette(
            isDark = if (transparentBackground) useLightElements else isDarkTheme,
            transparentBackground = transparentBackground,
            highContrastSecondary = transparentBackground
        )
    }
}

@Composable
private fun dynamicPreviewPalette(
    isDark: Boolean,
    transparentBackground: Boolean,
    highContrastSecondary: Boolean
): PreviewWidgetPalette {
    if (Build.VERSION.SDK_INT >= 31) {
        return if (isDark) {
            val onSurface = colorResource(R.color.widget_dynamic_dark_on_surface)
            PreviewWidgetPalette(
                widgetBackground = if (transparentBackground) Color.Transparent else colorResource(R.color.widget_dynamic_dark_widget_background),
                onSurface = onSurface,
                secondary = if (highContrastSecondary) onSurface else colorResource(R.color.widget_dynamic_dark_secondary),
                primary = colorResource(R.color.widget_dynamic_dark_primary),
                error = colorResource(R.color.widget_dynamic_dark_error),
                primaryContainer = colorResource(R.color.widget_dynamic_dark_primary_container),
                onPrimaryContainer = colorResource(R.color.widget_dynamic_dark_on_primary_container),
                errorContainer = colorResource(R.color.widget_dynamic_dark_error_container),
                onErrorContainer = colorResource(R.color.widget_dynamic_dark_on_error_container),
                surfaceVariant = colorResource(R.color.widget_dynamic_dark_surface_variant),
                onSurfaceVariant = colorResource(R.color.widget_dynamic_dark_on_surface_variant)
            )
        } else {
            val onSurface = colorResource(R.color.widget_dynamic_light_on_surface)
            PreviewWidgetPalette(
                widgetBackground = if (transparentBackground) Color.Transparent else colorResource(R.color.widget_dynamic_light_widget_background),
                onSurface = onSurface,
                secondary = if (highContrastSecondary) onSurface else colorResource(R.color.widget_dynamic_light_secondary),
                primary = colorResource(R.color.widget_dynamic_light_primary),
                error = colorResource(R.color.widget_dynamic_light_error),
                primaryContainer = colorResource(R.color.widget_dynamic_light_primary_container),
                onPrimaryContainer = colorResource(R.color.widget_dynamic_light_on_primary_container),
                errorContainer = colorResource(R.color.widget_dynamic_light_error_container),
                onErrorContainer = colorResource(R.color.widget_dynamic_light_on_error_container),
                surfaceVariant = colorResource(R.color.widget_dynamic_light_surface_variant),
                onSurfaceVariant = colorResource(R.color.widget_dynamic_light_on_surface_variant)
            )
        }
    }

    val scheme = if (isDark) darkScheme else lightScheme
    return PreviewWidgetPalette(
        widgetBackground = if (transparentBackground) {
            Color.Transparent
        } else {
            colorResource(
                if (isDark) R.color.widget_dynamic_dark_widget_background
                else R.color.widget_dynamic_light_widget_background
            )
        },
        onSurface = scheme.onSurface,
        secondary = if (highContrastSecondary) scheme.onSurface else scheme.secondary,
        primary = scheme.primary,
        error = scheme.error,
        primaryContainer = scheme.primaryContainer,
        onPrimaryContainer = scheme.onPrimaryContainer,
        errorContainer = scheme.errorContainer,
        onErrorContainer = scheme.onErrorContainer,
        surfaceVariant = scheme.surfaceVariant,
        onSurfaceVariant = scheme.onSurfaceVariant
    )
}

@Composable
private fun animatePreviewPalette(target: PreviewWidgetPalette): PreviewWidgetPalette {
    val spec = tween<Color>(durationMillis = COLOR_ANIMATION_MS)
    val widgetBackground by animateColorAsState(target.widgetBackground, spec, label = "widgetBg")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "widgetOnSurface")
    val secondary by animateColorAsState(target.secondary, spec, label = "widgetSecondary")
    val primary by animateColorAsState(target.primary, spec, label = "widgetPrimary")
    val error by animateColorAsState(target.error, spec, label = "widgetError")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "widgetPrimaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "widgetOnPrimaryContainer")
    val errorContainer by animateColorAsState(target.errorContainer, spec, label = "widgetErrorContainer")
    val onErrorContainer by animateColorAsState(target.onErrorContainer, spec, label = "widgetOnErrorContainer")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "widgetSurfaceVariant")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "widgetOnSurfaceVariant")

    return PreviewWidgetPalette(
        widgetBackground = widgetBackground,
        onSurface = onSurface,
        secondary = secondary,
        primary = primary,
        error = error,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant
    )
}

@Composable
private fun PriceWidgetLiveContent(
    price: Double,
    changePercentage: Double,
    currency: String,
    @StringRes intervalLabelResId: Int,
    font: WidgetFont,
    priceSize: WidgetPriceSize,
    palette: PreviewWidgetPalette
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = WidgetLayoutSpec.priceHorizontalPadding,
                vertical = WidgetLayoutSpec.priceVerticalPadding
            ),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PreviewHeader(
            currency = currency,
            intervalLabelResId = intervalLabelResId,
            font = font,
            color = palette.secondary
        )
        Spacer(modifier = Modifier.weight(1f))
        PreviewPriceValue(
            price = price,
            currency = currency,
            font = font,
            priceSize = priceSize,
            layoutScaleFactor = 1.0f,
            color = palette.onSurface
        )
        Spacer(modifier = Modifier.weight(1f))
        PreviewSimplePriceChange(
            changePercentage = changePercentage,
            font = font,
            palette = palette
        )
    }
}

@Composable
private fun ChartWidgetLiveContent(
    size: DpSize,
    price: Double,
    changePercentage: Double,
    currency: String,
    @StringRes intervalLabelResId: Int,
    sparklinePrices: List<Double>,
    font: WidgetFont,
    priceSize: WidgetPriceSize,
    palette: PreviewWidgetPalette
) {
    val isUnavailable = sparklinePrices.size < 2
    val width = size.width
    val height = size.height

    when (WidgetLayoutSpec.resolveChartLayoutMode(width, height)) {
        ChartLayoutMode.LARGE -> {
            if (isUnavailable) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = WidgetLayoutSpec.Large.unavailableHorizontalPadding,
                            vertical = WidgetLayoutSpec.Large.unavailableVerticalPadding
                        ),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PreviewHeader(currency, intervalLabelResId, font, palette.secondary)
                        Spacer(modifier = Modifier.weight(1f))
                        PreviewPillPriceChange(changePercentage, font, palette)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    PreviewPriceValue(
                        price,
                        currency,
                        font,
                        priceSize,
                        WidgetLayoutSpec.Large.unavailablePriceScaleFactor,
                        palette.onSurface
                    )
                    Spacer(modifier = Modifier.weight(1f))
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = WidgetLayoutSpec.Large.headerHorizontalPadding,
                                end = WidgetLayoutSpec.Large.headerHorizontalPadding,
                                top = WidgetLayoutSpec.Large.headerTopPadding
                            )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PreviewHeader(currency, intervalLabelResId, font, palette.secondary)
                            Spacer(modifier = Modifier.weight(1f))
                            PreviewPillPriceChange(changePercentage, font, palette)
                        }
                        Spacer(modifier = Modifier.height(WidgetLayoutSpec.Large.metricGap))
                        PreviewPriceValue(
                            price,
                            currency,
                            font,
                            priceSize,
                            WidgetLayoutSpec.Large.priceScaleFactor,
                            palette.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(WidgetLayoutSpec.Large.metricGap))
                    PreviewSparklineImage(
                        prices = sparklinePrices,
                        isPositive = changePercentage >= 0,
                        widthDp = width,
                        heightDp = (height - WidgetLayoutSpec.Large.chartReservedHeaderHeight)
                            .coerceAtLeast(WidgetLayoutSpec.Large.chartMinHeight),
                        strokeWidthDp = WidgetLayoutSpec.Large.strokeWidthDp,
                        palette = palette,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
        ChartLayoutMode.MEDIUM -> {
            if (isUnavailable) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = WidgetLayoutSpec.Medium.unavailableHorizontalPadding,
                            vertical = WidgetLayoutSpec.Medium.unavailableVerticalPadding
                        ),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    PreviewHeader(currency, intervalLabelResId, font, palette.secondary)
                    Spacer(modifier = Modifier.height(WidgetLayoutSpec.Medium.unavailableGap))
                    PreviewPriceValue(
                        price,
                        currency,
                        font,
                        priceSize,
                        WidgetLayoutSpec.Medium.priceScaleFactor,
                        palette.onSurface
                    )
                    Spacer(modifier = Modifier.height(WidgetLayoutSpec.Medium.unavailableGap))
                    PreviewPillPriceChange(changePercentage, font, palette)
                    Spacer(modifier = Modifier.weight(1f))
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = WidgetLayoutSpec.Medium.headerHorizontalPadding,
                                end = WidgetLayoutSpec.Medium.headerHorizontalPadding,
                                top = WidgetLayoutSpec.Medium.headerTopPadding
                            )
                    ) {
                        PreviewHeader(currency, intervalLabelResId, font, palette.secondary)
                        Spacer(modifier = Modifier.height(WidgetLayoutSpec.Medium.metricGap))
                        PreviewPriceValue(
                            price,
                            currency,
                            font,
                            priceSize,
                            WidgetLayoutSpec.Medium.priceScaleFactor,
                            palette.onSurface
                        )
                        Spacer(modifier = Modifier.height(WidgetLayoutSpec.Medium.metricGap))
                        PreviewPillPriceChange(changePercentage, font, palette)
                    }
                    Spacer(modifier = Modifier.height(WidgetLayoutSpec.Medium.metricGap))
                    PreviewSparklineImage(
                        prices = sparklinePrices,
                        isPositive = changePercentage >= 0,
                        widthDp = width,
                        heightDp = (height - WidgetLayoutSpec.Medium.chartReservedHeaderHeight)
                            .coerceAtLeast(WidgetLayoutSpec.Medium.chartMinHeight),
                        strokeWidthDp = WidgetLayoutSpec.Medium.strokeWidthDp,
                        palette = palette,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
        ChartLayoutMode.WIDE_SLIM -> {
            if (isUnavailable) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = WidgetLayoutSpec.WideSlim.unavailableHorizontalPadding,
                            vertical = WidgetLayoutSpec.WideSlim.unavailableVerticalPadding
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        PreviewHeader(currency, intervalLabelResId, font, palette.secondary)
                        Spacer(modifier = Modifier.height(WidgetLayoutSpec.WideSlim.unavailableGap))
                        PreviewPillPriceChange(changePercentage, font, palette)
                    }
                    PreviewPriceValue(
                        price,
                        currency,
                        font,
                        priceSize,
                        WidgetLayoutSpec.WideSlim.unavailablePriceScaleFactor,
                        palette.onSurface
                    )
                }
            } else {
                val chartWidth = width * WidgetLayoutSpec.WideSlim.chartWidthFraction
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = WidgetLayoutSpec.WideSlim.startPadding,
                            top = WidgetLayoutSpec.WideSlim.verticalPadding,
                            bottom = WidgetLayoutSpec.WideSlim.verticalPadding
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        PreviewHeader(currency, intervalLabelResId, font, palette.secondary)
                        Spacer(modifier = Modifier.height(WidgetLayoutSpec.WideSlim.metricGap))
                        PreviewPriceValue(
                            price,
                            currency,
                            font,
                            priceSize,
                            WidgetLayoutSpec.WideSlim.priceScaleFactor,
                            palette.onSurface
                        )
                        Spacer(modifier = Modifier.height(WidgetLayoutSpec.WideSlim.metricGap))
                        PreviewPillPriceChange(changePercentage, font, palette)
                    }
                    PreviewSparklineImage(
                        prices = sparklinePrices,
                        isPositive = changePercentage >= 0,
                        widthDp = chartWidth,
                        heightDp = height,
                        strokeWidthDp = WidgetLayoutSpec.WideSlim.strokeWidthDp,
                        palette = palette,
                        modifier = Modifier
                            .width(chartWidth)
                            .height(height)
                    )
                }
            }
        }
        ChartLayoutMode.COMPACT -> {
            if (isUnavailable) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = WidgetLayoutSpec.Compact.unavailableHorizontalPadding,
                            vertical = WidgetLayoutSpec.Compact.unavailableVerticalPadding
                        ),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    PreviewHeader(currency, intervalLabelResId, font, palette.secondary)
                    Spacer(modifier = Modifier.height(WidgetLayoutSpec.Compact.unavailableGap))
                    PreviewPriceValue(
                        price,
                        currency,
                        font,
                        priceSize,
                        WidgetLayoutSpec.Compact.priceScaleFactor,
                        palette.onSurface
                    )
                    Spacer(modifier = Modifier.height(WidgetLayoutSpec.Compact.unavailableGap))
                    PreviewPillPriceChange(changePercentage, font, palette)
                    Spacer(modifier = Modifier.weight(1f))
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = WidgetLayoutSpec.Compact.headerHorizontalPadding,
                                end = WidgetLayoutSpec.Compact.headerHorizontalPadding,
                                top = WidgetLayoutSpec.Compact.headerTopPadding
                            )
                    ) {
                        PreviewHeader(currency, intervalLabelResId, font, palette.secondary)
                        Spacer(modifier = Modifier.height(WidgetLayoutSpec.Compact.metricGap))
                        PreviewPriceValue(
                            price,
                            currency,
                            font,
                            priceSize,
                            WidgetLayoutSpec.Compact.priceScaleFactor,
                            palette.onSurface
                        )
                        Spacer(modifier = Modifier.height(WidgetLayoutSpec.Compact.metricGap))
                        PreviewPillPriceChange(changePercentage, font, palette)
                    }
                    Spacer(modifier = Modifier.height(WidgetLayoutSpec.Compact.metricGap))
                    PreviewSparklineImage(
                        prices = sparklinePrices,
                        isPositive = changePercentage >= 0,
                        widthDp = width,
                        heightDp = (height - WidgetLayoutSpec.Compact.chartReservedHeaderHeight)
                            .coerceAtLeast(WidgetLayoutSpec.Compact.chartMinHeight),
                        strokeWidthDp = WidgetLayoutSpec.Compact.strokeWidthDp,
                        palette = palette,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewHeader(
    currency: String,
    @StringRes intervalLabelResId: Int,
    font: WidgetFont,
    color: Color
) {
    val headerText = "/ ${currency.uppercase()} ・ ${stringResource(intervalLabelResId)}"
    val fontSizeSp = WidgetBitmapUtils.getWidgetSecondaryFontSize()

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(R.drawable.rounded_currency_bitcoin_24),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(WidgetLayoutSpec.headerIconSize)
        )
        Spacer(modifier = Modifier.width(WidgetLayoutSpec.headerIconSpacing))
        MorphingWidgetText(
            text = headerText,
            font = font,
            fontSizeSp = fontSizeSp,
            color = color
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PreviewPriceValue(
    price: Double,
    currency: String,
    font: WidgetFont,
    priceSize: WidgetPriceSize,
    layoutScaleFactor: Float,
    color: Color
) {
    val priceData = remember(price, currency) {
        FormatUtils.formatPriceSeparated(price, currency)
    }
    val (targetPriceSp, targetSymbolSp) = WidgetBitmapUtils.getWidgetPriceFontSize(
        priceData,
        priceSize.scaleFactor * layoutScaleFactor
    )

    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val animatedPriceSp by animateFloatAsState(
        targetValue = targetPriceSp,
        animationSpec = spatialSpec,
        label = "priceFontSizeSp"
    )
    val animatedSymbolSp by animateFloatAsState(
        targetValue = targetSymbolSp,
        animationSpec = spatialSpec,
        label = "symbolFontSizeSp"
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        if (priceData.symbolAtStart) {
            MorphingWidgetText(
                text = priceData.symbol,
                font = font,
                fontSizeSp = animatedSymbolSp,
                color = color
            )
            Spacer(modifier = Modifier.width(WidgetLayoutSpec.priceSymbolSpacing))
            MorphingWidgetText(
                text = priceData.price,
                font = font,
                fontSizeSp = animatedPriceSp,
                color = color
            )
        } else {
            MorphingWidgetText(
                text = priceData.price,
                font = font,
                fontSizeSp = animatedPriceSp,
                color = color
            )
            Spacer(modifier = Modifier.width(WidgetLayoutSpec.priceSymbolSpacing))
            MorphingWidgetText(
                text = priceData.symbol,
                font = font,
                fontSizeSp = animatedSymbolSp,
                color = color
            )
        }
    }
}

@SuppressLint("DefaultLocale")
@Composable
private fun PreviewSimplePriceChange(
    changePercentage: Double,
    font: WidgetFont,
    palette: PreviewWidgetPalette
) {
    val (iconRes, iconTint) = when {
        changePercentage > 0 -> R.drawable.rounded_trending_up_24 to palette.primary
        changePercentage < 0 -> R.drawable.rounded_trending_down_24 to palette.error
        else -> R.drawable.rounded_trending_flat_24 to palette.secondary
    }
    val changeText = String.format("%.2f%%", changePercentage)
    val fontSizeSp = WidgetBitmapUtils.getWidgetSecondaryFontSize()

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .size(WidgetLayoutSpec.priceChangeIconSize)
                .padding(top = WidgetLayoutSpec.priceChangeIconTopPadding)
        )
        Spacer(modifier = Modifier.width(WidgetLayoutSpec.priceChangeIconSpacing))
        MorphingWidgetText(
            text = changeText,
            font = font,
            fontSizeSp = fontSizeSp,
            color = palette.secondary
        )
    }
}

@SuppressLint("DefaultLocale")
@Composable
private fun PreviewPillPriceChange(
    changePercentage: Double,
    font: WidgetFont,
    palette: PreviewWidgetPalette
) {
    val isPreAndroid12 = Build.VERSION.SDK_INT < 31

    val (containerColor, contentColor) = when {
        changePercentage > 0 -> palette.primaryContainer to palette.onPrimaryContainer
        changePercentage < 0 -> palette.errorContainer to palette.onErrorContainer
        else -> palette.surfaceVariant to palette.onSurfaceVariant
    }

    val (iconColor, textColor) = if (isPreAndroid12) {
        val color = when {
            changePercentage > 0 -> palette.primary
            changePercentage < 0 -> palette.error
            else -> palette.secondary
        }
        color to palette.secondary
    } else {
        contentColor to contentColor
    }

    val iconRes = when {
        changePercentage > 0 -> R.drawable.rounded_trending_up_24
        changePercentage < 0 -> R.drawable.rounded_trending_down_24
        else -> R.drawable.rounded_trending_flat_24
    }
    val changeText = String.format("%.2f%%", changePercentage)

    val boxModifier = if (isPreAndroid12) {
        Modifier
    } else {
        Modifier
            .clip(RoundedCornerShape(WidgetLayoutSpec.chartPillCornerRadius))
            .background(containerColor)
            .padding(
                horizontal = WidgetLayoutSpec.chartPillHorizontalPadding,
                vertical = WidgetLayoutSpec.chartPillVerticalPadding
            )
    }

    Box(
        modifier = boxModifier,
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier
                    .size(WidgetLayoutSpec.chartPillIconSize)
                    .padding(top = WidgetLayoutSpec.chartPillIconTopPadding)
            )
            Spacer(modifier = Modifier.width(WidgetLayoutSpec.chartPillIconSpacing))
            MorphingWidgetText(
                text = changeText,
                font = font,
                fontSizeSp = WidgetLayoutSpec.chartPillFontSizeSp,
                color = textColor
            )
        }
    }
}

@Composable
private fun PreviewSparklineImage(
    prices: List<Double>,
    isPositive: Boolean,
    widthDp: Dp,
    heightDp: Dp,
    strokeWidthDp: Float,
    palette: PreviewWidgetPalette,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val widthPx = ChartBitmapRenderer.dpToPx(context, widthDp.value).toInt().coerceAtLeast(10)
    val heightPx = ChartBitmapRenderer.dpToPx(context, heightDp.value).toInt().coerceAtLeast(10)

    val imageBitmap = remember(prices, widthPx, heightPx, strokeWidthDp) {
        ChartBitmapRenderer.createChartBitmap(
            context = context,
            prices = prices,
            strokeColor = AndroidColor.WHITE,
            widthPx = widthPx,
            heightPx = heightPx,
            fillStyle = ChartFillStyle.NONE,
            strokeWidthDp = strokeWidthDp,
            drawDashedBaseline = true,
            drawLiveDot = false,
            neonGlow = false
        ).asImageBitmap()
    }

    val trendColor = if (isPositive) palette.primary else palette.error

    Image(
        bitmap = imageBitmap,
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        colorFilter = ColorFilter.tint(trendColor),
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MorphingWidgetText(
    text: String,
    font: WidgetFont,
    fontSizeSp: Float,
    color: Color,
    fontWeight: FontWeight? = null,
    modifier: Modifier = Modifier
) {
    val systemTypography = LocalSystemWidgetTypography.current
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    AnimatedContent(
        targetState = font,
        transitionSpec = {
            (fadeIn(effectsSpec) + scaleIn(
                initialScale = 0.96f,
                animationSpec = spatialSpec
            )) togetherWith fadeOut(effectsSpec)
        },
        contentAlignment = Alignment.Center,
        label = "fontMorph",
        modifier = modifier
    ) { activeFont ->
        val typography = resolveWidgetTypography(activeFont, systemTypography)
        val isBold = fontWeight != null && fontWeight >= FontWeight.SemiBold
        val resolvedFamily = if (isBold) typography.boldFontFamily else typography.fontFamily
        Text(
            text = text,
            color = color,
            fontSize = fontSizeSp.sp,
            fontFamily = resolvedFamily,
            fontWeight = fontWeight,
            letterSpacing = if (typography.letterSpacingEm != 0f) {
                typography.letterSpacingEm.em
            } else {
                TextUnit.Unspecified
            },
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFeatureSettings = typography.fontFeatureSettings,
                platformStyle = PlatformTextStyle(
                    includeFontPadding = typography.includeFontPadding
                )
            )
        )
    }
}

@SuppressLint("DiscouragedApi", "LocalContextResourcesRead")
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ShapeWidgetLiveContent(
    size: DpSize,
    shape: WidgetShape,
    price: Double,
    changePercentage: Double,
    currency: String,
    @StringRes intervalLabelResId: Int,
    font: WidgetFont,
    priceSize: WidgetPriceSize,
    palette: PreviewWidgetPalette,
    heroAccentColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val squareSide = minOf(size.width, size.height).coerceAtLeast(48.dp)
    val systemCornerRadiusDp = remember(context, density) {
        val systemRadiusId = context.resources.getIdentifier(
            "system_app_widget_background_radius", "dimen", "android"
        )
        if (Build.VERSION.SDK_INT >= 31 && systemRadiusId != 0) {
            with(density) { context.resources.getDimension(systemRadiusId).toDp() }
        } else {
            16.dp
        }
    }
    val squareCornerFraction = (systemCornerRadiusDp.value / squareSide.value).coerceIn(0.05f, 0.45f)

    val layoutMode = WidgetLayoutSpec.resolveShapeLayoutMode(size.width, size.height)
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val animatedScale by animateFloatAsState(
        targetValue = priceSize.scaleFactor,
        animationSpec = spatialSpec,
        label = "shapePriceScale"
    )
    val animatedInsetFraction by animateFloatAsState(
        targetValue = ShapeGeometryUtils.contentSafeInsetFraction(shape),
        animationSpec = spatialSpec,
        label = "shapeSafeInset"
    )
    val targetDiagonalOffset = if (shape == WidgetShape.DIAGONAL_PILL) {
        if (layoutMode == ShapeLayoutMode.MICRO) {
            WidgetLayoutSpec.ShapeMicro.diagonalPillOffset
        } else {
            WidgetLayoutSpec.ShapeStandard.diagonalPillOffset
        }
    } else {
        0.dp
    }
    val animatedDiagonalOffset by animateDpAsState(
        targetValue = targetDiagonalOffset,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "shapeDiagonalOffset"
    )

    var fromShape by remember { mutableStateOf(shape) }
    var toShape by remember { mutableStateOf(shape) }
    val morphProgress = remember { Animatable(1f) }
    val morphPath = remember { ComposePath() }

    val morphSpringSpec = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    LaunchedEffect(shape) {
        if (shape != toShape) {
            fromShape = toShape
            toShape = shape
            morphProgress.snapTo(0f)
            morphProgress.animateTo(
                targetValue = 1f,
                animationSpec = morphSpringSpec
            )
        }
    }

    val activeMorph = remember(fromShape, toShape, squareCornerFraction) {
        ShapeGeometryUtils.morphBetween(fromShape, toShape, squareCornerFraction)
    }
    val safeInsetDp = (squareSide.value * animatedInsetFraction).dp

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(squareSide)
                .drawBehind {
                    ShapeGeometryUtils.populateMorphPath(
                        path = morphPath,
                        morph = activeMorph,
                        progress = morphProgress.value,
                        width = this.size.width,
                        height = this.size.height
                    )
                    drawPath(
                        path = morphPath,
                        color = palette.widgetBackground
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(safeInsetDp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (layoutMode) {
                    ShapeLayoutMode.MICRO -> {
                        val compactPrice = remember(price, currency) {
                            FormatUtils.formatCompactPriceSeparated(price, currency)
                        }
                        val priceSp = WidgetLayoutSpec.ShapeMicro.priceFontSp * animatedScale
                        val symbolSp = WidgetLayoutSpec.ShapeMicro.symbolFontSp * animatedScale

                        Box(modifier = Modifier.offset(x = animatedDiagonalOffset / 2)) {
                            ShapePreviewHeroDuo(
                                changePercentage = changePercentage,
                                heroAccentColor = heroAccentColor,
                                palette = palette,
                                btcIconSize = WidgetLayoutSpec.ShapeMicro.iconSize,
                                trendIconSize = WidgetLayoutSpec.ShapeMicro.trendIconSize,
                                spacing = WidgetLayoutSpec.ShapeMicro.heroIconSpacing
                            )
                        }
                        Spacer(modifier = Modifier.height(WidgetLayoutSpec.ShapeMicro.verticalGap))
                        ShapePreviewPriceRow(
                            formattedPrice = compactPrice,
                            priceSp = priceSp,
                            symbolSp = symbolSp,
                            symbolSpacing = 1.dp,
                            font = font,
                            color = palette.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(WidgetLayoutSpec.ShapeMicro.verticalGap))
                        Box(modifier = Modifier.offset(x = -animatedDiagonalOffset / 2)) {
                            ShapePreviewMicroChange(
                                changePercentage = changePercentage,
                                font = font,
                                palette = palette
                            )
                        }
                    }
                    ShapeLayoutMode.STANDARD -> {
                        val displayPrice = remember(price, currency) {
                            val full = FormatUtils.formatPriceSeparated(price, currency)
                            if (full.price.length + full.symbol.length <= WidgetLayoutSpec.ShapeStandard.fullPriceMaxChars) {
                                full
                            } else {
                                FormatUtils.formatCompactPriceSeparated(price, currency)
                            }
                        }
                        val (priceSp, symbolSp) = WidgetBitmapUtils.getWidgetPriceFontSize(
                            formattedPrice = displayPrice,
                            scaleFactor = animatedScale * WidgetLayoutSpec.ShapeStandard.priceScaleFactor
                        )

                        Box(modifier = Modifier.offset(x = animatedDiagonalOffset / 2)) {
                            ShapePreviewHeroDuo(
                                changePercentage = changePercentage,
                                heroAccentColor = heroAccentColor,
                                palette = palette,
                                btcIconSize = WidgetLayoutSpec.ShapeStandard.heroIconSize,
                                trendIconSize = WidgetLayoutSpec.ShapeStandard.heroTrendIconSize,
                                spacing = WidgetLayoutSpec.ShapeStandard.heroIconSpacing
                            )
                        }
                        Spacer(modifier = Modifier.height(WidgetLayoutSpec.ShapeStandard.verticalGap))
                        ShapePreviewPriceRow(
                            formattedPrice = displayPrice,
                            priceSp = priceSp,
                            symbolSp = symbolSp,
                            symbolSpacing = WidgetLayoutSpec.priceSymbolSpacing,
                            font = font,
                            color = palette.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(WidgetLayoutSpec.ShapeStandard.verticalGap))
                        Box(modifier = Modifier.offset(x = -animatedDiagonalOffset / 2)) {
                            ShapePreviewStandardChangePill(
                                intervalLabelResId = intervalLabelResId,
                                changePercentage = changePercentage,
                                font = font,
                                palette = palette
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShapePreviewPriceRow(
    formattedPrice: FormattedPrice,
    priceSp: Float,
    symbolSp: Float,
    symbolSpacing: Dp,
    font: WidgetFont,
    color: Color,
    fontWeight: FontWeight? = null
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (formattedPrice.symbolAtStart) {
            MorphingWidgetText(text = formattedPrice.symbol, font = font, fontSizeSp = symbolSp, color = color, fontWeight = fontWeight)
            Spacer(modifier = Modifier.width(symbolSpacing))
            MorphingWidgetText(text = formattedPrice.price, font = font, fontSizeSp = priceSp, color = color, fontWeight = fontWeight)
        } else {
            MorphingWidgetText(text = formattedPrice.price, font = font, fontSizeSp = priceSp, color = color, fontWeight = fontWeight)
            Spacer(modifier = Modifier.width(symbolSpacing))
            MorphingWidgetText(text = formattedPrice.symbol, font = font, fontSizeSp = symbolSp, color = color, fontWeight = fontWeight)
        }
    }
}

@Composable
private fun ShapePreviewHeroDuo(
    changePercentage: Double,
    heroAccentColor: Color,
    palette: PreviewWidgetPalette,
    btcIconSize: Dp,
    trendIconSize: Dp,
    spacing: Dp
) {
    val (trendIconRes, trendColor) = when {
        changePercentage > 0 -> Pair(R.drawable.rounded_trending_up_24, palette.primary)
        changePercentage < 0 -> Pair(R.drawable.rounded_trending_down_24, palette.error)
        else -> Pair(R.drawable.rounded_trending_flat_24, palette.secondary)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(R.drawable.rounded_currency_bitcoin_24),
            contentDescription = null,
            tint = heroAccentColor,
            modifier = Modifier.size(btcIconSize)
        )
        Spacer(modifier = Modifier.width(spacing))
        Icon(
            painter = painterResource(trendIconRes),
            contentDescription = null,
            tint = trendColor,
            modifier = Modifier.size(trendIconSize)
        )
    }
}

@Composable
private fun ShapePreviewMicroChange(
    changePercentage: Double,
    font: WidgetFont,
    palette: PreviewWidgetPalette
) {
    val trendColor = when {
        changePercentage > 0 -> palette.primary
        changePercentage < 0 -> palette.error
        else -> palette.secondary
    }
    val changeText = remember(changePercentage) {
        FormatUtils.formatCompactChange(changePercentage)
    }
    MorphingWidgetText(
        text = changeText,
        font = font,
        fontSizeSp = WidgetLayoutSpec.ShapeMicro.changeFontSp,
        color = trendColor
    )
}

@Composable
private fun ShapePreviewStandardChangePill(
    @StringRes intervalLabelResId: Int,
    changePercentage: Double,
    font: WidgetFont,
    palette: PreviewWidgetPalette
) {
    val (contentColor, containerColor) = when {
        changePercentage > 0 -> Pair(
            palette.onPrimaryContainer,
            palette.primaryContainer
        )
        changePercentage < 0 -> Pair(
            palette.onErrorContainer,
            palette.errorContainer
        )
        else -> Pair(
            palette.onSurfaceVariant,
            palette.surfaceVariant
        )
    }
    val intervalText = stringResource(intervalLabelResId)
    val pillText = "$intervalText · ${FormatUtils.formatCompactChange(changePercentage)}"

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(WidgetLayoutSpec.ShapeStandard.pillCornerRadius))
            .background(containerColor)
            .padding(
                horizontal = WidgetLayoutSpec.ShapeStandard.pillHorizontalPadding,
                vertical = WidgetLayoutSpec.ShapeStandard.pillVerticalPadding
            ),
        contentAlignment = Alignment.Center
    ) {
        MorphingWidgetText(
            text = pillText,
            font = font,
            fontSizeSp = WidgetLayoutSpec.ShapeStandard.pillFontSizeSp,
            color = contentColor
        )
    }
}
