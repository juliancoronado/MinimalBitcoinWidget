package com.jcoronado.minimalbitcoinwidget.screens

import android.annotation.SuppressLint
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.jcoronado.minimalbitcoinwidget.R
import com.jcoronado.minimalbitcoinwidget.classes.AppConstants
import com.jcoronado.minimalbitcoinwidget.classes.PriceData
import com.jcoronado.minimalbitcoinwidget.classes.WidgetColorStyle
import com.jcoronado.minimalbitcoinwidget.classes.WidgetFont
import com.jcoronado.minimalbitcoinwidget.classes.WidgetPriceSize
import com.jcoronado.minimalbitcoinwidget.classes.WidgetShape
import com.jcoronado.minimalbitcoinwidget.classes.WidgetStyleConfig
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTheme
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTimeframe
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTransparentTextColor
import com.jcoronado.minimalbitcoinwidget.ui.components.LiveWidgetPreview
import com.jcoronado.minimalbitcoinwidget.utils.TimeInterval
import com.jcoronado.minimalbitcoinwidget.widgets.glance.ShapeGeometryUtils
import com.jcoronado.minimalbitcoinwidget.widgets.glance.WidgetPreviewSizeUtils

enum class PreviewWidgetType(@StringRes val labelResId: Int) {
    PRICE(R.string.widget_preview_price),
    CHART(R.string.widget_preview_chart),
    SHAPE(R.string.widget_preview_shape)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CustomizeWidgetScreen(
    widgetType: PreviewWidgetType,
    placedSize: DpSize? = null,
    currentFont: WidgetFont,
    currentPriceSize: WidgetPriceSize = WidgetPriceSize.DEFAULT,
    currentColorStyle: WidgetColorStyle = WidgetColorStyle.DYNAMIC,
    currentTheme: WidgetTheme = WidgetTheme.SYSTEM,
    currentTransparentBackground: Boolean = false,
    currentTransparentTextColor: WidgetTransparentTextColor = WidgetTransparentTextColor.DEFAULT,
    currentShape: WidgetShape = WidgetShape.DEFAULT,
    currentTimeframe: WidgetTimeframe = WidgetTimeframe.DEFAULT,
    globalInterval: Int = AppConstants.CHANGE_PERCENTAGE_DEFAULT,
    priceData: PriceData? = null,
    price: Double,
    percentageChange: Double,
    currency: String,
    @StringRes intervalLabelResId: Int,
    sparklinePrices: List<Double> = emptyList(),
    saveEnabled: Boolean = true,
    onSave: (WidgetStyleConfig) -> Unit,
    onBack: () -> Unit
) {
    val view = LocalView.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var selectedFont by remember(currentFont) { mutableStateOf(currentFont) }
    var selectedPriceSize by remember(currentPriceSize) { mutableStateOf(currentPriceSize) }
    var selectedColorStyle by remember(currentColorStyle) { mutableStateOf(currentColorStyle) }
    var selectedTheme by remember(currentTheme) { mutableStateOf(currentTheme) }
    var selectedTransparentBackground by remember(currentTransparentBackground) {
        mutableStateOf(if (widgetType == PreviewWidgetType.SHAPE) false else currentTransparentBackground)
    }
    var selectedTransparentTextColor by remember(currentTransparentTextColor) { mutableStateOf(currentTransparentTextColor) }
    var selectedShape by remember(currentShape) { mutableStateOf(currentShape) }
    var selectedTimeframe by remember(currentTimeframe) { mutableStateOf(currentTimeframe) }

    val selectedStyle = WidgetStyleConfig.fromEnums(
        font = selectedFont,
        priceSize = selectedPriceSize,
        colorStyle = selectedColorStyle,
        theme = selectedTheme,
        transparentBackground = if (widgetType == PreviewWidgetType.SHAPE) false else selectedTransparentBackground,
        transparentTextColor = selectedTransparentTextColor,
        shape = selectedShape,
        timeframe = selectedTimeframe
    )

    val effectiveInterval = selectedTimeframe.resolveInterval(globalInterval)
    val effectiveIntervalLabelResId = TimeInterval.fromValue(effectiveInterval).labelResId
    val effectivePercentageChange = priceData?.getPercentageForInterval(effectiveInterval) ?: percentageChange
    val effectiveSparklinePrices = priceData?.getSparklineForInterval(effectiveInterval) ?: sparklinePrices

    val isDefault = selectedStyle == WidgetStyleConfig.APP_DEFAULT

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            when (widgetType) {
                                PreviewWidgetType.PRICE -> R.string.widget_name_price
                                PreviewWidgetType.CHART -> R.string.widget_name_chart
                                PreviewWidgetType.SHAPE -> R.string.widget_name_shape
                            }
                        ),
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
                actions = {
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            selectedFont = WidgetFont.DEFAULT
                            selectedPriceSize = WidgetPriceSize.DEFAULT
                            selectedColorStyle = WidgetColorStyle.DEFAULT
                            selectedTheme = WidgetTheme.DEFAULT
                            selectedTransparentBackground = false
                            selectedTransparentTextColor = WidgetTransparentTextColor.DEFAULT
                            selectedShape = WidgetShape.DEFAULT
                            selectedTimeframe = WidgetTimeframe.DEFAULT
                        },
                        enabled = !isDefault
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.rounded_restart_alt_24),
                            contentDescription = stringResource(R.string.reset_to_default)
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
        ) {
            // PINNED WIDGET PREVIEW STAGE
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
            ) {
                SectionHeader(
                    title = stringResource(R.string.widget_font_preview_header),
                    top = true
                )

                val isTransparent = selectedTransparentBackground
                val isDarkWallpaper = selectedTransparentTextColor == WidgetTransparentTextColor.LIGHT
                val previewStageShape = ListItemDefaults.segmentedShapes(index = 0, count = 1).shape

                WallpaperPreviewStage(
                    isTransparent = isTransparent,
                    isDarkWallpaper = isDarkWallpaper,
                    shape = previewStageShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val resolvedPreviewSize = WidgetPreviewSizeUtils.resolvePreviewSize(
                            widgetType = widgetType,
                            placedSize = placedSize,
                            maxStageWidth = maxWidth,
                            maxStageHeight = CHART_PREVIEW_HEIGHT
                        )
                        GlanceWidgetPreviewCard(
                            selectedWidgetType = widgetType,
                            selectedFont = selectedFont,
                            selectedPriceSize = selectedPriceSize,
                            selectedColorStyle = selectedColorStyle,
                            selectedTheme = selectedTheme,
                            selectedTransparentBackground = selectedTransparentBackground,
                            selectedTransparentTextColor = selectedTransparentTextColor,
                            selectedShape = selectedShape,
                            price = if (price > 0.0) price else AppConstants.PREVIEW_PLACEHOLDER_PRICE,
                            percentageChange = if (price > 0.0) effectivePercentageChange else AppConstants.PREVIEW_PLACEHOLDER_PERCENT_CHANGE,
                            currency = currency.ifBlank { "USD" },
                            intervalLabelResId = effectiveIntervalLabelResId,
                            sparklinePrices = effectiveSparklinePrices,
                            previewSizeOverride = resolvedPreviewSize
                        )
                    }
                }
            }

            // SCROLLABLE OPTIONS AND SAVE BUTTON
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val fontEntries = WidgetFont.entries

                val colors =
                    ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surface)

                if (widgetType == PreviewWidgetType.SHAPE) {
                    val shapeEntries = WidgetShape.entries
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        SectionHeader(
                            title = stringResource(R.string.widget_shape),
                            top = true
                        )
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val spacing = 6.dp
                            val evenCardWidth = (maxWidth - spacing * (shapeEntries.size - 1)) / shapeEntries.size
                            val cardWidth = evenCardWidth.coerceAtLeast(72.dp)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(spacing)
                            ) {
                                shapeEntries.forEach { shape ->
                                    val isSelected = (shape == selectedShape)
                                    val containerColor by animateColorAsState(
                                        targetValue = if (isSelected) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        animationSpec = tween(durationMillis = 200),
                                        label = "shapeCardBg"
                                    )
                                    val silhouetteColor by animateColorAsState(
                                        targetValue = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        },
                                        animationSpec = tween(durationMillis = 200),
                                        label = "shapeSilhouette"
                                    )
                                    val borderColor by animateColorAsState(
                                        targetValue = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.Transparent
                                        },
                                        animationSpec = tween(durationMillis = 200),
                                        label = "shapeBorder"
                                    )
                                    val composeShape = remember(shape) {
                                        ShapeGeometryUtils.toComposeShape(shape)
                                    }

                                    Column(
                                        modifier = Modifier
                                            .width(cardWidth)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(containerColor)
                                            .border(
                                                width = 1.5.dp,
                                                color = borderColor,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                selectedShape = shape
                                            }
                                            .padding(vertical = 12.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(composeShape)
                                                .background(silhouetteColor)
                                        )
                                        Text(
                                            text = stringResource(shape.labelResId),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val timeframeEntries = WidgetTimeframe.entries
                val globalIntervalShortLabel = stringResource(TimeInterval.fromValue(globalInterval).labelResId)

                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    SectionHeader(
                        title = stringResource(R.string.widget_timeframe),
                        top = widgetType != PreviewWidgetType.SHAPE
                    )

                    timeframeEntries.forEachIndexed { index, timeframe ->
                        val isSelected = (timeframe == selectedTimeframe)
                        val optionLabel = if (timeframe == WidgetTimeframe.APP_DEFAULT) {
                            "${stringResource(timeframe.labelResId)} ($globalIntervalShortLabel)"
                        } else {
                            stringResource(timeframe.labelResId)
                        }
                        SegmentedListItem(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                selectedTimeframe = timeframe
                            },
                            colors = colors,
                            shapes = ListItemDefaults.segmentedShapes(
                                index = index,
                                count = timeframeEntries.size
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            content = {
                                Text(
                                    text = optionLabel,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            trailingContent = {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null
                                )
                            }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    SectionHeader(
                        title = stringResource(R.string.widget_font)
                    )

                    fontEntries.forEachIndexed { index, font ->
                        val isSelected = (font == selectedFont)
                        SegmentedListItem(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                selectedFont = font
                            },
                            colors = colors,
                            shapes = ListItemDefaults.segmentedShapes(
                                index = index,
                                count = fontEntries.size
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            content = {
                                Text(
                                    text = stringResource(font.labelResId),
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            trailingContent = {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null
                                )
                            }
                        )
                    }
                }

                val priceSizeEntries = WidgetPriceSize.entries

                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    SectionHeader(
                        title = stringResource(R.string.widget_price_size)
                    )

                    priceSizeEntries.forEachIndexed { index, size ->
                        val isSelected = (size == selectedPriceSize)
                        SegmentedListItem(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                selectedPriceSize = size
                            },
                            colors = colors,
                            shapes = ListItemDefaults.segmentedShapes(
                                index = index,
                                count = priceSizeEntries.size
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            content = {
                                Text(
                                    text = stringResource(size.labelResId),
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            trailingContent = {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null
                                )
                            }
                        )
                    }
                }

                val colorStyleEntries = WidgetColorStyle.entries

                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    SectionHeader(
                        title = stringResource(R.string.widget_colors)
                    )

                    colorStyleEntries.forEachIndexed { index, style ->
                        val isSelected = (style == selectedColorStyle)
                        SegmentedListItem(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                selectedColorStyle = style
                            },
                            colors = colors,
                            shapes = ListItemDefaults.segmentedShapes(
                                index = index,
                                count = colorStyleEntries.size
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            content = {
                                Text(
                                    text = stringResource(style.labelResId),
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            trailingContent = {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null
                                )
                            }
                        )
                    }
                }

                if (widgetType != PreviewWidgetType.SHAPE) {
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        SectionHeader(
                            title = stringResource(R.string.widget_background)
                        )

                        SegmentedListItem(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                selectedTransparentBackground = !selectedTransparentBackground
                            },
                            colors = colors,
                            shapes = ListItemDefaults.segmentedShapes(
                                index = 0,
                                count = 1
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            content = {
                                Text(
                                    text = stringResource(R.string.widget_colors_transparent),
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            trailingContent = {
                                Switch(
                                    checked = selectedTransparentBackground,
                                    onCheckedChange = null
                                )
                            }
                        )
                    }
                }

                if (widgetType != PreviewWidgetType.SHAPE && selectedTransparentBackground) {
                    val textColorEntries = WidgetTransparentTextColor.entries

                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        SectionHeader(
                            title = stringResource(R.string.widget_text_color)
                        )

                        textColorEntries.forEachIndexed { index, textColor ->
                            val isSelected = (textColor == selectedTransparentTextColor)
                            SegmentedListItem(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    selectedTransparentTextColor = textColor
                                },
                                colors = colors,
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = textColorEntries.size
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                content = {
                                    Text(
                                        text = stringResource(textColor.labelResId),
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                trailingContent = {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = null
                                    )
                                }
                            )
                        }
                    }
                } else {
                    val themeEntries = WidgetTheme.entries

                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        SectionHeader(
                            title = stringResource(R.string.widget_theme)
                        )

                        themeEntries.forEachIndexed { index, theme ->
                            val isSelected = (theme == selectedTheme)
                            SegmentedListItem(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    selectedTheme = theme
                                },
                                colors = colors,
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = themeEntries.size
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                content = {
                                    Text(
                                        text = stringResource(theme.labelResId),
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                trailingContent = {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = null
                                    )
                                }
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onSave(selectedStyle)
                    },
                    enabled = saveEnabled,
                    shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .height(ButtonDefaults.MediumContainerHeight)
                ) {
                    Text(
                        text = stringResource(R.string.save),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight)
                    )
                }
                Spacer(modifier = Modifier.navigationBarsPadding())
                // Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

private val MINIMAL_PREVIEW_WIDTH = WidgetPreviewSizeUtils.DEFAULT_PRICE_PREVIEW_SIZE.width
private val MINIMAL_PREVIEW_HEIGHT = WidgetPreviewSizeUtils.DEFAULT_PRICE_PREVIEW_SIZE.height

private val CHART_PREVIEW_WIDTH = WidgetPreviewSizeUtils.DEFAULT_CHART_PREVIEW_SIZE.width
private val CHART_PREVIEW_HEIGHT = WidgetPreviewSizeUtils.DEFAULT_CHART_PREVIEW_SIZE.height
private val SHAPE_PREVIEW_SIZE = WidgetPreviewSizeUtils.DEFAULT_SHAPE_PREVIEW_SIZE

@Composable
internal fun WallpaperPreviewStage(
    isTransparent: Boolean,
    isDarkWallpaper: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val wallpaperAlpha by animateFloatAsState(
        targetValue = if (isTransparent) 1f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "wallpaperAlpha"
    )
    val colorScheme = MaterialTheme.colorScheme
    val wallpaperBase by animateColorAsState(
        targetValue = if (isDarkWallpaper) {
            lerp(Color(0xFF10131A), colorScheme.primary, 0.08f)
        } else {
            lerp(Color(0xFFEDF1F7), colorScheme.primary, 0.06f)
        },
        animationSpec = tween(durationMillis = 250),
        label = "wallpaperBase"
    )
    val wallpaperBlob1 by animateColorAsState(
        targetValue = if (isDarkWallpaper) {
            lerp(Color(0xFF283552), colorScheme.primary, 0.35f).copy(alpha = 0.55f)
        } else {
            lerp(Color(0xFFD3E1F5), colorScheme.primary, 0.28f).copy(alpha = 0.65f)
        },
        animationSpec = tween(durationMillis = 250),
        label = "wallpaperBlob1"
    )
    val wallpaperBlob2 by animateColorAsState(
        targetValue = if (isDarkWallpaper) {
            lerp(Color(0xFF2D2445), colorScheme.tertiary, 0.35f).copy(alpha = 0.50f)
        } else {
            lerp(Color(0xFFE5D7F2), colorScheme.tertiary, 0.28f).copy(alpha = 0.60f)
        },
        animationSpec = tween(durationMillis = 250),
        label = "wallpaperBlob2"
    )
    val wallpaperBlob3 by animateColorAsState(
        targetValue = if (isDarkWallpaper) {
            lerp(Color(0xFF1E3246), colorScheme.secondary, 0.25f).copy(alpha = 0.35f)
        } else {
            lerp(Color(0xFFD8EAF0), colorScheme.secondary, 0.20f).copy(alpha = 0.45f)
        },
        animationSpec = tween(durationMillis = 250),
        label = "wallpaperBlob3"
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .drawBehind {
                if (wallpaperAlpha > 0f) {
                    drawRect(color = wallpaperBase.copy(alpha = wallpaperAlpha))
                    val radius1 = size.maxDimension * 0.72f
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                wallpaperBlob1.copy(alpha = wallpaperBlob1.alpha * wallpaperAlpha),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.18f, size.height * 0.15f),
                            radius = radius1
                        )
                    )
                    val radius2 = size.maxDimension * 0.78f
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                wallpaperBlob2.copy(alpha = wallpaperBlob2.alpha * wallpaperAlpha),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.85f),
                            radius = radius2
                        )
                    )
                    val radius3 = size.maxDimension * 0.55f
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                wallpaperBlob3.copy(alpha = wallpaperBlob3.alpha * wallpaperAlpha),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.78f, size.height * 0.18f),
                            radius = radius3
                        )
                    )
                }
            },
        content = content
    )
}

@SuppressLint("DiscouragedApi", "LocalContextResourcesRead")
@Composable
internal fun GlanceWidgetPreviewCard(
    selectedWidgetType: PreviewWidgetType,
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
    previewSizeOverride: DpSize? = null,
    onPreviewClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    val widgetCornerRadius = remember(context, density) {
        val systemRadiusId = context.resources.getIdentifier(
            "system_app_widget_background_radius", "dimen", "android"
        )
        if (Build.VERSION.SDK_INT >= 31 && systemRadiusId != 0) {
            val px = context.resources.getDimension(systemRadiusId)
            with(density) { px.toDp() }
        } else {
            16.dp
        }
    }
    val widgetShape = remember(widgetCornerRadius) {
        RoundedCornerShape(widgetCornerRadius)
    }

    val previewSize = previewSizeOverride ?: when (selectedWidgetType) {
        PreviewWidgetType.PRICE -> DpSize(MINIMAL_PREVIEW_WIDTH, MINIMAL_PREVIEW_HEIGHT)
        PreviewWidgetType.CHART -> DpSize(CHART_PREVIEW_WIDTH, CHART_PREVIEW_HEIGHT)
        PreviewWidgetType.SHAPE -> SHAPE_PREVIEW_SIZE
    }

    val isTransparent = selectedTransparentBackground
    val transparentBorderAlpha by animateFloatAsState(
        targetValue = if (isTransparent) 1f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "transparentBorderAlpha"
    )
    val dashedOutlineColor by animateColorAsState(
        targetValue = if (selectedTransparentTextColor == WidgetTransparentTextColor.LIGHT) {
            Color.White.copy(alpha = 0.32f)
        } else {
            Color.Black.copy(alpha = 0.24f)
        },
        animationSpec = tween(durationMillis = 250),
        label = "dashedOutlineColor"
    )
    val solidOutlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    Box(
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(previewSize.width)
                .height(previewSize.height)
        ) {
            LiveWidgetPreview(
                widgetType = selectedWidgetType,
                previewSize = previewSize,
                widgetShape = widgetShape,
                selectedFont = selectedFont,
                selectedPriceSize = selectedPriceSize,
                selectedColorStyle = selectedColorStyle,
                selectedTheme = selectedTheme,
                selectedTransparentBackground = selectedTransparentBackground,
                selectedTransparentTextColor = selectedTransparentTextColor,
                selectedShape = selectedShape,
                price = price,
                percentageChange = percentageChange,
                currency = currency,
                intervalLabelResId = intervalLabelResId,
                sparklinePrices = sparklinePrices,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (selectedWidgetType != PreviewWidgetType.SHAPE) {
                            Modifier.drawBehind {
                                val cornerPx = widgetCornerRadius.toPx()
                                val solidAlpha = 1f - transparentBorderAlpha
                                if (solidAlpha > 0f) {
                                    drawRoundRect(
                                        color = solidOutlineColor.copy(alpha = solidOutlineColor.alpha * solidAlpha),
                                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                }
                                if (transparentBorderAlpha > 0f) {
                                    drawRoundRect(
                                        color = dashedOutlineColor.copy(alpha = dashedOutlineColor.alpha * transparentBorderAlpha),
                                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                                        style = Stroke(
                                            width = 1.25.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(
                                                floatArrayOf(6.dp.toPx(), 4.dp.toPx()),
                                                0f
                                            )
                                        )
                                    )
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
                    .then(
                        if (onPreviewClick != null) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onPreviewClick
                            )
                        } else {
                            Modifier
                        }
                    )
            )
        }
    }
}
