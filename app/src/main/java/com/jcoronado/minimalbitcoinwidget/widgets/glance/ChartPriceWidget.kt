package com.jcoronado.minimalbitcoinwidget.widgets.glance

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.CircularProgressIndicator
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.preference.PreferenceManager
import com.jcoronado.minimalbitcoinwidget.MainActivity
import com.jcoronado.minimalbitcoinwidget.R
import com.jcoronado.minimalbitcoinwidget.classes.AppConstants
import com.jcoronado.minimalbitcoinwidget.classes.Prefs
import com.jcoronado.minimalbitcoinwidget.classes.WidgetPriceSize
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTimeframe
import com.jcoronado.minimalbitcoinwidget.data.PriceRepository
import com.jcoronado.minimalbitcoinwidget.ui.components.PLACEHOLDER_SPARKLINE_PRICES
import com.jcoronado.minimalbitcoinwidget.utils.FormatUtils
import com.jcoronado.minimalbitcoinwidget.utils.TimeInterval

/**
 * Material 3 Expressive Glance Widget displaying Bitcoin price, change metrics,
 * and an edge-to-edge off-screen rendered price chart (sparkline) across responsive sizes.
 */
class ChartPriceWidget : GlanceAppWidget() {

    companion object {
        val COMPACT = DpSize(140.dp, 60.dp)
        val WIDE_SLIM = DpSize(260.dp, 60.dp)
        val MEDIUM = DpSize(180.dp, 184.dp)
        val LARGE = DpSize(260.dp, 184.dp)
    }

    override val sizeMode = SizeMode.Exact

    override val previewSizeMode = SizeMode.Single

    override val stateDefinition = PriceWidgetStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val state = currentState<PriceWidgetState>()
            val size = LocalSize.current
            WidgetContent(state, size)
        }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        super.onDelete(context, glanceId)
        try {
            val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
            PriceWidgetStateDefinition.evictForAppWidgetId(appWidgetId)
        } catch (_: Exception) {
            // Ignore if glanceId is no longer mapped
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val repository = PriceRepository(context)
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val selectedInterval = prefs.getInt(Prefs.SELECTED_CHANGE_PERCENTAGE, AppConstants.CHANGE_PERCENTAGE_DEFAULT)
        val interval = TimeInterval.fromValue(selectedInterval)

        val previewState: PriceWidgetState.Available = when {
            repository.isMockUiEnabled() -> {
                val mockData = repository.getMockPriceData()
                PriceWidgetState.Available(
                    price = mockData.currentPrice,
                    changePercentage = mockData.getPercentageForInterval(selectedInterval),
                    intervalLabelResId = interval.labelResId,
                    currency = repository.getMockCurrency(),
                    sparklinePrices = mockData.getSparklineForInterval(selectedInterval)
                )
            }
            else -> {
                val cachedData = repository.getCachedPriceData()
                if (cachedData != null) {
                    PriceWidgetState.Available(
                        price = cachedData.currentPrice,
                        changePercentage = cachedData.getPercentageForInterval(selectedInterval),
                        intervalLabelResId = interval.labelResId,
                        currency = repository.getSelectedCurrency(),
                        sparklinePrices = cachedData.getSparklineForInterval(selectedInterval)
                    )
                } else {
                    PriceWidgetState.Available(
                        price = AppConstants.PREVIEW_PLACEHOLDER_PRICE,
                        changePercentage = AppConstants.PREVIEW_PLACEHOLDER_PERCENT_CHANGE,
                        intervalLabelResId = interval.labelResId,
                        currency = repository.getSelectedCurrency(),
                        sparklinePrices = PLACEHOLDER_SPARKLINE_PRICES
                    )
                }
            }
        }

        provideContent {
            WidgetContent(previewState, MEDIUM)
        }
    }

    @SuppressLint("DiscouragedApi")
    @Composable
    private fun WidgetContent(state: PriceWidgetState, size: DpSize) {
        val context = LocalContext.current

        val style = state.styleConfig()
        val widgetFont = style.font
        val typeface = WidgetBitmapUtils.getTypeface(context, widgetFont)

        val colorStyle = style.colorStyle
        val widgetTheme = style.theme
        val transparentBackground = style.transparentBackground
        val transparentTextColor = style.transparentTextColor

        val colorProviders = GlanceColorScheme.colorsFor(
            context = context,
            colorStyle = colorStyle,
            widgetTheme = widgetTheme,
            transparentBackground = transparentBackground,
            transparentTextColor = transparentTextColor
        )

        GlanceTheme(colors = colorProviders) {
            val systemCornerRadiusDefined = LocalContext.current.resources
                .getIdentifier("system_app_widget_background_radius", "dimen", "android") != 0

            var backgroundModifier = GlanceModifier.fillMaxSize()
            backgroundModifier = GlanceColorScheme.applyBackground(
                modifier = backgroundModifier,
                colorStyle = colorStyle,
                widgetTheme = widgetTheme,
                transparentBackground = transparentBackground,
                systemCornerRadiusDefined = systemCornerRadiusDefined
            )

            backgroundModifier = if (Build.VERSION.SDK_INT >= 31 && systemCornerRadiusDefined) {
                backgroundModifier
                    .appWidgetBackground()
                    .cornerRadius(android.R.dimen.system_app_widget_background_radius)
            } else {
                backgroundModifier.appWidgetBackground()
            }

            Box(
                modifier = backgroundModifier
                    .clickable(actionStartActivity(Intent(context, MainActivity::class.java)))
            ) {
                when (state) {
                    is PriceWidgetState.Available -> {
                        ResponsiveAvailableUI(
                            state = state,
                            size = size,
                            typeface = typeface
                        )
                    }
                    is PriceWidgetState.Error -> {
                        if (state.lastValidState != null) {
                            ResponsiveAvailableUI(
                                state = state.lastValidState,
                                size = size,
                                typeface = typeface,
                                error = true
                            )
                        } else {
                            ErrorUI(state, typeface)
                        }
                    }
                    is PriceWidgetState.Loading -> {
                        Box(
                            modifier = GlanceModifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ResponsiveAvailableUI(
        state: PriceWidgetState.Available,
        size: DpSize,
        typeface: Typeface?,
        error: Boolean = false
    ) {
        when (WidgetLayoutSpec.resolveChartLayoutMode(size.width, size.height)) {
            ChartLayoutMode.LARGE -> LargeLayout(state, size, typeface, error)
            ChartLayoutMode.MEDIUM -> MediumLayout(state, size, typeface, error)
            ChartLayoutMode.WIDE_SLIM -> WideSlimLayout(state, size, typeface, error)
            ChartLayoutMode.COMPACT -> CompactLayout(state, size, typeface, error)
        }
    }

    /**
     * Compact (2x1) layout: Top metrics with edge-to-edge sparkline below,
     * or centered price info when chart data is unavailable.
     */
    @Composable
    private fun CompactLayout(
        state: PriceWidgetState.Available,
        size: DpSize,
        typeface: Typeface?,
        error: Boolean
    ) {
        val isUnavailable = state.sparklinePrices.size < 2

        if (isUnavailable) {
            Column(
                modifier = GlanceModifier.fillMaxSize().padding(
                    horizontal = WidgetLayoutSpec.Compact.unavailableHorizontalPadding,
                    vertical = WidgetLayoutSpec.Compact.unavailableVerticalPadding
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(GlanceModifier.defaultWeight())
                Header(state.currency, state.intervalLabelResId, state.styleConfig().timeframe, typeface)
                Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.Compact.unavailableGap))
                PriceValue(state, typeface, scaleFactor = WidgetLayoutSpec.Compact.priceScaleFactor)
                Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.Compact.unavailableGap))
                PriceChange(state.changePercentage, error, typeface)
                Spacer(GlanceModifier.defaultWeight())
            }
        } else {
            Column(
                modifier = GlanceModifier.fillMaxSize()
            ) {
                Column(
                    modifier = GlanceModifier.fillMaxWidth().padding(
                        start = WidgetLayoutSpec.Compact.headerHorizontalPadding,
                        end = WidgetLayoutSpec.Compact.headerHorizontalPadding,
                        top = WidgetLayoutSpec.Compact.headerTopPadding
                    )
                ) {
                    Header(state.currency, state.intervalLabelResId, state.styleConfig().timeframe, typeface)
                    Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.Compact.metricGap))
                    PriceValue(state, typeface, scaleFactor = WidgetLayoutSpec.Compact.priceScaleFactor)
                    Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.Compact.metricGap))
                    PriceChange(state.changePercentage, error, typeface)
                }
                Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.Compact.metricGap))

                ChartImage(
                    prices = state.sparklinePrices,
                    isPositive = state.changePercentage >= 0,
                    widthDp = size.width,
                    heightDp = (size.height - WidgetLayoutSpec.Compact.chartReservedHeaderHeight)
                        .coerceAtLeast(WidgetLayoutSpec.Compact.chartMinHeight),
                    includeGradient = false,
                    strokeWidthDp = WidgetLayoutSpec.Compact.strokeWidthDp,
                    modifier = GlanceModifier.defaultWeight().fillMaxWidth()
                )
            }
        }
    }

    /**
     * Wide-Slim (4x1 / 3x1) layout: Left metrics + Right wide sparkline bleeding to edge,
     * or a balanced two-column ticker when chart data is unavailable.
     */
    @Composable
    private fun WideSlimLayout(
        state: PriceWidgetState.Available,
        size: DpSize,
        typeface: Typeface?,
        error: Boolean
    ) {
        val isUnavailable = state.sparklinePrices.size < 2

        if (isUnavailable) {
            Row(
                modifier = GlanceModifier.fillMaxSize().padding(
                    horizontal = WidgetLayoutSpec.WideSlim.unavailableHorizontalPadding,
                    vertical = WidgetLayoutSpec.WideSlim.unavailableVerticalPadding
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Header(state.currency, state.intervalLabelResId, state.styleConfig().timeframe, typeface)
                    Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.WideSlim.unavailableGap))
                    PriceChange(state.changePercentage, error, typeface)
                }
                PriceValue(state, typeface, scaleFactor = WidgetLayoutSpec.WideSlim.unavailablePriceScaleFactor)
            }
        } else {
            val chartWidth = size.width * WidgetLayoutSpec.WideSlim.chartWidthFraction
            Row(
                modifier = GlanceModifier.fillMaxSize().padding(
                    start = WidgetLayoutSpec.WideSlim.startPadding,
                    top = WidgetLayoutSpec.WideSlim.verticalPadding,
                    bottom = WidgetLayoutSpec.WideSlim.verticalPadding
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Header(state.currency, state.intervalLabelResId, state.styleConfig().timeframe, typeface)
                    Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.WideSlim.metricGap))
                    PriceValue(state, typeface, scaleFactor = WidgetLayoutSpec.WideSlim.priceScaleFactor)
                    Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.WideSlim.metricGap))
                    PriceChange(state.changePercentage, error, typeface)
                }

                ChartImage(
                    prices = state.sparklinePrices,
                    isPositive = state.changePercentage >= 0,
                    widthDp = chartWidth,
                    heightDp = size.height,
                    includeGradient = false,
                    strokeWidthDp = WidgetLayoutSpec.WideSlim.strokeWidthDp,
                    modifier = GlanceModifier.width(chartWidth).height(size.height)
                )
            }
        }
    }

    /**
     * Medium (2x2) layout: Stacked header, bold price, change pill, and edge-to-edge sparkline below,
     * or centered, well-proportioned price info when chart data is unavailable.
     */
    @Composable
    private fun MediumLayout(
        state: PriceWidgetState.Available,
        size: DpSize,
        typeface: Typeface?,
        error: Boolean
    ) {
        val isUnavailable = state.sparklinePrices.size < 2

        if (isUnavailable) {
            Column(
                modifier = GlanceModifier.fillMaxSize().padding(
                    horizontal = WidgetLayoutSpec.Medium.unavailableHorizontalPadding,
                    vertical = WidgetLayoutSpec.Medium.unavailableVerticalPadding
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(GlanceModifier.defaultWeight())
                Header(state.currency, state.intervalLabelResId, state.styleConfig().timeframe, typeface)
                Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.Medium.unavailableGap))
                PriceValue(state, typeface, scaleFactor = WidgetLayoutSpec.Medium.priceScaleFactor)
                Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.Medium.unavailableGap))
                PriceChange(state.changePercentage, error, typeface)
                Spacer(GlanceModifier.defaultWeight())
            }
        } else {
            Column(
                modifier = GlanceModifier.fillMaxSize()
            ) {
                Column(
                    modifier = GlanceModifier.fillMaxWidth().padding(
                        start = WidgetLayoutSpec.Medium.headerHorizontalPadding,
                        end = WidgetLayoutSpec.Medium.headerHorizontalPadding,
                        top = WidgetLayoutSpec.Medium.headerTopPadding
                    )
                ) {
                    Header(state.currency, state.intervalLabelResId, state.styleConfig().timeframe, typeface)
                    Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.Medium.metricGap))
                    PriceValue(state, typeface, scaleFactor = WidgetLayoutSpec.Medium.priceScaleFactor)
                    Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.Medium.metricGap))
                    PriceChange(state.changePercentage, error, typeface)
                }

                Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.Medium.metricGap))

                ChartImage(
                    prices = state.sparklinePrices,
                    isPositive = state.changePercentage >= 0,
                    widthDp = size.width,
                    heightDp = (size.height - WidgetLayoutSpec.Medium.chartReservedHeaderHeight)
                        .coerceAtLeast(WidgetLayoutSpec.Medium.chartMinHeight),
                    includeGradient = false,
                    strokeWidthDp = WidgetLayoutSpec.Medium.strokeWidthDp,
                    modifier = GlanceModifier.defaultWeight().fillMaxWidth()
                )
            }
        }
    }

    /**
     * Large (4x2) layout: Full dashboard with header & pill row, large price, and edge-to-edge sparkline,
     * or spacious header & pill row with prominent centered price when chart data is unavailable.
     */
    @Composable
    private fun LargeLayout(
        state: PriceWidgetState.Available,
        size: DpSize,
        typeface: Typeface?,
        error: Boolean
    ) {
        val isUnavailable = state.sparklinePrices.size < 2

        if (isUnavailable) {
            Column(
                modifier = GlanceModifier.fillMaxSize().padding(
                    horizontal = WidgetLayoutSpec.Large.unavailableHorizontalPadding,
                    vertical = WidgetLayoutSpec.Large.unavailableVerticalPadding
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Header(state.currency, state.intervalLabelResId, state.styleConfig().timeframe, typeface)
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    PriceChange(state.changePercentage, error, typeface)
                }
                Spacer(GlanceModifier.defaultWeight())
                PriceValue(state, typeface, scaleFactor = WidgetLayoutSpec.Large.unavailablePriceScaleFactor)
                Spacer(GlanceModifier.defaultWeight())
            }
        } else {
            Column(
                modifier = GlanceModifier.fillMaxSize()
            ) {
                Column(
                    modifier = GlanceModifier.fillMaxWidth().padding(
                        start = WidgetLayoutSpec.Large.headerHorizontalPadding,
                        end = WidgetLayoutSpec.Large.headerHorizontalPadding,
                        top = WidgetLayoutSpec.Large.headerTopPadding
                    )
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Header(state.currency, state.intervalLabelResId, state.styleConfig().timeframe, typeface)
                        Spacer(modifier = GlanceModifier.defaultWeight())
                        PriceChange(state.changePercentage, error, typeface)
                    }
                    Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.Large.metricGap))
                    PriceValue(state, typeface, scaleFactor = WidgetLayoutSpec.Large.priceScaleFactor)
                }

                Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.Large.metricGap))

                ChartImage(
                    prices = state.sparklinePrices,
                    isPositive = state.changePercentage >= 0,
                    widthDp = size.width,
                    heightDp = (size.height - WidgetLayoutSpec.Large.chartReservedHeaderHeight)
                        .coerceAtLeast(WidgetLayoutSpec.Large.chartMinHeight),
                    includeGradient = false,
                    strokeWidthDp = WidgetLayoutSpec.Large.strokeWidthDp,
                    modifier = GlanceModifier.defaultWeight().fillMaxWidth()
                )
            }
        }
    }

    @Composable
    private fun ChartImage(
        prices: List<Double>,
        isPositive: Boolean,
        widthDp: Dp,
        heightDp: Dp,
        includeGradient: Boolean = false,
        strokeWidthDp: Float = 2.6f,
        modifier: GlanceModifier = GlanceModifier.fillMaxWidth().height(heightDp)
    ) {
        val context = LocalContext.current
        val widthPx = ChartBitmapRenderer.dpToPx(context, widthDp.value).toInt().coerceAtLeast(10)
        val heightPx = ChartBitmapRenderer.dpToPx(context, heightDp.value).toInt().coerceAtLeast(10)

        val bitmap = ChartBitmapRenderer.createChartBitmap(
            context = context,
            prices = prices,
            strokeColor = Color.WHITE,
            widthPx = widthPx,
            heightPx = heightPx,
            fillStyle = if (includeGradient) ChartFillStyle.SUBTLE else ChartFillStyle.NONE,
            strokeWidthDp = strokeWidthDp,
            drawDashedBaseline = true,
            drawLiveDot = false,
            neonGlow = false
        )

        val trendColor = if (isPositive) GlanceTheme.colors.primary else GlanceTheme.colors.error
        val colorFilter = ColorFilter.tint(trendColor)

        Image(
            provider = ImageProvider(bitmap),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = colorFilter,
            modifier = modifier
        )
    }

    @Composable
    private fun Header(
        currency: String,
        intervalLabel: Int,
        timeframe: WidgetTimeframe,
        typeface: Typeface?
    ) {
        val context = LocalContext.current
        val resolvedIntervalLabel = if (
            intervalLabel == R.string.interval_24h ||
            intervalLabel == R.string.interval_7d ||
            intervalLabel == R.string.interval_30d
        ) {
            intervalLabel
        } else {
            val prefs = PreferenceManager.getDefaultSharedPreferences(context)
            val globalInterval = prefs.getInt(Prefs.SELECTED_CHANGE_PERCENTAGE, AppConstants.CHANGE_PERCENTAGE_DEFAULT)
            val effectiveInterval = timeframe.resolveInterval(globalInterval)
            TimeInterval.fromValue(effectiveInterval).labelResId
        }
        val headerText = "/ ${currency.uppercase()} ・ ${context.getString(resolvedIntervalLabel)}"
        val fontSize = WidgetBitmapUtils.getWidgetSecondaryFontSize()

        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                provider = ImageProvider(R.drawable.rounded_currency_bitcoin_24),
                contentDescription = context.getString(R.string.bitcoin_icon_description),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.secondary),
                modifier = GlanceModifier.size(WidgetLayoutSpec.headerIconSize)
            )
            Spacer(modifier = GlanceModifier.width(WidgetLayoutSpec.headerIconSpacing))
            if (typeface != null) {
                val headerBitmap = WidgetBitmapUtils.createTextBitmap(
                    context = context,
                    text = headerText,
                    fontSizeSp = fontSize,
                    typeface = typeface
                )
                Image(
                    provider = ImageProvider(headerBitmap),
                    contentDescription = headerText,
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.secondary)
                )
            } else {
                Text(
                    text = headerText,
                    style = TextStyle(
                        color = GlanceTheme.colors.secondary,
                        fontSize = fontSize.sp
                    )
                )
            }
        }
    }

    @Composable
    private fun PriceValue(
        state: PriceWidgetState.Available,
        typeface: Typeface?,
        scaleFactor: Float = 1.0f
    ) {
        val context = LocalContext.current
        val priceData = FormatUtils.formatPriceSeparated(state.price, state.currency)
        val priceSize = WidgetPriceSize.fromKey(state.priceSizeKey)
        val (priceFontSize, symbolFontSize) = WidgetBitmapUtils.getWidgetPriceFontSize(
            priceData,
            priceSize.scaleFactor * scaleFactor
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (priceData.symbolAtStart) {
                RenderPriceText(context, priceData.symbol, symbolFontSize, typeface)
                Spacer(modifier = GlanceModifier.width(WidgetLayoutSpec.priceSymbolSpacing))
                RenderPriceText(context, priceData.price, priceFontSize, typeface)
            } else {
                RenderPriceText(context, priceData.price, priceFontSize, typeface)
                Spacer(modifier = GlanceModifier.width(WidgetLayoutSpec.priceSymbolSpacing))
                RenderPriceText(context, priceData.symbol, symbolFontSize, typeface)
            }
        }
    }

    @Composable
    private fun RenderPriceText(
        context: Context,
        text: String,
        fontSizeSp: Float,
        typeface: Typeface?
    ) {
        if (typeface != null) {
            val bitmap = WidgetBitmapUtils.createTextBitmap(
                context = context,
                text = text,
                fontSizeSp = fontSizeSp,
                typeface = typeface
            )
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = text,
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurface)
            )
        } else {
            Text(
                text = text,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = fontSizeSp.sp
                )
            )
        }
    }

    @SuppressLint("DefaultLocale")
    @Composable
    private fun PriceChange(changePercentage: Double, error: Boolean, typeface: Typeface?) {
        val context = LocalContext.current
        val isPreAndroid12 = Build.VERSION.SDK_INT < 31

        val (containerColor, contentColor) = if (changePercentage > 0) {
            Pair(GlanceTheme.colors.primaryContainer, GlanceTheme.colors.onPrimaryContainer)
        } else if (changePercentage < 0) {
            Pair(GlanceTheme.colors.errorContainer, GlanceTheme.colors.onErrorContainer)
        } else {
            Pair(GlanceTheme.colors.surfaceVariant, GlanceTheme.colors.onSurfaceVariant)
        }

        val (iconColor, textColor) = if (isPreAndroid12) {
            val color = if (changePercentage > 0) {
                GlanceTheme.colors.primary
            } else if (changePercentage < 0) {
                GlanceTheme.colors.error
            } else {
                GlanceTheme.colors.secondary
            }
            Pair(color, GlanceTheme.colors.secondary)
        } else {
            Pair(contentColor, contentColor)
        }

        val (iconRes, iconDesc) = if (changePercentage > 0) {
            Pair(
                R.drawable.rounded_trending_up_24,
                context.getString(R.string.trending_up_icon_description)
            )
        } else if (changePercentage < 0) {
            Pair(
                R.drawable.rounded_trending_down_24,
                context.getString(R.string.trending_down_icon_description)
            )
        } else {
            Pair(
                R.drawable.rounded_trending_flat_24,
                context.getString(R.string.trending_flat_icon_description)
            )
        }

        val formatPattern = "%.2f%%"
        val changeText = String.format(formatPattern, changePercentage)

        val boxModifier = if (isPreAndroid12) {
            GlanceModifier
        } else {
            GlanceModifier
                .background(containerColor)
                .cornerRadius(WidgetLayoutSpec.chartPillCornerRadius)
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
                Image(
                    provider = ImageProvider(iconRes),
                    contentDescription = iconDesc,
                    colorFilter = ColorFilter.tint(iconColor),
                    modifier = GlanceModifier.size(WidgetLayoutSpec.chartPillIconSize)
                        .padding(top = WidgetLayoutSpec.chartPillIconTopPadding)
                )
                Spacer(modifier = GlanceModifier.width(WidgetLayoutSpec.chartPillIconSpacing))
                if (typeface != null) {
                    val textBitmap = WidgetBitmapUtils.createTextBitmap(
                        context = context,
                        text = changeText,
                        fontSizeSp = WidgetLayoutSpec.chartPillFontSizeSp,
                        typeface = typeface
                    )
                    Image(
                        provider = ImageProvider(textBitmap),
                        contentDescription = changeText,
                        colorFilter = ColorFilter.tint(textColor)
                    )
                } else {
                    Text(
                        text = changeText,
                        style = TextStyle(
                            color = textColor,
                            fontSize = WidgetLayoutSpec.chartPillFontSizeSp.sp
                        )
                    )
                }
                if (error) {
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    Box(
                        modifier = GlanceModifier.size(3.dp).background(
                            GlanceTheme.colors.error
                        ).cornerRadius(32.dp),
                        content = {}
                    )
                }
            }
        }
    }

    @Composable
    private fun ErrorUI(state: PriceWidgetState.Error, typeface: Typeface?) {
        val context = LocalContext.current
        val errorLabel = "${context.getString(R.string.error)}:"
        val message = state.message

        Column(
            modifier = GlanceModifier.fillMaxSize().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (typeface != null) {
                val labelBitmap = WidgetBitmapUtils.createTextBitmap(
                    context = context,
                    text = errorLabel,
                    fontSizeSp = 12f,
                    typeface = typeface
                )
                val messageBitmap = WidgetBitmapUtils.createTextBitmap(
                    context = context,
                    text = message,
                    fontSizeSp = 12f,
                    typeface = typeface
                )
                Image(
                    provider = ImageProvider(labelBitmap),
                    contentDescription = errorLabel,
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.error)
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Image(
                    provider = ImageProvider(messageBitmap),
                    contentDescription = message,
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurface)
                )
            } else {
                Text(
                    text = errorLabel,
                    style = TextStyle(color = GlanceTheme.colors.error, fontSize = 12.sp)
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = message,
                    style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp)
                )
            }
        }
    }

    @Suppress("unused")
    @OptIn(ExperimentalGlancePreviewApi::class)
    @Preview(widthDp = 180, heightDp = 80)
    @Composable
    private fun PreviewCompact() {
        val state = PriceWidgetState.Available(
            price = 52849.10,
            changePercentage = 2.45,
            intervalLabelResId = R.string.interval_7d,
            currency = "USD",
            sparklinePrices = PLACEHOLDER_SPARKLINE_PRICES
        )
        WidgetContent(state, COMPACT)
    }

    @Suppress("unused")
    @OptIn(ExperimentalGlancePreviewApi::class)
    @Preview(widthDp = 280, heightDp = 80)
    @Composable
    private fun PreviewWideSlim() {
        val state = PriceWidgetState.Available(
            price = 95432.10,
            changePercentage = -1.82,
            intervalLabelResId = R.string.interval_7d,
            currency = "USD",
            sparklinePrices = PLACEHOLDER_SPARKLINE_PRICES
        )
        WidgetContent(state, WIDE_SLIM)
    }

    @Suppress("unused")
    @OptIn(ExperimentalGlancePreviewApi::class)
    @Preview(widthDp = 180, heightDp = 180)
    @Composable
    private fun PreviewMedium() {
        val state = PriceWidgetState.Available(
            price = 95432.10,
            changePercentage = 3.14,
            intervalLabelResId = R.string.interval_24h,
            currency = "USD",
            sparklinePrices = PLACEHOLDER_SPARKLINE_PRICES
        )
        WidgetContent(state, MEDIUM)
    }

    @Suppress("unused")
    @OptIn(ExperimentalGlancePreviewApi::class)
    @Preview(widthDp = 300, heightDp = 180)
    @Composable
    private fun PreviewLarge() {
        val state = PriceWidgetState.Available(
            price = 95432.10,
            changePercentage = 2.45,
            intervalLabelResId = R.string.interval_7d,
            currency = "USD",
            sparklinePrices = PLACEHOLDER_SPARKLINE_PRICES
        )
        WidgetContent(state, LARGE)
    }

    @Suppress("unused")
    @OptIn(ExperimentalGlancePreviewApi::class)
    @Preview(widthDp = 180, heightDp = 180)
    @Composable
    private fun PreviewMediumUnavailable30D() {
        val state = PriceWidgetState.Available(
            price = 95432.10,
            changePercentage = 5.21,
            intervalLabelResId = R.string.interval_30d,
            currency = "USD",
            sparklinePrices = emptyList()
        )
        WidgetContent(state, MEDIUM)
    }
}
