package com.jcoronado.minimalbitcoinwidget.screens

import android.view.HapticFeedbackConstants
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jcoronado.minimalbitcoinwidget.R
import com.jcoronado.minimalbitcoinwidget.classes.AppConstants
import com.jcoronado.minimalbitcoinwidget.classes.PriceData
import com.jcoronado.minimalbitcoinwidget.classes.WidgetColorStyle
import com.jcoronado.minimalbitcoinwidget.classes.WidgetFont
import com.jcoronado.minimalbitcoinwidget.classes.WidgetPriceSize
import com.jcoronado.minimalbitcoinwidget.classes.WidgetStyleConfig
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTimeframe
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTransparentTextColor
import com.jcoronado.minimalbitcoinwidget.utils.TimeInterval
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PlacedWidgetInfo
import com.jcoronado.minimalbitcoinwidget.widgets.glance.WidgetPreviewSizeUtils

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CustomizeWidgetsHubScreen(
    placedWidgets: List<PlacedWidgetInfo>,
    price: Double,
    percentageChange: Double,
    currency: String,
    @StringRes intervalLabelResId: Int,
    sparklinePrices: List<Double>,
    globalInterval: Int = AppConstants.CHANGE_PERCENTAGE_DEFAULT,
    priceData: PriceData? = null,
    onWidgetClick: (Int) -> Unit,
    onBack: () -> Unit
) {
    val view = LocalView.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.your_widgets_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onBack()
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.rounded_arrow_back_24),
                            contentDescription = stringResource(R.string.back_icon_description)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors().copy(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                scrollBehavior = scrollBehavior
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(horizontal = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            placedWidgets.forEachIndexed { index, widgetInfo ->
                val shape = ListItemDefaults.segmentedShapes(
                    index = index,
                    count = placedWidgets.size
                ).shape

                PlacedWidgetHubCard(
                    widgetInfo = widgetInfo,
                    shape = shape,
                    price = price,
                    percentageChange = percentageChange,
                    currency = currency,
                    intervalLabelResId = intervalLabelResId,
                    sparklinePrices = sparklinePrices,
                    globalInterval = globalInterval,
                    priceData = priceData,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onWidgetClick(widgetInfo.appWidgetId)
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun PlacedWidgetHubCard(
    widgetInfo: PlacedWidgetInfo,
    shape: Shape,
    price: Double,
    percentageChange: Double,
    currency: String,
    @StringRes intervalLabelResId: Int,
    sparklinePrices: List<Double>,
    globalInterval: Int,
    priceData: PriceData?,
    onClick: () -> Unit
) {
    val style = widgetInfo.style
    val isTransparent = widgetInfo.widgetType != PreviewWidgetType.SHAPE && style.transparentBackground
    val isDarkWallpaper = style.transparentTextColor == WidgetTransparentTextColor.LIGHT
    val effectiveInterval = style.timeframe.resolveInterval(globalInterval)
    val effectiveIntervalLabelResId = TimeInterval.fromValue(effectiveInterval).labelResId
    val effectivePercentageChange = priceData?.getPercentageForInterval(effectiveInterval) ?: percentageChange
    val effectiveSparklinePrices = priceData?.getSparklineForInterval(effectiveInterval) ?: sparklinePrices

    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            WallpaperPreviewStage(
                isTransparent = isTransparent,
                isDarkWallpaper = isDarkWallpaper,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val previewSize = WidgetPreviewSizeUtils.resolvePreviewSize(
                        widgetType = widgetInfo.widgetType,
                        placedSize = widgetInfo.placedSize,
                        maxStageWidth = maxWidth,
                        maxStageHeight = WidgetPreviewSizeUtils.DEFAULT_CHART_PREVIEW_SIZE.height
                    )
                    GlanceWidgetPreviewCard(
                        selectedWidgetType = widgetInfo.widgetType,
                        selectedFont = style.font,
                        selectedPriceSize = style.priceSize,
                        selectedColorStyle = style.colorStyle,
                        selectedTheme = style.theme,
                        selectedTransparentBackground = style.transparentBackground,
                        selectedTransparentTextColor = style.transparentTextColor,
                        selectedShape = style.shape,
                        price = if (price > 0.0) price else AppConstants.PREVIEW_PLACEHOLDER_PRICE,
                        percentageChange = if (price > 0.0) effectivePercentageChange else AppConstants.PREVIEW_PLACEHOLDER_PERCENT_CHANGE,
                        currency = currency.ifBlank { "USD" },
                        intervalLabelResId = effectiveIntervalLabelResId,
                        sparklinePrices = effectiveSparklinePrices,
                        previewSizeOverride = previewSize,
                        onPreviewClick = onClick
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val widgetName = when (widgetInfo.widgetType) {
                        PreviewWidgetType.PRICE -> stringResource(R.string.widget_name_price)
                        PreviewWidgetType.CHART -> stringResource(R.string.widget_name_chart)
                        PreviewWidgetType.SHAPE -> stringResource(R.string.widget_name_shape)
                    }
                    Text(
                        text = widgetName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formatWidgetStyleSummary(widgetInfo.widgetType, style),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.rounded_chevron_forward_24),
                    contentDescription = stringResource(R.string.open_arrow_icon_description),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun formatWidgetStyleSummary(
    widgetType: PreviewWidgetType,
    style: WidgetStyleConfig
): String {
    if (style == WidgetStyleConfig.APP_DEFAULT) {
        return if (widgetType == PreviewWidgetType.SHAPE) {
            stringResource(style.shape.labelResId)
        } else {
            stringResource(R.string.widget_size_default)
        }
    }

    val parts = buildList {
        if (widgetType == PreviewWidgetType.SHAPE) {
            add(stringResource(style.shape.labelResId))
        }
        if (style.timeframe != WidgetTimeframe.DEFAULT) {
            style.timeframe.shortLabelResId?.let { add(stringResource(it)) }
        }
        add(stringResource(style.colorStyle.labelResId))
        if (widgetType != PreviewWidgetType.SHAPE && style.transparentBackground) {
            add(stringResource(R.string.widget_colors_transparent))
            add(stringResource(style.transparentTextColor.labelResId))
        } else {
            add(stringResource(style.theme.labelResId))
        }
        if (style.priceSize != WidgetPriceSize.DEFAULT) {
            add(stringResource(style.priceSize.labelResId))
        }
        if (style.font != WidgetFont.DEFAULT) {
            add(stringResource(style.font.labelResId))
        }
    }
    return parts.joinToString(" · ")
}
