package com.jcoronado.minimalbitcoinwidget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.jcoronado.minimalbitcoinwidget.screens.PreviewWidgetType
import com.jcoronado.minimalbitcoinwidget.widgets.glance.ChartLayoutMode
import com.jcoronado.minimalbitcoinwidget.widgets.glance.WidgetLayoutSpec
import com.jcoronado.minimalbitcoinwidget.widgets.glance.WidgetPreviewSizeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSizeClampingTest {

    @Test
    fun `null or zero placed size falls back to default preview dimensions`() {
        val actualPrice = WidgetPreviewSizeUtils.resolvePreviewSize(PreviewWidgetType.PRICE, null)
        val actualChart = WidgetPreviewSizeUtils.resolvePreviewSize(PreviewWidgetType.CHART, DpSize(0.dp, 0.dp))

        assertEquals(208.dp, actualPrice.width)
        assertEquals(108.dp, actualPrice.height)
        assertEquals(180.dp, actualChart.width)
        assertEquals(184.dp, actualChart.height)
    }

    @Test
    fun `chart wide-slim 4x1 placement stays above 240dp width and below 120dp height`() {
        val resolved = WidgetPreviewSizeUtils.resolvePreviewSize(
            widgetType = PreviewWidgetType.CHART,
            placedSize = DpSize(340.dp, 84.dp),
            maxStageWidth = 300.dp,
            maxStageHeight = 184.dp
        )

        assertEquals(300.dp, resolved.width)
        assertEquals(84.dp, resolved.height)
        assertTrue(resolved.width >= 240.dp)
        assertTrue(resolved.height < 120.dp)
    }

    @Test
    fun `chart compact 2x1 placement stays below 240dp width and below 120dp height`() {
        val resolved = WidgetPreviewSizeUtils.resolvePreviewSize(
            widgetType = PreviewWidgetType.CHART,
            placedSize = DpSize(160.dp, 72.dp),
            maxStageWidth = 300.dp,
            maxStageHeight = 184.dp
        )

        assertEquals(160.dp, resolved.width)
        assertEquals(72.dp, resolved.height)
        assertTrue(resolved.width < 240.dp)
        assertTrue(resolved.height < 120.dp)
    }

    @Test
    fun `chart medium 2x2 placement stays below 240dp width and at least 120dp height`() {
        val resolved = WidgetPreviewSizeUtils.resolvePreviewSize(
            widgetType = PreviewWidgetType.CHART,
            placedSize = DpSize(185.dp, 210.dp),
            maxStageWidth = 300.dp,
            maxStageHeight = 184.dp
        )

        assertEquals(185.dp, resolved.width)
        assertEquals(184.dp, resolved.height)
        assertTrue(resolved.width < 240.dp)
        assertTrue(resolved.height >= 120.dp)
    }

    @Test
    fun `chart large 4x2 placement stays at least 240dp width and at least 120dp height`() {
        val resolved = WidgetPreviewSizeUtils.resolvePreviewSize(
            widgetType = PreviewWidgetType.CHART,
            placedSize = DpSize(360.dp, 240.dp),
            maxStageWidth = 320.dp,
            maxStageHeight = 184.dp
        )

        assertEquals(320.dp, resolved.width)
        assertEquals(184.dp, resolved.height)
        assertTrue(resolved.width >= 240.dp)
        assertTrue(resolved.height >= 120.dp)
    }

    @Test
    fun `price widget clamps oversized width and height cleanly`() {
        val resolved = WidgetPreviewSizeUtils.resolvePreviewSize(
            widgetType = PreviewWidgetType.PRICE,
            placedSize = DpSize(380.dp, 180.dp),
            maxStageWidth = 300.dp,
            maxStageHeight = 184.dp
        )

        assertEquals(300.dp, resolved.width)
        assertEquals(124.dp, resolved.height)
    }

    @Test
    fun `resolveChartLayoutMode maps exact breakpoint boundaries to expected modes`() {
        assertEquals(
            ChartLayoutMode.COMPACT,
            WidgetLayoutSpec.resolveChartLayoutMode(239.dp, 119.dp)
        )
        assertEquals(
            ChartLayoutMode.WIDE_SLIM,
            WidgetLayoutSpec.resolveChartLayoutMode(240.dp, 119.dp)
        )
        assertEquals(
            ChartLayoutMode.MEDIUM,
            WidgetLayoutSpec.resolveChartLayoutMode(239.dp, 120.dp)
        )
        assertEquals(
            ChartLayoutMode.LARGE,
            WidgetLayoutSpec.resolveChartLayoutMode(240.dp, 120.dp)
        )
    }
}
