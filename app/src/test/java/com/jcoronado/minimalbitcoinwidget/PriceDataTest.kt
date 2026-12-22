package com.jcoronado.minimalbitcoinwidget

import com.jcoronado.minimalbitcoinwidget.classes.PriceData
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for PriceData.
 */
class PriceDataTest {

    private val priceData = PriceData(
        currentPrice = 90000.0,
        priceChangePercentage24h = 1.5,
        priceChangePercentage7d = -5.2,
        priceChangePercentage30d = 12.8
    )

    @Test
    fun `getPercentageForInterval with index 0 returns 24h change`() {
        val result = priceData.getPercentageForInterval(0)
        assertEquals(1.5, result, 0.0)
    }

    @Test
    fun `getPercentageForInterval with index 1 returns 7d change`() {
        val result = priceData.getPercentageForInterval(1)
        assertEquals(-5.2, result, 0.0)
    }

    @Test
    fun `getPercentageForInterval with index 2 returns 30d change`() {
        val result = priceData.getPercentageForInterval(2)
        assertEquals(12.8, result, 0.0)
    }

    @Test
    fun `getPercentageForInterval with invalid index returns 7d change default`() {
        val resultUnder = priceData.getPercentageForInterval(-1)
        assertEquals(-5.2, resultUnder, 0.0)

        val resultOver = priceData.getPercentageForInterval(3)
        assertEquals(-5.2, resultOver, 0.0)
    }

    @Test
    fun `getSparklineForInterval returns expected sliced lists for 24h 7d and 30d`() {
        val mockPrices = List(168) { i -> 50000.0 + i }
        val sparklineData = priceData.copy(
            sparklineIn7d = PriceData.SparklineData(prices = mockPrices)
        )

        // 24h (index 0) returns last 25 points
        val sparkline24h = sparklineData.getSparklineForInterval(0)
        assertEquals(25, sparkline24h.size)
        assertEquals(priceData.currentPrice, sparkline24h.last(), 0.001)

        // 7d (index 1) returns full 168 points
        val sparkline7d = sparklineData.getSparklineForInterval(1)
        assertEquals(168, sparkline7d.size)

        // 30d (index 2) returns empty list when sparklineIn30d is null
        val sparkline30d = sparklineData.getSparklineForInterval(2)
        assertEquals(0, sparkline30d.size)

        // 30d (index 2) returns populated 30d points when sparklineIn30d is provided
        val mock30dPrices = List(180) { i -> 45000.0 + i }
        val sparklineDataWith30d = sparklineData.copy(
            sparklineIn30d = PriceData.SparklineData(prices = mock30dPrices)
        )
        val populated30d = sparklineDataWith30d.getSparklineForInterval(2)
        assertEquals(180, populated30d.size)
        assertEquals(priceData.currentPrice, populated30d.last(), 0.001)
        assertEquals(priceData.currentPrice / 1.128, populated30d.first(), 0.001)

        // invalid index returns full 168 points (7d default)
        val sparklineInvalid = sparklineData.getSparklineForInterval(-1)
        assertEquals(168, sparklineInvalid.size)
    }

    @Test
    fun `TimeInterval fromValue returns matching interval and defaults to DAYS_7`() {
        assertEquals(com.jcoronado.minimalbitcoinwidget.utils.TimeInterval.HOURS_24, com.jcoronado.minimalbitcoinwidget.utils.TimeInterval.fromValue(0))
        assertEquals(com.jcoronado.minimalbitcoinwidget.utils.TimeInterval.DAYS_7, com.jcoronado.minimalbitcoinwidget.utils.TimeInterval.fromValue(1))
        assertEquals(com.jcoronado.minimalbitcoinwidget.utils.TimeInterval.DAYS_30, com.jcoronado.minimalbitcoinwidget.utils.TimeInterval.fromValue(2))
        assertEquals(com.jcoronado.minimalbitcoinwidget.utils.TimeInterval.DAYS_7, com.jcoronado.minimalbitcoinwidget.utils.TimeInterval.fromValue(-1))
        assertEquals(com.jcoronado.minimalbitcoinwidget.utils.TimeInterval.DAYS_7, com.jcoronado.minimalbitcoinwidget.utils.TimeInterval.fromValue(99))
    }

    @Test
    fun `getSparklineForInterval with negative 24h change ensures end price is lower than start price with full slope`() {
        // Raw prices increase from 60000 to 65000 (going UP)
        val rawPrices = List(168) { i -> 60000.0 + (i * 30.0) }
        val testData = PriceData(
            currentPrice = 63494.88,
            priceChangePercentage24h = -0.30, // -0.3% net change
            priceChangePercentage7d = 1.0,
            priceChangePercentage30d = 5.0,
            sparklineIn7d = PriceData.SparklineData(prices = rawPrices)
        )

        val sparkline = testData.getSparklineForInterval(0)
        val expectedStart = 63494.88 / (1.0 - 0.003)

        assertEquals(25, sparkline.size)
        assertEquals(63494.88, sparkline.last(), 0.001)
        assertEquals(expectedStart, sparkline.first(), 0.001)
        org.junit.Assert.assertTrue("Right end of negative trendline must be lower than left end", sparkline.last() < sparkline.first())
    }

    @Test
    fun `getSparklineForInterval with positive 24h change ensures end price is higher than start price`() {
        // Raw prices decrease from 70000 to 60000 (going DOWN)
        val rawPrices = List(168) { i -> 70000.0 - (i * 60.0) }
        val testData = PriceData(
            currentPrice = 65000.00,
            priceChangePercentage24h = 5.00, // 5.0% change
            priceChangePercentage7d = 2.0,
            priceChangePercentage30d = 10.0,
            sparklineIn7d = PriceData.SparklineData(prices = rawPrices)
        )

        val sparkline = testData.getSparklineForInterval(0)
        val expectedStart = 65000.00 / 1.05

        assertEquals(25, sparkline.size)
        assertEquals(65000.00, sparkline.last(), 0.001)
        assertEquals(expectedStart, sparkline.first(), 0.001)
        org.junit.Assert.assertTrue("Right end of positive trendline must be higher than left end", sparkline.last() > sparkline.first())
    }

    @Test
    fun `getSparklineForInterval accurately scales endpoint delta proportionally to percentage change`() {
        val rawPrices = MutableList(25) { 1000.0 }
        val smallChangeData = PriceData(
            currentPrice = 1000.0,
            priceChangePercentage24h = 0.3, // 0.3%
            priceChangePercentage7d = 0.0,
            priceChangePercentage30d = 0.0,
            sparklineIn7d = PriceData.SparklineData(prices = rawPrices)
        )
        val largeChangeData = PriceData(
            currentPrice = 1000.0,
            priceChangePercentage24h = 3.0, // 3.0% (10x of 0.3%)
            priceChangePercentage7d = 0.0,
            priceChangePercentage30d = 0.0,
            sparklineIn7d = PriceData.SparklineData(prices = rawPrices)
        )

        val smallSparkline = smallChangeData.getSparklineForInterval(0)
        val largeSparkline = largeChangeData.getSparklineForInterval(0)

        val smallDelta = smallSparkline.last() - smallSparkline.first()
        val largeDelta = largeSparkline.last() - largeSparkline.first()

        // 0.3% delta should be approx 1/10th of 3.0% delta
        assertEquals(2.991, smallDelta, 0.01)
        assertEquals(29.126, largeDelta, 0.01)
        assertEquals(smallDelta * 10, largeDelta, 1.0)
    }

    @Test
    fun `getSparklineForInterval preserves intermediate price peaks and valleys`() {
        // Create a series with a prominent peak in the middle
        val rawPrices = MutableList(25) { 100.0 }
        rawPrices[12] = 150.0 // Peak in the middle

        val testData = PriceData(
            currentPrice = 100.0,
            priceChangePercentage24h = 0.0,
            priceChangePercentage7d = 0.0,
            priceChangePercentage30d = 0.0,
            sparklineIn7d = PriceData.SparklineData(prices = rawPrices)
        )

        val sparkline = testData.getSparklineForInterval(0)
        assertEquals(100.0, sparkline.first(), 0.001)
        assertEquals(100.0, sparkline.last(), 0.001)
        assertEquals(150.0, sparkline[12], 0.001)
        org.junit.Assert.assertTrue("Peak in middle must remain higher than endpoints", sparkline[12] > sparkline.first() && sparkline[12] > sparkline.last())
    }

    @Test
    fun `getSparklineForInterval with non-USD high denomination currency preserves relative peak amplitude`() {
        // Raw USD prices: baseline around 60000 with a 10% peak in the middle (66000)
        val rawPrices = MutableList(25) { 60000.0 }
        rawPrices[12] = 66000.0 // +10% peak

        // Target currency is JPY with current price of 12,000,000 and 0% 24h net change
        val testDataJpy = PriceData(
            currentPrice = 12000000.0,
            priceChangePercentage24h = 0.0,
            priceChangePercentage7d = 0.0,
            priceChangePercentage30d = 0.0,
            sparklineIn7d = PriceData.SparklineData(prices = rawPrices)
        )

        val sparklineJpy = testDataJpy.getSparklineForInterval(0)
        assertEquals(25, sparklineJpy.size)
        assertEquals(12000000.0, sparklineJpy.first(), 0.001)
        assertEquals(12000000.0, sparklineJpy.last(), 0.001)
        // Peak should be scaled proportionally by +10% to 13,200,000 JPY
        assertEquals(13200000.0, sparklineJpy[12], 0.001)
        org.junit.Assert.assertTrue(
            "JPY peak should be ~10% above baseline, not flattened",
            sparklineJpy[12] > 13000000.0
        )
    }

    @Test
    fun `getSparklineForInterval with non-positive raw baseline falls back to target baseline`() {
        val rawPrices = MutableList(25) { 0.0 }
        val testData = PriceData(
            currentPrice = 60000.0,
            priceChangePercentage24h = 0.0,
            priceChangePercentage7d = 0.0,
            priceChangePercentage30d = 0.0,
            sparklineIn7d = PriceData.SparklineData(prices = rawPrices)
        )

        val sparkline = testData.getSparklineForInterval(0)
        assertEquals(25, sparkline.size)
        assertEquals(60000.0, sparkline.first(), 0.001)
        assertEquals(60000.0, sparkline.last(), 0.001)
    }

    @Test
    fun `getSparklineForInterval handles null sparkline gracefully`() {
        val sparkline = priceData.getSparklineForInterval(0)
        assertEquals(0, sparkline.size)
    }

    @Test
    fun `getSparklineForInterval with isMock true returns mock prices for 24h and 7d and empty for 30d`() {
        val mockPrices = listOf(10.0, 20.0, 30.0, 40.0, 50.0)
        val mockData = PriceData(
            currentPrice = 52849.10,
            priceChangePercentage24h = 2.45,
            priceChangePercentage7d = 2.45,
            priceChangePercentage30d = 2.45,
            sparklineIn7d = PriceData.SparklineData(prices = mockPrices),
            isMock = true
        )

        // 24h and 7d return the intact mock prices; 30d returns empty list
        assertEquals(mockPrices, mockData.getSparklineForInterval(0))
        assertEquals(mockPrices, mockData.getSparklineForInterval(1))
        assertEquals(emptyList<Double>(), mockData.getSparklineForInterval(2))
        assertEquals(mockPrices, mockData.getSparklineForInterval(-1))
    }
}
