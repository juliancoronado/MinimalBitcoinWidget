package com.jcoronado.minimalbitcoinwidget.widgets.glance

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.util.LruCache
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.Shape
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.TransformResult
import androidx.graphics.shapes.rectangle
import com.jcoronado.minimalbitcoinwidget.classes.WidgetShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Single source of truth for Material 3 Expressive [WidgetShape] geometries shared by
 * [ShapePriceWidget] (off-screen Glance mask bitmaps) and Compose previews/chips
 * ([com.jcoronado.minimalbitcoinwidget.ui.components.LiveWidgetPreview] and
 * [com.jcoronado.minimalbitcoinwidget.screens.CustomizeWidgetScreen]).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object ShapeGeometryUtils {

    private const val MASK_CACHE_MAX_ENTRIES = 16
    private val maskCache = object : LruCache<String, Bitmap>(MASK_CACHE_MAX_ENTRIES) {}

    private const val DEFAULT_SQUARE_CORNER_FRACTION = 0.175f

    private val circlePolygon: RoundedPolygon by lazy {
        normalizeToExactBounds(MaterialShapes.Circle)
    }

    private val roundedSquarePolygon: RoundedPolygon by lazy {
        buildRoundedSquarePolygon(DEFAULT_SQUARE_CORNER_FRACTION)
    }

    private fun buildRoundedSquarePolygon(cornerRadiusFraction: Float): RoundedPolygon {
        val clampedRadius = cornerRadiusFraction.coerceIn(0.05f, 0.45f)
        return normalizeToExactBounds(
            RoundedPolygon.rectangle(
                width = 1.0f,
                height = 1.0f,
                rounding = CornerRounding(radius = clampedRadius)
            )
        )
    }

    private val diagonalPillPolygon: RoundedPolygon by lazy {
        val radians = -45.0 * PI / 180.0
        val cosA = cos(radians).toFloat()
        val sinA = sin(radians).toFloat()
        // Plump stadium/capsule (~1.32:1 ratio) tilted -45° (bottom-left to top-right),
        // matching the Pixel Weather diagonal pill silhouette while preserving interior room.
        val base = RoundedPolygon.rectangle(
            width = 1.0f,
            height = 0.76f,
            rounding = CornerRounding(radius = 0.38f)
        )
        val rotated = base.transformed { x, y ->
            TransformResult(
                x * cosA - y * sinA,
                x * sinA + y * cosA
            )
        }
        normalizeToExactBounds(rotated)
    }

    private val cookie4Polygon: RoundedPolygon by lazy {
        normalizeToExactBounds(MaterialShapes.Cookie4Sided)
    }

    private val cookie9Polygon: RoundedPolygon by lazy {
        normalizeToExactBounds(MaterialShapes.Cookie9Sided)
    }

    /**
     * Normalizes [polygon] uniformly into `[0, 1] x [0, 1]` using its **exact** cubic curve
     * bounds (`approximate = false`) rather than Bezier control-point bounds, guaranteeing
     * that every shape touches at least two opposing edges of its widget bounds (Android WL-1.1).
     */
    private fun normalizeToExactBounds(polygon: RoundedPolygon): RoundedPolygon {
        val bounds = FloatArray(4)
        polygon.calculateBounds(bounds, approximate = false)
        val width = (bounds[2] - bounds[0]).coerceAtLeast(1e-4f)
        val height = (bounds[3] - bounds[1]).coerceAtLeast(1e-4f)
        val scale = 1f / maxOf(width, height)
        val offsetX = (1f - width * scale) * 0.5f - bounds[0] * scale
        val offsetY = (1f - height * scale) * 0.5f - bounds[1] * scale
        return polygon.transformed { x, y ->
            TransformResult(
                x * scale + offsetX,
                y * scale + offsetY
            )
        }
    }

    private val composeShapes: Map<WidgetShape, Shape> by lazy {
        WidgetShape.entries.associateWith { shape ->
            val polygon = polygonFor(shape)
            GenericShape { size, _ ->
                addPolygonToComposePath(this, polygon, size.width, size.height)
            }
        }
    }

    private val morphCache = mutableMapOf<String, Morph>()

    /**
     * Returns a cached [Morph] between [from] and [to] normalized [RoundedPolygon]s.
     * When either endpoint is [WidgetShape.ROUNDED_SQUARE], [squareCornerFraction] controls
     * its corner radius fraction so the morph matches the device's native widget corner radius.
     */
    fun morphBetween(
        from: WidgetShape,
        to: WidgetShape,
        squareCornerFraction: Float = DEFAULT_SQUARE_CORNER_FRACTION
    ): Morph {
        val quantizedCorner = (squareCornerFraction.coerceIn(0.05f, 0.45f) * 100f).toInt()
        val key = "${from.key}_${to.key}_$quantizedCorner"
        return synchronized(morphCache) {
            morphCache.getOrPut(key) {
                val startPoly = if (from == WidgetShape.ROUNDED_SQUARE) {
                    buildRoundedSquarePolygon(quantizedCorner / 100f)
                } else {
                    polygonFor(from)
                }
                val endPoly = if (to == WidgetShape.ROUNDED_SQUARE) {
                    buildRoundedSquarePolygon(quantizedCorner / 100f)
                } else {
                    polygonFor(to)
                }
                Morph(startPoly, endPoly)
            }
        }
    }

    /**
     * Populates [path] with the morphed contour at [progress] scaled to `width x height`.
     * Rewinds [path] first so callers can reuse a single [ComposePath] across animation frames.
     */
    fun populateMorphPath(
        path: ComposePath,
        morph: Morph,
        progress: Float,
        width: Float,
        height: Float
    ) {
        path.rewind()
        var firstPoint = true
        morph.forEachCubic(progress) { cubic ->
            if (firstPoint) {
                path.moveTo(cubic.anchor0X * width, cubic.anchor0Y * height)
                firstPoint = false
            }
            path.cubicTo(
                cubic.control0X * width,
                cubic.control0Y * height,
                cubic.control1X * width,
                cubic.control1Y * height,
                cubic.anchor1X * width,
                cubic.anchor1Y * height
            )
        }
        if (!firstPoint) {
            path.close()
        }
    }

    /**
     * Returns the normalized `[0, 1] x [0, 1]` [RoundedPolygon] for [shape].
     */
    fun polygonFor(shape: WidgetShape): RoundedPolygon = when (shape) {
        WidgetShape.CIRCLE -> circlePolygon
        WidgetShape.ROUNDED_SQUARE -> roundedSquarePolygon
        WidgetShape.DIAGONAL_PILL -> diagonalPillPolygon
        WidgetShape.COOKIE_4 -> cookie4Polygon
        WidgetShape.COOKIE_9 -> cookie9Polygon
    }

    /**
     * Returns a Jetpack Compose [Shape] backed by the exact same [RoundedPolygon] used by Glance.
     */
    fun toComposeShape(shape: WidgetShape): Shape {
        return composeShapes[shape] ?: composeShapes.getValue(WidgetShape.DEFAULT)
    }

    /**
     * Returns the fractional horizontal/vertical safe-area inset for content inside [shape]
     * so text never crowds curved, diagonal, or scalloped edges.
     */
    fun contentSafeInsetFraction(shape: WidgetShape): Float = when (shape) {
        WidgetShape.ROUNDED_SQUARE -> 0.07f
        WidgetShape.CIRCLE -> 0.09f
        WidgetShape.COOKIE_4 -> 0.10f
        WidgetShape.COOKIE_9 -> 0.10f
        WidgetShape.DIAGONAL_PILL -> 0.08f
    }

    /**
     * Renders an anti-aliased solid-white polygon mask [Bitmap] (transparent exterior) of size
     * `sizePx x sizePx` for tinting via Glance's `ColorFilter.tint(ColorProvider)`.
     * Results are cached in an [LruCache] keyed by `(shape, sizePx)`.
     */
    fun createShapeMaskBitmap(shape: WidgetShape, sizePx: Int): Bitmap {
        val clampedSize = sizePx.coerceIn(32, 1024)
        val cacheKey = "${shape.key}_$clampedSize"
        synchronized(maskCache) {
            maskCache.get(cacheKey)?.let { cached ->
                if (!cached.isRecycled) return cached
            }
        }

        val bitmap = Bitmap.createBitmap(clampedSize, clampedSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val inset = 0.5f
        val drawSize = (clampedSize - 2f * inset).coerceAtLeast(1f)
        val path = buildAndroidPath(polygonFor(shape), drawSize, drawSize, inset, inset)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }
        canvas.drawPath(path, paint)

        synchronized(maskCache) {
            maskCache.put(cacheKey, bitmap)
        }
        return bitmap
    }

    private fun buildAndroidPath(
        polygon: RoundedPolygon,
        width: Float,
        height: Float,
        offsetX: Float = 0f,
        offsetY: Float = 0f
    ): AndroidPath {
        val path = AndroidPath()
        val cubics = polygon.cubics
        if (cubics.isEmpty()) return path
        val first = cubics.first()
        path.moveTo(offsetX + first.anchor0X * width, offsetY + first.anchor0Y * height)
        for (cubic in cubics) {
            path.cubicTo(
                offsetX + cubic.control0X * width,
                offsetY + cubic.control0Y * height,
                offsetX + cubic.control1X * width,
                offsetY + cubic.control1Y * height,
                offsetX + cubic.anchor1X * width,
                offsetY + cubic.anchor1Y * height
            )
        }
        path.close()
        return path
    }

    private fun addPolygonToComposePath(
        path: ComposePath,
        polygon: RoundedPolygon,
        width: Float,
        height: Float
    ) {
        val cubics = polygon.cubics
        if (cubics.isEmpty()) return
        val first = cubics.first()
        path.moveTo(first.anchor0X * width, first.anchor0Y * height)
        for (cubic in cubics) {
            path.cubicTo(
                cubic.control0X * width,
                cubic.control0Y * height,
                cubic.control1X * width,
                cubic.control1Y * height,
                cubic.anchor1X * width,
                cubic.anchor1Y * height
            )
        }
        path.close()
    }
}
