package com.jcoronado.minimalbitcoinwidget.widgets.glance

import android.appwidget.AppWidgetManager
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.os.BundleCompat
import com.jcoronado.minimalbitcoinwidget.screens.PreviewWidgetType

object WidgetPreviewSizeUtils {

    val DEFAULT_PRICE_PREVIEW_SIZE = DpSize(208.dp, 108.dp)
    val DEFAULT_CHART_PREVIEW_SIZE = DpSize(180.dp, 184.dp)
    val DEFAULT_SHAPE_PREVIEW_SIZE = DpSize(160.dp, 160.dp)
    val MICRO_SHAPE_PREVIEW_SIZE = DpSize(88.dp, 88.dp)

    /**
     * Reads the widget's actual placed portrait dimensions (in dp) from [AppWidgetManager.getAppWidgetOptions].
     * Returns null when the launcher has not reported valid non-zero bounds yet (e.g., initial API 30 placement).
     */
    fun extractPlacedSize(options: Bundle?): DpSize? {
        if (options == null) return null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val sizes = BundleCompat.getParcelableArrayList(
                options,
                AppWidgetManager.OPTION_APPWIDGET_SIZES,
                SizeF::class.java
            )
            val validSize = sizes
                ?.filter { it.width > 0f && it.height > 0f }
                ?.maxByOrNull { it.height }
            if (validSize != null) {
                return DpSize(validSize.width.dp, validSize.height.dp)
            }
        }

        val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val maxHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        return if (minWidth > 0 && maxHeight > 0) {
            DpSize(minWidth.dp, maxHeight.dp)
        } else {
            null
        }
    }

    /**
     * Clamps a placed widget's real dimensions to fit inside the preview stage while preserving
     * [ChartPriceWidget]'s responsive layout breakpoints (240dp width / 120dp height).
     */
    fun resolvePreviewSize(
        widgetType: PreviewWidgetType,
        placedSize: DpSize?,
        maxStageWidth: Dp = 320.dp,
        maxStageHeight: Dp = 184.dp
    ): DpSize {
        val defaultSize = when (widgetType) {
            PreviewWidgetType.PRICE -> DEFAULT_PRICE_PREVIEW_SIZE
            PreviewWidgetType.CHART -> DEFAULT_CHART_PREVIEW_SIZE
            PreviewWidgetType.SHAPE -> DEFAULT_SHAPE_PREVIEW_SIZE
        }

        if (placedSize == null || placedSize.width <= 0.dp || placedSize.height <= 0.dp) {
            return defaultSize
        }

        val safeMaxWidth = maxStageWidth.coerceAtLeast(140.dp)
        val safeMaxHeight = maxStageHeight.coerceAtLeast(88.dp)

        return when (widgetType) {
            PreviewWidgetType.PRICE -> {
                val width = placedSize.width.coerceIn(160.dp, safeMaxWidth)
                val height = placedSize.height.coerceIn(88.dp, safeMaxHeight.coerceAtMost(124.dp))
                DpSize(width, height)
            }
            PreviewWidgetType.CHART -> {
                val wideBp = WidgetLayoutSpec.chartWideBreakpoint
                val tallBp = WidgetLayoutSpec.chartTallBreakpoint
                val isWide = placedSize.width >= wideBp
                val isTall = placedSize.height >= tallBp

                val width = if (isWide && safeMaxWidth >= wideBp) {
                    placedSize.width.coerceIn(wideBp, safeMaxWidth)
                } else {
                    placedSize.width.coerceIn(140.dp, safeMaxWidth.coerceAtMost(wideBp - 4.dp))
                }

                val height = if (isTall && safeMaxHeight >= tallBp) {
                    placedSize.height.coerceIn(tallBp, safeMaxHeight)
                } else {
                    placedSize.height.coerceIn(68.dp, safeMaxHeight.coerceAtMost(tallBp - 4.dp))
                }

                DpSize(width, height)
            }
            PreviewWidgetType.SHAPE -> {
                val placedSide = minOf(placedSize.width, placedSize.height)
                val maxSquareSide = minOf(safeMaxWidth, safeMaxHeight)
                val standardBp = WidgetLayoutSpec.shapeStandardBreakpoint
                val side = if (placedSide >= standardBp && maxSquareSide >= standardBp) {
                    placedSide.coerceIn(standardBp, maxSquareSide.coerceAtMost(176.dp))
                } else {
                    placedSide.coerceIn(72.dp, maxSquareSide.coerceAtMost(standardBp - 4.dp))
                }
                DpSize(side, side)
            }
        }
    }
}
