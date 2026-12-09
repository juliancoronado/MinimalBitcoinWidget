package com.jcoronado.minimalbitcoinwidget.screens

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.os.Build
import android.view.ContextThemeWrapper
import android.view.HapticFeedbackConstants
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.glance.appwidget.compose
import com.jcoronado.minimalbitcoinwidget.R
import com.jcoronado.minimalbitcoinwidget.classes.WidgetColorStyle
import com.jcoronado.minimalbitcoinwidget.classes.WidgetFont
import com.jcoronado.minimalbitcoinwidget.classes.WidgetPriceSize
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTheme
import com.jcoronado.minimalbitcoinwidget.classes.WidgetTransparentTextColor
import com.jcoronado.minimalbitcoinwidget.ui.components.PLACEHOLDER_SPARKLINE_PRICES
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidget
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidgetState
import com.jcoronado.minimalbitcoinwidget.widgets.glance.ChartPriceWidget

enum class PreviewWidgetType(@StringRes val labelResId: Int) {
    PRICE(R.string.widget_preview_price),
    CHART(R.string.widget_preview_chart)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CustomizeWidgetScreen(
    currentFont: WidgetFont,
    currentPriceSize: WidgetPriceSize = WidgetPriceSize.DEFAULT,
    currentColorStyle: WidgetColorStyle = WidgetColorStyle.DYNAMIC,
    currentTheme: WidgetTheme = WidgetTheme.SYSTEM,
    currentTransparentTextColor: WidgetTransparentTextColor = WidgetTransparentTextColor.DEFAULT,
    price: Double,
    percentageChange: Double,
    currency: String,
    @StringRes intervalLabelResId: Int,
    sparklinePrices: List<Double> = emptyList(),
    onSave: (WidgetFont, WidgetPriceSize, WidgetColorStyle, WidgetTheme, WidgetTransparentTextColor) -> Unit,
    onBack: () -> Unit
) {
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val pagerState = rememberPagerState(pageCount = { PreviewWidgetType.entries.size })
    var selectedFont by remember(currentFont) { mutableStateOf(currentFont) }
    var selectedPriceSize by remember(currentPriceSize) { mutableStateOf(currentPriceSize) }
    var selectedColorStyle by remember(currentColorStyle) { mutableStateOf(currentColorStyle) }
    var selectedTheme by remember(currentTheme) { mutableStateOf(currentTheme) }
    var selectedTransparentTextColor by remember(currentTransparentTextColor) { mutableStateOf(currentTransparentTextColor) }

    val isDefault = selectedFont == WidgetFont.DEFAULT &&
        selectedPriceSize == WidgetPriceSize.DEFAULT &&
        selectedColorStyle == WidgetColorStyle.DEFAULT &&
        selectedTheme == WidgetTheme.DEFAULT

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.customize_widget),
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
                            selectedTransparentTextColor = WidgetTransparentTextColor.DEFAULT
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

                val isTransparent = selectedColorStyle == WidgetColorStyle.TRANSPARENT
                val isDarkWallpaper = selectedTransparentTextColor == WidgetTransparentTextColor.LIGHT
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
                val previewStageShape = ListItemDefaults.segmentedShapes(index = 0, count = 1).shape

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(previewStageShape)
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
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(CHART_PREVIEW_HEIGHT)
                        ) { page ->
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                val widgetType = PreviewWidgetType.entries[page]
                                GlanceWidgetPreviewCard(
                                    selectedWidgetType = widgetType,
                                    selectedFont = selectedFont,
                                    selectedPriceSize = selectedPriceSize,
                                    selectedColorStyle = selectedColorStyle,
                                    selectedTheme = selectedTheme,
                                    selectedTransparentTextColor = selectedTransparentTextColor,
                                    price = if (price > 0.0) price else 62884.21,
                                    percentageChange = if (price > 0.0) percentageChange else 2.03,
                                    currency = if (currency.isNotBlank()) currency else "USD",
                                    intervalLabelResId = if (intervalLabelResId != 0) intervalLabelResId else R.string.interval_7d,
                                    sparklinePrices = sparklinePrices
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Pixel-style Interactive Indicator Dots
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val activeColor = when {
                                isTransparent && isDarkWallpaper -> Color.White
                                isTransparent -> Color(0xFF1C1F26)
                                else -> MaterialTheme.colorScheme.primary
                            }
                            val inactiveColor = when {
                                isTransparent && isDarkWallpaper -> Color.White.copy(alpha = 0.35f)
                                isTransparent -> Color(0xFF1C1F26).copy(alpha = 0.28f)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            }

                            repeat(PreviewWidgetType.entries.size) { pageIndex ->
                                Box(
                                    modifier = Modifier
                                        .height(20.dp)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(pageIndex)
                                            }
                                        }
                                        .padding(horizontal = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .layout { measurable, _ ->
                                                val scrollPosition = pagerState.currentPage + pagerState.currentPageOffsetFraction
                                                val distance = kotlin.math.abs(scrollPosition - pageIndex)
                                                val progress = (1f - distance).coerceIn(0f, 1f)
                                                val widthPx = lerp(6.dp, 18.dp, progress).roundToPx()
                                                val heightPx = 6.dp.roundToPx()
                                                val placeable = measurable.measure(
                                                    Constraints.fixed(widthPx, heightPx)
                                                )
                                                layout(widthPx, heightPx) {
                                                    placeable.placeRelative(0, 0)
                                                }
                                            }
                                            .drawBehind {
                                                val scrollPosition = pagerState.currentPage + pagerState.currentPageOffsetFraction
                                                val distance = kotlin.math.abs(scrollPosition - pageIndex)
                                                val progress = (1f - distance).coerceIn(0f, 1f)
                                                val dotColor = lerp(inactiveColor, activeColor, progress)
                                                val radius = size.height / 2f
                                                drawRoundRect(
                                                    color = dotColor,
                                                    cornerRadius = CornerRadius(radius, radius)
                                                )
                                            }
                                    )
                                }
                            }
                        }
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

                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    SectionHeader(
                        title = stringResource(R.string.widget_font),
                        top = true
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

                if (selectedColorStyle == WidgetColorStyle.TRANSPARENT) {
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
                        onSave(
                            selectedFont,
                            selectedPriceSize,
                            selectedColorStyle,
                            selectedTheme,
                            selectedTransparentTextColor
                        )
                    },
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

private val MINIMAL_PREVIEW_WIDTH = 208.dp
private val MINIMAL_PREVIEW_HEIGHT = 108.dp

private val CHART_PREVIEW_WIDTH = 180.dp
private val CHART_PREVIEW_HEIGHT = 184.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@SuppressLint("DiscouragedApi", "LocalContextResourcesRead")
@Composable
private fun GlanceWidgetPreviewCard(
    selectedWidgetType: PreviewWidgetType,
    selectedFont: WidgetFont,
    selectedPriceSize: WidgetPriceSize,
    selectedColorStyle: WidgetColorStyle,
    selectedTheme: WidgetTheme,
    selectedTransparentTextColor: WidgetTransparentTextColor,
    price: Double,
    percentageChange: Double,
    currency: String,
    @StringRes intervalLabelResId: Int,
    sparklinePrices: List<Double>
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val isSystemDark = isSystemInDarkTheme()

    val isPreviewDark = if (selectedColorStyle == WidgetColorStyle.TRANSPARENT) {
        selectedTransparentTextColor == WidgetTransparentTextColor.LIGHT
    } else {
        when (selectedTheme) {
            WidgetTheme.LIGHT -> false
            WidgetTheme.DARK -> true
            WidgetTheme.SYSTEM -> isSystemDark
        }
    }

    val themedContext = remember(context, configuration, isPreviewDark) {
        val uiModeNight = if (isPreviewDark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        val config = Configuration(configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or uiModeNight
        }
        val configContext = context.createConfigurationContext(config)
        val themeResId = if (isPreviewDark) android.R.style.Theme_DeviceDefault else android.R.style.Theme_DeviceDefault_Light
        ContextThemeWrapper(configContext, themeResId)
    }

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

    val widgetState = remember(
        selectedFont,
        selectedPriceSize,
        selectedColorStyle,
        selectedTheme,
        selectedTransparentTextColor,
        price,
        percentageChange,
        currency,
        intervalLabelResId,
        sparklinePrices
    ) {
        PriceWidgetState.Available(
            price = price,
            changePercentage = percentageChange,
            intervalLabelResId = intervalLabelResId,
            currency = currency,
            fontKey = selectedFont.key,
            priceSizeKey = selectedPriceSize.key,
            colorStyleKey = selectedColorStyle.key,
            themeKey = selectedTheme.key,
            transparentTextColorKey = selectedTransparentTextColor.key,
            sparklinePrices = if (intervalLabelResId == R.string.interval_30d) emptyList() else if (sparklinePrices.isNotEmpty()) sparklinePrices else PLACEHOLDER_SPARKLINE_PRICES
        )
    }

    val (previewWidth, previewHeight) = when (selectedWidgetType) {
        PreviewWidgetType.PRICE -> Pair(MINIMAL_PREVIEW_WIDTH, MINIMAL_PREVIEW_HEIGHT)
        PreviewWidgetType.CHART -> Pair(CHART_PREVIEW_WIDTH, CHART_PREVIEW_HEIGHT)
    }

    val remoteViews by produceState<RemoteViews?>(initialValue = null, widgetState, themedContext, selectedWidgetType) {
        value = try {
            when (selectedWidgetType) {
                PreviewWidgetType.PRICE -> {
                    PriceWidget().compose(
                        context = themedContext,
                        size = DpSize(previewWidth, previewHeight),
                        state = widgetState
                    )
                }
                PreviewWidgetType.CHART -> {
                    ChartPriceWidget().compose(
                        context = themedContext,
                        size = DpSize(previewWidth, previewHeight),
                        state = widgetState
                    )
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    Box(
        contentAlignment = Alignment.Center
    ) {
        val currentViews = remoteViews
        if (currentViews != null) {
            val isTransparent = selectedColorStyle == WidgetColorStyle.TRANSPARENT
            val dashedOutlineColor = if (selectedTransparentTextColor == WidgetTransparentTextColor.LIGHT) {
                Color.White.copy(alpha = 0.32f)
            } else {
                Color.Black.copy(alpha = 0.24f)
            }
            Box(
                modifier = Modifier
                    .width(previewWidth)
                    .height(previewHeight)
            ) {
                key(isPreviewDark, selectedWidgetType) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(widgetShape),
                        factory = { _ ->
                            val frameLayout = FrameLayout(themedContext)
                            val inflated = currentViews.apply(themedContext, frameLayout)
                            if (inflated != null) {
                                frameLayout.addView(inflated)
                            }
                            frameLayout
                        },
                        update = { frameLayout ->
                            frameLayout.removeAllViews()
                            val inflated = currentViews.apply(themedContext, frameLayout)
                            if (inflated != null) {
                                frameLayout.addView(inflated)
                            }
                        }
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isTransparent) {
                                Modifier.drawBehind {
                                    val cornerPx = widgetCornerRadius.toPx()
                                    drawRoundRect(
                                        color = dashedOutlineColor,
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
                            } else {
                                Modifier.border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    shape = widgetShape
                                )
                            }
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .width(previewWidth)
                    .height(previewHeight),
                contentAlignment = Alignment.Center
            ) {
                LoadingIndicator(
                    modifier = Modifier.size(32.dp),
                    polygons = LoadingIndicatorDefaults.IndeterminateIndicatorPolygons
                )
            }
        }
    }
}
