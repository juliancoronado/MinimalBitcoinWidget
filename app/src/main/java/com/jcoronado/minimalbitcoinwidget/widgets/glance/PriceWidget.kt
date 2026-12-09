package com.jcoronado.minimalbitcoinwidget.widgets.glance

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Build
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.CircularProgressIndicator
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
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
import com.jcoronado.minimalbitcoinwidget.classes.WidgetColorStyle
import com.jcoronado.minimalbitcoinwidget.classes.WidgetFont
import com.jcoronado.minimalbitcoinwidget.classes.WidgetPriceSize
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTheme
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTransparentTextColor
import com.jcoronado.minimalbitcoinwidget.data.PriceRepository
import com.jcoronado.minimalbitcoinwidget.utils.FormatUtils
import com.jcoronado.minimalbitcoinwidget.utils.TimeInterval

class PriceWidget : GlanceAppWidget() {

    override val stateDefinition = PriceWidgetStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val state = currentState<PriceWidgetState>()
            WidgetContent(state)
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val repository = PriceRepository(context)
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)

        val fontKey = prefs.getString(Prefs.SELECTED_WIDGET_FONT, WidgetFont.DEFAULT.key) ?: WidgetFont.DEFAULT.key
        val priceSizeKey = prefs.getString(Prefs.WIDGET_PRICE_SIZE, "default") ?: "default"
        val colorStyleKey = prefs.getString(Prefs.WIDGET_COLOR_STYLE, "dynamic") ?: "dynamic"
        val themeKey = prefs.getString(Prefs.WIDGET_THEME, "system") ?: "system"
        val transparentTextColorKey = prefs.getString(
            Prefs.WIDGET_TRANSPARENT_TEXT_COLOR,
            WidgetTransparentTextColor.DEFAULT.key
        ) ?: WidgetTransparentTextColor.DEFAULT.key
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
                    fontKey = fontKey,
                    priceSizeKey = priceSizeKey,
                    colorStyleKey = colorStyleKey,
                    themeKey = themeKey,
                    transparentTextColorKey = transparentTextColorKey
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
                        fontKey = fontKey,
                        priceSizeKey = priceSizeKey,
                        colorStyleKey = colorStyleKey,
                        themeKey = themeKey,
                        transparentTextColorKey = transparentTextColorKey
                    )
                } else {
                    PriceWidgetState.Available(
                        price = 52849.10,
                        changePercentage = 2.45,
                        intervalLabelResId = interval.labelResId,
                        currency = repository.getSelectedCurrency(),
                        fontKey = fontKey,
                        priceSizeKey = priceSizeKey,
                        colorStyleKey = colorStyleKey,
                        themeKey = themeKey,
                        transparentTextColorKey = transparentTextColorKey
                    )
                }
            }
        }

        provideContent {
            WidgetContent(previewState)
        }
    }


    @SuppressLint("DiscouragedApi")
    @Composable
    private fun WidgetContent(state: PriceWidgetState) {
        val context = LocalContext.current
        val fontKey = when (state) {
            is PriceWidgetState.Available -> state.fontKey
            is PriceWidgetState.Error -> state.fontKey
            is PriceWidgetState.Loading -> {
                val prefs = PreferenceManager.getDefaultSharedPreferences(context)
                prefs.getString(Prefs.SELECTED_WIDGET_FONT, WidgetFont.DEFAULT.key) ?: WidgetFont.DEFAULT.key
            }
        }
        val widgetFont = WidgetFont.fromKey(fontKey)
        val typeface = WidgetBitmapUtils.getTypeface(context, widgetFont)

        val colorStyleKey = when (state) {
            is PriceWidgetState.Available -> state.colorStyleKey
            is PriceWidgetState.Error -> state.colorStyleKey
            is PriceWidgetState.Loading -> {
                val prefs = PreferenceManager.getDefaultSharedPreferences(context)
                prefs.getString(Prefs.WIDGET_COLOR_STYLE, WidgetColorStyle.DYNAMIC.key) ?: WidgetColorStyle.DYNAMIC.key
            }
        }
        val themeKey = when (state) {
            is PriceWidgetState.Available -> state.themeKey
            is PriceWidgetState.Error -> state.themeKey
            is PriceWidgetState.Loading -> {
                val prefs = PreferenceManager.getDefaultSharedPreferences(context)
                prefs.getString(Prefs.WIDGET_THEME, WidgetTheme.SYSTEM.key) ?: WidgetTheme.SYSTEM.key
            }
        }
        val transparentTextColorKey = when (state) {
            is PriceWidgetState.Available -> state.transparentTextColorKey
            is PriceWidgetState.Error -> state.transparentTextColorKey
            is PriceWidgetState.Loading -> {
                val prefs = PreferenceManager.getDefaultSharedPreferences(context)
                prefs.getString(
                    Prefs.WIDGET_TRANSPARENT_TEXT_COLOR,
                    WidgetTransparentTextColor.DEFAULT.key
                ) ?: WidgetTransparentTextColor.DEFAULT.key
            }
        }
        val colorStyle = WidgetColorStyle.fromKey(colorStyleKey)
        val widgetTheme = WidgetTheme.fromKey(themeKey)
        val transparentTextColor = WidgetTransparentTextColor.fromKey(transparentTextColorKey)

        val colorProviders = GlanceColorScheme.colorsFor(context, colorStyle, widgetTheme, transparentTextColor)

        GlanceTheme(colors = colorProviders) {
            val systemCornerRadiusDefined = LocalContext.current.resources
                .getIdentifier("system_app_widget_background_radius", "dimen", "android") != 0

            var backgroundModifier = GlanceModifier.fillMaxSize()
            backgroundModifier = GlanceColorScheme.applyBackground(
                modifier = backgroundModifier,
                colorStyle = colorStyle,
                widgetTheme = widgetTheme,
                systemCornerRadiusDefined = systemCornerRadiusDefined
            )

            backgroundModifier = if (Build.VERSION.SDK_INT >= 31 && systemCornerRadiusDefined) {
                backgroundModifier
                    .appWidgetBackground()
                    .cornerRadius(android.R.dimen.system_app_widget_background_radius)
            } else {
                backgroundModifier.appWidgetBackground()
            }

            Box(modifier = backgroundModifier) {
                Column(
                    modifier = GlanceModifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)
                        .clickable(actionStartActivity(Intent(context, MainActivity::class.java))),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (state) {
                        is PriceWidgetState.Available -> {
                            AvailableUI(state, GlanceModifier.defaultWeight(), typeface)
                        }

                        is PriceWidgetState.Error -> {
                            if (state.lastValidState != null) {
                                AvailableUI(
                                    state.lastValidState,
                                    GlanceModifier.defaultWeight(),
                                    typeface,
                                    error = true
                                )
                            } else {
                                ErrorUI(state, typeface)
                            }
                        }

                        is PriceWidgetState.Loading -> {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun AvailableUI(
        state: PriceWidgetState.Available,
        modifier: GlanceModifier,
        typeface: Typeface?,
        error: Boolean = false
    ) {
        Header(state.currency, state.intervalLabelResId, typeface)
        Spacer(modifier)
        PriceValue(state, typeface)
        Spacer(modifier)
        PriceChange(state.changePercentage, error, typeface)
    }

    @Composable
    private fun ErrorUI(state: PriceWidgetState.Error, typeface: Typeface?) {
        val context = LocalContext.current
        val errorLabel = "${context.getString(R.string.error)}:"
        val message = state.message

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
                style = TextStyle(
                    color = GlanceTheme.colors.error,
                    fontSize = 12.sp
                )
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = message,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 12.sp
                )
            )
        }
    }

    @Composable
    private fun Header(
        currency: String,
        intervalLabel: Int,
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
            val selectedInterval = prefs.getInt(Prefs.SELECTED_CHANGE_PERCENTAGE, AppConstants.CHANGE_PERCENTAGE_DEFAULT)
            TimeInterval.fromValue(selectedInterval).labelResId
        }
        val headerText = "/ ${currency.uppercase()} ・ ${context.getString(resolvedIntervalLabel)}"
        val fontSize = WidgetBitmapUtils.getWidgetSecondaryFontSize()

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(R.drawable.rounded_currency_bitcoin_24),
                contentDescription = context.getString(R.string.bitcoin_icon_description),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.secondary),
                modifier = GlanceModifier.size(14.dp)
            )
            Spacer(modifier = GlanceModifier.width(2.dp))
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
    private fun PriceValue(state: PriceWidgetState.Available, typeface: Typeface?) {
        val context = LocalContext.current
        val priceData = FormatUtils.formatPriceSeparated(state.price, state.currency)
        val priceSize = WidgetPriceSize.fromKey(state.priceSizeKey)
        val (priceFontSize, symbolFontSize) = WidgetBitmapUtils.getWidgetPriceFontSize(priceData, priceSize.scaleFactor)

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (priceData.symbolAtStart) {
                if (typeface != null) {
                    val symbolBitmap = WidgetBitmapUtils.createTextBitmap(
                        context = context,
                        text = priceData.symbol,
                        fontSizeSp = symbolFontSize,
                        typeface = typeface
                    )
                    val priceBitmap = WidgetBitmapUtils.createTextBitmap(
                        context = context,
                        text = priceData.price,
                        fontSizeSp = priceFontSize,
                        typeface = typeface
                    )
                    Image(
                        provider = ImageProvider(symbolBitmap),
                        contentDescription = priceData.symbol,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurface)
                    )
                    Spacer(modifier = GlanceModifier.width(2.dp))
                    Image(
                        provider = ImageProvider(priceBitmap),
                        contentDescription = priceData.price,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurface)
                    )
                } else {
                    Text(
                        text = priceData.symbol,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = symbolFontSize.sp
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(2.dp))
                    Text(
                        text = priceData.price,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = priceFontSize.sp
                        )
                    )
                }
            } else {
                if (typeface != null) {
                    val priceBitmap = WidgetBitmapUtils.createTextBitmap(
                        context = context,
                        text = priceData.price,
                        fontSizeSp = priceFontSize,
                        typeface = typeface
                    )
                    val symbolBitmap = WidgetBitmapUtils.createTextBitmap(
                        context = context,
                        text = priceData.symbol,
                        fontSizeSp = symbolFontSize,
                        typeface = typeface
                    )
                    Image(
                        provider = ImageProvider(priceBitmap),
                        contentDescription = priceData.price,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurface)
                    )
                    Spacer(modifier = GlanceModifier.width(2.dp))
                    Image(
                        provider = ImageProvider(symbolBitmap),
                        contentDescription = priceData.symbol,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurface)
                    )
                } else {
                    Text(
                        text = priceData.price,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = priceFontSize.sp
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(2.dp))
                    Text(
                        text = priceData.symbol,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = symbolFontSize.sp
                        )
                    )
                }
            }
        }
    }

    @SuppressLint("DefaultLocale")
    @Composable
    private fun PriceChange(changePercentage: Double, error: Boolean, typeface: Typeface?) {
        val context = LocalContext.current
        val (iconRes, color, iconDesc) = if (changePercentage > 0) {
            Triple(
                R.drawable.rounded_trending_up_24,
                GlanceTheme.colors.primary,
                context.getString(R.string.trending_up_icon_description)
            )
        } else if (changePercentage < 0) {
            Triple(
                R.drawable.rounded_trending_down_24,
                GlanceTheme.colors.error,
                context.getString(R.string.trending_down_icon_description)
            )
        } else {
            Triple(
                R.drawable.rounded_trending_flat_24,
                GlanceTheme.colors.secondary,
                context.getString(R.string.trending_flat_icon_description)
            )
        }

        val formatPattern = "%.2f%%"
        val changeText = String.format(formatPattern, changePercentage)
        val fontSize = WidgetBitmapUtils.getWidgetSecondaryFontSize()

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(iconRes),
                contentDescription = iconDesc,
                colorFilter = ColorFilter.tint(color),
                modifier = GlanceModifier.size(16.dp).padding(top = 2.dp)
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            if (typeface != null) {
                val changeBitmap = WidgetBitmapUtils.createTextBitmap(
                    context = context,
                    text = changeText,
                    fontSizeSp = fontSize,
                    typeface = typeface
                )
                Image(
                    provider = ImageProvider(changeBitmap),
                    contentDescription = changeText,
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.secondary)
                )
            } else {
                Text(
                    text = changeText,
                    style = TextStyle(
                        color = GlanceTheme.colors.secondary,
                        fontSize = fontSize.sp
                    )
                )
            }
            if (error) {
                Spacer(modifier = GlanceModifier.width(4.dp))
                Box(
                    modifier = GlanceModifier.size(3.dp).background(
                        GlanceTheme.colors.error
                    ).cornerRadius(32.dp), content = {})
            }
        }
    }

    @Suppress("unused")
    @OptIn(ExperimentalGlancePreviewApi::class)
    @Preview(widthDp = 250, heightDp = 100)
    @Composable
    private fun WidgetPreviewDataPos() {
        val state = PriceWidgetState.Available(
            price = 123456.78,
            changePercentage = 1.23,
            intervalLabelResId = R.string.interval_7d,
            currency = "USD",
        )
        WidgetContent(state)
    }

    @Suppress("unused")
    @OptIn(ExperimentalGlancePreviewApi::class)
    @Preview(widthDp = 250, heightDp = 100)
    @Composable
    private fun WidgetPreviewDataNeg() {
        val state = PriceWidgetState.Available(
            price = 123456.78,
            changePercentage = -2.34,
            intervalLabelResId = R.string.interval_7d,
            currency = "USD",
        )
        WidgetContent(state)
    }

    @Suppress("unused")
    @OptIn(ExperimentalGlancePreviewApi::class)
    @Preview(widthDp = 250, heightDp = 100)
    @Composable
    private fun WidgetPreviewDataZero() {
        val state = PriceWidgetState.Available(
            price = 123456.78,
            changePercentage = 0.00,
            intervalLabelResId = R.string.interval_24h,
            currency = "USD",
        )
        WidgetContent(state)
    }

    @Suppress("unused")
    @OptIn(ExperimentalGlancePreviewApi::class)
    @Preview(widthDp = 250, heightDp = 100)
    @Composable
    private fun WidgetPreviewDataLargePos() {
        val state = PriceWidgetState.Available(
            price = 1234560.78,
            changePercentage = 3.45,
            intervalLabelResId = R.string.interval_30d,
            currency = "USD",
        )
        WidgetContent(state)
    }

    @Suppress("unused")
    @OptIn(ExperimentalGlancePreviewApi::class)
    @Preview(widthDp = 250, heightDp = 100)
    @Composable
    private fun WidgetPreviewDataLargeNeg() {
        val state = PriceWidgetState.Available(
            price = 1234560.78,
            changePercentage = -1.23,
            intervalLabelResId = R.string.interval_24h,
            currency = "USD"
        )
        WidgetContent(state)
    }

    @Suppress("unused")
    @OptIn(ExperimentalGlancePreviewApi::class)
    @Preview(widthDp = 250, heightDp = 100)
    @Composable
    private fun WidgetPreviewPosError() {
        // error but with a valid previous state
        val lastValidState = PriceWidgetState.Available(
            price = 123456.78,
            changePercentage = 2.34,
            intervalLabelResId = R.string.interval_24h,
            currency = "USD"
        )
        val state = PriceWidgetState.Error(
            lastValidState = lastValidState, message = "Error Message"
        )
        WidgetContent(state)
    }

    @Suppress("unused")
    @OptIn(ExperimentalGlancePreviewApi::class)
    @Preview(widthDp = 250, heightDp = 100)
    @Composable
    private fun WidgetPreviewNegError() {
        val lastValidState = null
        // no last valid state
        val state = PriceWidgetState.Error(
            lastValidState = lastValidState, message = "Price data could not be fetched"
        )
        WidgetContent(state)
    }
}