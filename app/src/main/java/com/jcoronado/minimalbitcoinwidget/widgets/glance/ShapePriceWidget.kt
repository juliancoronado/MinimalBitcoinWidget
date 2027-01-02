package com.jcoronado.minimalbitcoinwidget.widgets.glance

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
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
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.preference.PreferenceManager
import com.jcoronado.minimalbitcoinwidget.MainActivity
import com.jcoronado.minimalbitcoinwidget.R
import com.jcoronado.minimalbitcoinwidget.classes.AppConstants
import com.jcoronado.minimalbitcoinwidget.classes.Prefs
import com.jcoronado.minimalbitcoinwidget.classes.WidgetPriceSize
import com.jcoronado.minimalbitcoinwidget.classes.WidgetShape
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTimeframe
import com.jcoronado.minimalbitcoinwidget.data.PriceRepository
import com.jcoronado.minimalbitcoinwidget.utils.FormatUtils
import com.jcoronado.minimalbitcoinwidget.utils.FormattedPrice
import com.jcoronado.minimalbitcoinwidget.utils.TimeInterval
import kotlin.math.roundToInt

/**
 * Material 3 Expressive Shape Glance Widget displaying Bitcoin price inside clean, filled
 * square expressive shapes (Circle, Rounded Square, Diagonal Pill, 4-Point Cookie) across
 * 1×1 ([ShapeLayoutMode.MICRO]) and 2×2 ([ShapeLayoutMode.STANDARD]) sizes.
 */
class ShapePriceWidget : GlanceAppWidget() {

    companion object {
        val MICRO = DpSize(72.dp, 72.dp)
        val STANDARD = DpSize(160.dp, 160.dp)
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
                    shapeKey = WidgetShape.DEFAULT.key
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
                        shapeKey = WidgetShape.DEFAULT.key
                    )
                } else {
                    PriceWidgetState.Available(
                        price = AppConstants.PREVIEW_PLACEHOLDER_PRICE,
                        changePercentage = AppConstants.PREVIEW_PLACEHOLDER_PERCENT_CHANGE,
                        intervalLabelResId = interval.labelResId,
                        currency = repository.getSelectedCurrency(),
                        shapeKey = WidgetShape.DEFAULT.key
                    )
                }
            }
        }

        provideContent {
            WidgetContent(previewState, STANDARD)
        }
    }

    @SuppressLint("DiscouragedApi")
    @Composable
    private fun WidgetContent(state: PriceWidgetState, size: DpSize) {
        val context = LocalContext.current
        val style = state.styleConfig()
        val typeface = WidgetBitmapUtils.getTypeface(context, style.font)
        val boldTypeface = WidgetBitmapUtils.getTypeface(context, style.font, weight = 600)
        val shape = style.shape

        val colorProviders = GlanceColorScheme.colorsFor(
            context = context,
            colorStyle = style.colorStyle,
            widgetTheme = style.theme,
            transparentBackground = false
        )

        GlanceTheme(colors = colorProviders) {
            val layoutMode = WidgetLayoutSpec.resolveShapeLayoutMode(size.width, size.height)
            val heroAccentColor = GlanceColorScheme.shapeHeroAccentColorProvider(
                colorStyle = style.colorStyle,
                widgetTheme = style.theme
            )

            if (shape == WidgetShape.ROUNDED_SQUARE) {
                val systemCornerRadiusDefined = context.resources
                    .getIdentifier("system_app_widget_background_radius", "dimen", "android") != 0

                var backgroundModifier = GlanceModifier.fillMaxSize()
                backgroundModifier = GlanceColorScheme.applyBackground(
                    modifier = backgroundModifier,
                    colorStyle = style.colorStyle,
                    widgetTheme = style.theme,
                    transparentBackground = false,
                    systemCornerRadiusDefined = systemCornerRadiusDefined
                )
                backgroundModifier = if (Build.VERSION.SDK_INT >= 31 && systemCornerRadiusDefined) {
                    backgroundModifier
                        .appWidgetBackground()
                        .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                } else {
                    backgroundModifier.appWidgetBackground()
                }

                val squarePadding = if (layoutMode == ShapeLayoutMode.MICRO) 6.dp else 12.dp

                Box(
                    modifier = backgroundModifier
                        .clickable(actionStartActivity(Intent(context, MainActivity::class.java))),
                    contentAlignment = Alignment.Center
                ) {
                    ShapeStateContent(
                        state = state,
                        shape = shape,
                        layoutMode = layoutMode,
                        typeface = typeface,
                        boldTypeface = boldTypeface,
                        heroAccentColor = heroAccentColor,
                        padding = squarePadding
                    )
                }
            } else {
                val squareSideDp = minOf(size.width, size.height).coerceAtLeast(48.dp)
                val squareSidePx = ChartBitmapRenderer.dpToPx(context, squareSideDp.value).roundToInt()
                val maskBitmap = ShapeGeometryUtils.createShapeMaskBitmap(shape, squareSidePx)
                val shapeFillColor = GlanceColorScheme.shapeBackgroundColorProvider(
                    colorStyle = style.colorStyle,
                    widgetTheme = style.theme
                )
                val safeInsetDp: Dp = (squareSideDp.value * ShapeGeometryUtils.contentSafeInsetFraction(shape)).dp

                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = GlanceModifier
                            .size(squareSideDp)
                            .clickable(actionStartActivity(Intent(context, MainActivity::class.java))),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(maskBitmap),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            colorFilter = ColorFilter.tint(shapeFillColor),
                            modifier = GlanceModifier.fillMaxSize()
                        )

                        ShapeStateContent(
                            state = state,
                            shape = shape,
                            layoutMode = layoutMode,
                            typeface = typeface,
                            boldTypeface = boldTypeface,
                            heroAccentColor = heroAccentColor,
                            padding = safeInsetDp
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun ShapeStateContent(
        state: PriceWidgetState,
        shape: WidgetShape,
        layoutMode: ShapeLayoutMode,
        typeface: Typeface?,
        boldTypeface: Typeface?,
        heroAccentColor: androidx.glance.unit.ColorProvider,
        padding: Dp
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(padding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (state) {
                is PriceWidgetState.Available -> {
                    when (layoutMode) {
                        ShapeLayoutMode.MICRO -> MicroLayout(state, shape, typeface, boldTypeface, heroAccentColor, error = false)
                        ShapeLayoutMode.STANDARD -> StandardLayout(state, shape, typeface, boldTypeface, heroAccentColor, error = false)
                    }
                }
                is PriceWidgetState.Error -> {
                    if (state.lastValidState != null) {
                        when (layoutMode) {
                            ShapeLayoutMode.MICRO -> MicroLayout(state.lastValidState, shape, typeface, boldTypeface, heroAccentColor, error = true)
                            ShapeLayoutMode.STANDARD -> StandardLayout(state.lastValidState, shape, typeface, boldTypeface, heroAccentColor, error = true)
                        }
                    } else {
                        ErrorUI(state, layoutMode, typeface)
                    }
                }
                is PriceWidgetState.Loading -> {
                    CircularProgressIndicator()
                }
            }
        }
    }

    @Composable
    private fun MicroLayout(
        state: PriceWidgetState.Available,
        shape: WidgetShape,
        typeface: Typeface?,
        boldTypeface: Typeface?,
        heroAccentColor: androidx.glance.unit.ColorProvider,
        error: Boolean
    ) {
        val priceSize = WidgetPriceSize.fromKey(state.priceSizeKey)
        val compactPrice = FormatUtils.formatCompactPriceSeparated(state.price, state.currency)
        val priceSp = WidgetLayoutSpec.ShapeMicro.priceFontSp * priceSize.scaleFactor
        val symbolSp = WidgetLayoutSpec.ShapeMicro.symbolFontSp * priceSize.scaleFactor
        val diagonalOffset = if (shape == WidgetShape.DIAGONAL_PILL) {
            WidgetLayoutSpec.ShapeMicro.diagonalPillOffset
        } else {
            0.dp
        }

        Box(modifier = GlanceModifier.padding(start = diagonalOffset)) {
            HeroIconDuo(
                changePercentage = state.changePercentage,
                heroAccentColor = heroAccentColor,
                btcIconSize = WidgetLayoutSpec.ShapeMicro.iconSize,
                trendIconSize = WidgetLayoutSpec.ShapeMicro.trendIconSize,
                spacing = WidgetLayoutSpec.ShapeMicro.heroIconSpacing
            )
        }

        Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.ShapeMicro.verticalGap))

        PriceRow(
            formattedPrice = compactPrice,
            priceSp = priceSp,
            symbolSp = symbolSp,
            typeface = boldTypeface,
            bold = true,
            symbolSpacing = 1.dp
        )

        Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.ShapeMicro.verticalGap))

        Box(modifier = GlanceModifier.padding(end = diagonalOffset)) {
            MicroPriceChange(state.changePercentage, error, typeface)
        }
    }

    @Composable
    private fun StandardLayout(
        state: PriceWidgetState.Available,
        shape: WidgetShape,
        typeface: Typeface?,
        boldTypeface: Typeface?,
        heroAccentColor: androidx.glance.unit.ColorProvider,
        error: Boolean
    ) {
        val priceSize = WidgetPriceSize.fromKey(state.priceSizeKey)
        val fullPrice = FormatUtils.formatPriceSeparated(state.price, state.currency)
        val totalFullChars = fullPrice.price.length + fullPrice.symbol.length
        val displayPrice = if (totalFullChars <= WidgetLayoutSpec.ShapeStandard.fullPriceMaxChars) {
            fullPrice
        } else {
            FormatUtils.formatCompactPriceSeparated(state.price, state.currency)
        }
        val (priceSp, symbolSp) = WidgetBitmapUtils.getWidgetPriceFontSize(
            formattedPrice = displayPrice,
            scaleFactor = priceSize.scaleFactor * WidgetLayoutSpec.ShapeStandard.priceScaleFactor
        )
        val diagonalOffset = if (shape == WidgetShape.DIAGONAL_PILL) {
            WidgetLayoutSpec.ShapeStandard.diagonalPillOffset
        } else {
            0.dp
        }

        Box(modifier = GlanceModifier.padding(start = diagonalOffset)) {
            HeroIconDuo(
                changePercentage = state.changePercentage,
                heroAccentColor = heroAccentColor,
                btcIconSize = WidgetLayoutSpec.ShapeStandard.heroIconSize,
                trendIconSize = WidgetLayoutSpec.ShapeStandard.heroTrendIconSize,
                spacing = WidgetLayoutSpec.ShapeStandard.heroIconSpacing
            )
        }
        Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.ShapeStandard.verticalGap))
        PriceRow(
            formattedPrice = displayPrice,
            priceSp = priceSp,
            symbolSp = symbolSp,
            typeface = boldTypeface,
            bold = true,
            symbolSpacing = WidgetLayoutSpec.priceSymbolSpacing
        )
        Spacer(modifier = GlanceModifier.height(WidgetLayoutSpec.ShapeStandard.verticalGap))
        Box(modifier = GlanceModifier.padding(end = diagonalOffset)) {
            StandardChangePill(state.intervalLabelResId, state.styleConfig().timeframe, state.changePercentage, error, typeface)
        }
    }

    @Composable
    private fun HeroIconDuo(
        changePercentage: Double,
        heroAccentColor: androidx.glance.unit.ColorProvider,
        btcIconSize: Dp,
        trendIconSize: Dp,
        spacing: Dp
    ) {
        val context = LocalContext.current
        val (trendIconRes, trendColor, trendDesc) = when {
            changePercentage > 0 -> Triple(
                R.drawable.rounded_trending_up_24,
                GlanceTheme.colors.primary,
                context.getString(R.string.trending_up_icon_description)
            )
            changePercentage < 0 -> Triple(
                R.drawable.rounded_trending_down_24,
                GlanceTheme.colors.error,
                context.getString(R.string.trending_down_icon_description)
            )
            else -> Triple(
                R.drawable.rounded_trending_flat_24,
                GlanceTheme.colors.secondary,
                context.getString(R.string.trending_flat_icon_description)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                provider = ImageProvider(R.drawable.rounded_currency_bitcoin_24),
                contentDescription = context.getString(R.string.bitcoin_icon_description),
                colorFilter = ColorFilter.tint(heroAccentColor),
                modifier = GlanceModifier.size(btcIconSize)
            )
            Spacer(modifier = GlanceModifier.width(spacing))
            Image(
                provider = ImageProvider(trendIconRes),
                contentDescription = trendDesc,
                colorFilter = ColorFilter.tint(trendColor),
                modifier = GlanceModifier.size(trendIconSize)
            )
        }
    }

    @Composable
    private fun PriceRow(
        formattedPrice: FormattedPrice,
        priceSp: Float,
        symbolSp: Float,
        typeface: Typeface?,
        bold: Boolean = false,
        symbolSpacing: Dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (formattedPrice.symbolAtStart) {
                RenderedText(
                    text = formattedPrice.symbol,
                    fontSizeSp = symbolSp,
                    typeface = typeface,
                    colorProvider = GlanceTheme.colors.onSurface,
                    bold = bold
                )
                Spacer(modifier = GlanceModifier.width(symbolSpacing))
                RenderedText(
                    text = formattedPrice.price,
                    fontSizeSp = priceSp,
                    typeface = typeface,
                    colorProvider = GlanceTheme.colors.onSurface,
                    bold = bold
                )
            } else {
                RenderedText(
                    text = formattedPrice.price,
                    fontSizeSp = priceSp,
                    typeface = typeface,
                    colorProvider = GlanceTheme.colors.onSurface,
                    bold = bold
                )
                Spacer(modifier = GlanceModifier.width(symbolSpacing))
                RenderedText(
                    text = formattedPrice.symbol,
                    fontSizeSp = symbolSp,
                    typeface = typeface,
                    colorProvider = GlanceTheme.colors.onSurface,
                    bold = bold
                )
            }
        }
    }

    @Composable
    private fun MicroPriceChange(
        changePercentage: Double,
        error: Boolean,
        typeface: Typeface?
    ) {
        val trendColor = when {
            changePercentage > 0 -> GlanceTheme.colors.primary
            changePercentage < 0 -> GlanceTheme.colors.error
            else -> GlanceTheme.colors.secondary
        }

        val changeText = FormatUtils.formatCompactChange(changePercentage)

        Row(verticalAlignment = Alignment.CenterVertically) {
            RenderedText(
                text = changeText,
                fontSizeSp = WidgetLayoutSpec.ShapeMicro.changeFontSp,
                typeface = typeface,
                colorProvider = trendColor
            )
            if (error) {
                Spacer(modifier = GlanceModifier.width(2.dp))
                Box(
                    modifier = GlanceModifier
                        .size(3.dp)
                        .background(GlanceTheme.colors.error)
                        .cornerRadius(32.dp),
                    content = {}
                )
            }
        }
    }

    @Composable
    private fun StandardChangePill(
        intervalLabelResId: Int,
        timeframe: WidgetTimeframe,
        changePercentage: Double,
        error: Boolean,
        typeface: Typeface?
    ) {
        val context = LocalContext.current
        val resolvedIntervalLabel = if (
            intervalLabelResId == R.string.interval_24h ||
            intervalLabelResId == R.string.interval_7d ||
            intervalLabelResId == R.string.interval_30d
        ) {
            intervalLabelResId
        } else {
            val prefs = PreferenceManager.getDefaultSharedPreferences(context)
            val globalInterval = prefs.getInt(Prefs.SELECTED_CHANGE_PERCENTAGE, AppConstants.CHANGE_PERCENTAGE_DEFAULT)
            val effectiveInterval = timeframe.resolveInterval(globalInterval)
            TimeInterval.fromValue(effectiveInterval).labelResId
        }

        val (contentColor, bgColor) = when {
            changePercentage > 0 -> Pair(
                GlanceTheme.colors.onPrimaryContainer,
                GlanceTheme.colors.primaryContainer
            )
            changePercentage < 0 -> Pair(
                GlanceTheme.colors.onErrorContainer,
                GlanceTheme.colors.errorContainer
            )
            else -> Pair(
                GlanceTheme.colors.onSurfaceVariant,
                GlanceTheme.colors.surfaceVariant
            )
        }

        val pillText = "${context.getString(resolvedIntervalLabel)} · ${FormatUtils.formatCompactChange(changePercentage)}"

        Row(
            modifier = GlanceModifier
                .background(bgColor)
                .cornerRadius(WidgetLayoutSpec.ShapeStandard.pillCornerRadius)
                .padding(
                    horizontal = WidgetLayoutSpec.ShapeStandard.pillHorizontalPadding,
                    vertical = WidgetLayoutSpec.ShapeStandard.pillVerticalPadding
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RenderedText(
                text = pillText,
                fontSizeSp = WidgetLayoutSpec.ShapeStandard.pillFontSizeSp,
                typeface = typeface,
                colorProvider = contentColor
            )
            if (error) {
                Spacer(modifier = GlanceModifier.width(4.dp))
                Box(
                    modifier = GlanceModifier
                        .size(3.dp)
                        .background(GlanceTheme.colors.error)
                        .cornerRadius(32.dp),
                    content = {}
                )
            }
        }
    }

    @Composable
    private fun ErrorUI(
        state: PriceWidgetState.Error,
        layoutMode: ShapeLayoutMode,
        typeface: Typeface?
    ) {
        val context = LocalContext.current
        val errorLabel = context.getString(R.string.error)
        val fontSize = if (layoutMode == ShapeLayoutMode.MICRO) 10f else 12f
        RenderedText(
            text = errorLabel,
            fontSizeSp = fontSize,
            typeface = typeface,
            colorProvider = GlanceTheme.colors.error
        )
        if (layoutMode == ShapeLayoutMode.STANDARD) {
            Spacer(modifier = GlanceModifier.height(2.dp))
            RenderedText(
                text = state.message,
                fontSizeSp = 11f,
                typeface = typeface,
                colorProvider = GlanceTheme.colors.onSurface
            )
        }
    }

    @Composable
    private fun RenderedText(
        text: String,
        fontSizeSp: Float,
        typeface: Typeface?,
        colorProvider: androidx.glance.unit.ColorProvider,
        bold: Boolean = false
    ) {
        val context = LocalContext.current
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
                colorFilter = ColorFilter.tint(colorProvider)
            )
        } else {
            Text(
                text = text,
                style = TextStyle(
                    color = colorProvider,
                    fontSize = fontSizeSp.sp,
                    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
                )
            )
        }
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    @Suppress("unused")
    @OptIn(ExperimentalGlancePreviewApi::class)
    @Preview(widthDp = 160, heightDp = 160)
    @Composable
    private fun PreviewStandardCircle() {
        WidgetContent(
            state = PriceWidgetState.Available(
                price = 96432.50,
                changePercentage = 2.45,
                intervalLabelResId = R.string.interval_24h,
                currency = "USD",
                shapeKey = WidgetShape.CIRCLE.key
            ),
            size = STANDARD
        )
    }

    @Suppress("unused")
    @OptIn(ExperimentalGlancePreviewApi::class)
    @Preview(widthDp = 72, heightDp = 72)
    @Composable
    private fun PreviewMicroCookie() {
        WidgetContent(
            state = PriceWidgetState.Available(
                price = 96432.50,
                changePercentage = -1.85,
                intervalLabelResId = R.string.interval_24h,
                currency = "USD",
                shapeKey = WidgetShape.COOKIE_4.key
            ),
            size = MICRO
        )
    }
}
