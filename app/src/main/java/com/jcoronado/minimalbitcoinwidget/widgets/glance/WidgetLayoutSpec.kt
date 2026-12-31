package com.jcoronado.minimalbitcoinwidget.widgets.glance

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ChartLayoutMode {
    COMPACT,
    WIDE_SLIM,
    MEDIUM,
    LARGE
}

enum class ShapeLayoutMode {
    MICRO,
    STANDARD
}

/**
 * Shared layout tokens and responsive breakpoints consumed by [PriceWidget], [ChartPriceWidget],
 * [ShapePriceWidget], [WidgetPreviewSizeUtils], and
 * [com.jcoronado.minimalbitcoinwidget.ui.components.LiveWidgetPreview]
 * to keep real Glance widgets and the live in-app preview in visual parity.
 */
object WidgetLayoutSpec {
    // Common header & price tokens
    val headerIconSize = 14.dp
    val headerIconSpacing = 2.dp
    val priceSymbolSpacing = 2.dp

    // PriceWidget tokens
    val priceHorizontalPadding = 14.dp
    val priceVerticalPadding = 10.dp
    val priceChangeIconSize = 16.dp
    val priceChangeIconTopPadding = 2.dp
    val priceChangeIconSpacing = 4.dp

    // ChartPriceWidget responsive breakpoints
    val chartWideBreakpoint = 240.dp
    val chartTallBreakpoint = 120.dp

    // ChartPriceWidget change pill tokens
    const val chartPillFontSizeSp = 11.5f
    val chartPillCornerRadius = 10.dp
    val chartPillHorizontalPadding = 6.dp
    val chartPillVerticalPadding = 2.dp
    val chartPillIconSize = 13.dp
    val chartPillIconTopPadding = 1.dp
    val chartPillIconSpacing = 3.dp

    object Compact {
        const val priceScaleFactor = 0.95f
        const val strokeWidthDp = 2.0f
        val unavailableHorizontalPadding = 12.dp
        val unavailableVerticalPadding = 6.dp
        val unavailableGap = 3.dp
        val headerHorizontalPadding = 12.dp
        val headerTopPadding = 8.dp
        val metricGap = 2.dp
        val chartReservedHeaderHeight = 76.dp
        val chartMinHeight = 20.dp
    }

    object WideSlim {
        const val priceScaleFactor = 1.0f
        const val unavailablePriceScaleFactor = 1.15f
        const val strokeWidthDp = 2.2f
        const val chartWidthFraction = 0.52f
        val unavailableHorizontalPadding = 16.dp
        val unavailableVerticalPadding = 8.dp
        val unavailableGap = 4.dp
        val startPadding = 14.dp
        val verticalPadding = 8.dp
        val metricGap = 2.dp
    }

    object Medium {
        const val priceScaleFactor = 1.0f
        const val strokeWidthDp = 2.6f
        val unavailableHorizontalPadding = 16.dp
        val unavailableVerticalPadding = 14.dp
        val unavailableGap = 10.dp
        val headerHorizontalPadding = 14.dp
        val headerTopPadding = 12.dp
        val metricGap = 3.dp
        val chartReservedHeaderHeight = 86.dp
        val chartMinHeight = 44.dp
    }

    object Large {
        const val priceScaleFactor = 1.20f
        const val unavailablePriceScaleFactor = 1.35f
        const val strokeWidthDp = 2.6f
        val unavailableHorizontalPadding = 20.dp
        val unavailableVerticalPadding = 18.dp
        val headerHorizontalPadding = 16.dp
        val headerTopPadding = 14.dp
        val metricGap = 4.dp
        val chartReservedHeaderHeight = 76.dp
        val chartMinHeight = 48.dp
    }

    fun resolveChartLayoutMode(width: Dp, height: Dp): ChartLayoutMode = when {
        width >= chartWideBreakpoint && height >= chartTallBreakpoint -> ChartLayoutMode.LARGE
        height >= chartTallBreakpoint -> ChartLayoutMode.MEDIUM
        width >= chartWideBreakpoint -> ChartLayoutMode.WIDE_SLIM
        else -> ChartLayoutMode.COMPACT
    }

    // ShapePriceWidget responsive breakpoint (square side length)
    val shapeStandardBreakpoint = 115.dp

    object ShapeMicro {
        val iconSize = 16.dp
        val changeIconSize = 13.dp
        const val priceFontSp = 17.0f
        const val symbolFontSp = 13.5f
        const val changeFontSp = 12.0f
        val verticalGap = 2.dp
        val changeIconSpacing = 2.dp
    }

    object ShapeStandard {
        val headerIconSize = 16.dp
        val headerIconSpacing = 3.dp
        const val headerFontSp = 13.5f
        const val priceScaleFactor = 1.12f
        const val fullPriceMaxChars = 9
        val verticalGap = 6.dp
        const val pillFontSizeSp = 13.5f
        val pillCornerRadius = 12.dp
        val pillHorizontalPadding = 8.dp
        val pillVerticalPadding = 3.dp
        val pillIconSize = 15.dp
        val pillIconTopPadding = 1.dp
        val pillIconSpacing = 4.dp
    }

    fun resolveShapeLayoutMode(width: Dp, height: Dp): ShapeLayoutMode {
        val side = minOf(width, height)
        return if (side >= shapeStandardBreakpoint) {
            ShapeLayoutMode.STANDARD
        } else {
            ShapeLayoutMode.MICRO
        }
    }
}
