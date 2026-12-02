package com.example.apex.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.apex.R
import com.example.apex.data.TripEntity
import com.example.apex.data.WaypointEntity
import com.example.apex.tracking.SpeedMath
import com.example.apex.ui.theme.AppTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot

/**
 * Strava-style route highlight: the trip's shape as soft glowing line-art on a
 * gradient canvas with the headline stats. Fully offline, shared through the
 * Android share sheet (see [TripDetailScreen]).
 *
 * The art follows the selected [AppTheme] and preserves geographic truth:
 * the projection is north-up (east = right, north = up) with a uniform scale
 * and latitude correction, so bearings/angles match the map exactly.
 */
object TripHighlight {

    /** Colors per app theme so the share card matches the active style. */
    private data class HighlightPalette(
        val bgTop: Int,
        val bgBottom: Int,
        val routeFrom: Int,
        val routeTo: Int,
        val endDotColor: Int,
        val textColor: Int,
        val subTextColor: Int,
    )

    private fun paletteFor(theme: AppTheme): HighlightPalette = when (theme) {
        AppTheme.MINIMAL_VINTAGE -> HighlightPalette(
            bgTop = Color.rgb(250, 239, 223), bgBottom = Color.rgb(243, 224, 201),
            routeFrom = Color.rgb(232, 87, 46), routeTo = Color.rgb(176, 48, 18),
            endDotColor = Color.rgb(192, 57, 43),
            textColor = Color.rgb(45, 33, 23), subTextColor = Color.rgb(138, 116, 98),
        )
        AppTheme.RETRO_FUTURE -> HighlightPalette(
            bgTop = Color.rgb(10, 8, 8), bgBottom = Color.rgb(30, 16, 11),
            routeFrom = Color.rgb(255, 106, 61), routeTo = Color.rgb(194, 51, 27),
            endDotColor = Color.rgb(255, 59, 48),
            textColor = Color.rgb(234, 217, 199), subTextColor = Color.rgb(176, 151, 132),
        )
        AppTheme.SKEUOMORPH -> HighlightPalette(
            bgTop = Color.rgb(226, 231, 240), bgBottom = Color.rgb(203, 211, 224),
            routeFrom = Color.rgb(255, 107, 61), routeTo = Color.rgb(224, 75, 34),
            endDotColor = Color.rgb(229, 72, 77),
            textColor = Color.rgb(42, 52, 80), subTextColor = Color.rgb(106, 117, 144),
        )
        else -> HighlightPalette( // APEX_GREEN
            bgTop = Color.rgb(12, 17, 31), bgBottom = Color.rgb(24, 31, 54),
            routeFrom = Color.rgb(63, 232, 160), routeTo = Color.rgb(14, 159, 110),
            endDotColor = Color.rgb(255, 69, 58),
            textColor = Color.WHITE, subTextColor = Color.rgb(148, 158, 180),
        )
    }

    /** Fonts per theme: [headline] for big text, [label] for small labels. */
    private data class RenderFonts(
        val headline: Typeface,
        val label: Typeface,
        val syntheticBold: Boolean = false,
    )

    private fun fontsFor(theme: AppTheme, context: Context?): RenderFonts = when (theme) {
        AppTheme.MINIMAL_VINTAGE -> RenderFonts(
            headline = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD),
            label = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD),
        )
        AppTheme.RETRO_FUTURE -> {
            val head =
                context?.let { ResourcesCompat.getFont(it, R.font.pixelify_700) }
                ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val small =
                context?.let { ResourcesCompat.getFont(it, R.font.pixelify_600) }
                ?: head
            RenderFonts(headline = head, label = small)
        }
        AppTheme.SKEUOMORPH -> {
            val geo =
                context?.let { ResourcesCompat.getFont(it, R.font.geo) }
                ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            // Geo ships a single weight; let Canvas synthesize the bold look.
            RenderFonts(headline = geo, label = geo, syntheticBold = true)
        }
        else -> RenderFonts( // APEX_GREEN
            headline = Typeface.create(Typeface.DEFAULT, Typeface.BOLD),
            label = Typeface.create(Typeface.DEFAULT, Typeface.BOLD),
        )
    }

    /** Renders the highlight, or null when the trip has no usable route shape. */
    fun render(
        trip: TripEntity,
        waypoints: List<WaypointEntity>,
        theme: AppTheme = AppTheme.APEX_GREEN,
        context: Context? = null,
        sizePx: Int = 1080,
    ): Bitmap? {
        if (waypoints.size < 2) return null

        val pal = paletteFor(theme)
        val fonts = fontsFor(theme, context)
        val s = sizePx / 1080f
        val size = sizePx.toFloat()
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val routeColor = pal.routeFrom

        // ---- Soft vertical gradient background
        canvas.drawRect(
            0f, 0f, size, size,
            Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 0f, size,
                    pal.bgTop, pal.bgBottom,
                    Shader.TileMode.CLAMP,
                )
            },
        )

        // ---- Project the route (north-up: east = +x, north = -y)
        val latMin = waypoints.minOf { it.lat }
        val latMax = waypoints.maxOf { it.lat }
        val lngMin = waypoints.minOf { it.lng }
        val lngMax = waypoints.maxOf { it.lng }
        val cosLat = cos(Math.toRadians((latMin + latMax) / 2)).coerceIn(0.2, 1.0)
        val xs = waypoints.map { (it.lng - lngMin) * cosLat }
        val ys = waypoints.map { it.lat - latMin }
        val spanX = (xs.max() - xs.min()).coerceAtLeast(1e-9)
        val spanY = (ys.max() - ys.min()).coerceAtLeast(1e-9)

        val margin = 64f * s
        val boxT = 170f * s
        val boxB = 660f * s
        val scale = minOf((sizePx - 2 * margin) / spanX, (boxB - boxT) / spanY).toDouble()
        val offX = margin + ((sizePx - 2 * margin) - spanX * scale).toFloat() / 2f
        val offY = boxT + ((boxB - boxT) - spanY * scale).toFloat() / 2f
        fun px(i: Int): Float = (offX + (xs[i] - xs.min()) * scale).toFloat()
        fun py(i: Int): Float = (offY + (spanY - ys[i]) * scale).toFloat()

        // ---- Ambient glow behind the route for depth
        val pxs = waypoints.indices.map { px(it) }
        val pys = waypoints.indices.map { py(it) }
        val cx = pxs.average().toFloat()
        val cy = pys.average().toFloat()
        val spread = hypot(pxs.max() - pxs.min(), pys.max() - pys.min()) * 0.8f + 1f
        canvas.drawRect(
            0f, 0f, size, size,
            Paint().apply {
                shader = RadialGradient(
                    cx, cy, spread,
                    withAlpha(routeColor, 42), withAlpha(routeColor, 0),
                    Shader.TileMode.CLAMP,
                )
            },
        )

        // ---- Smooth path: quadratic curves through segment midpoints
        val path = Path()
        path.moveTo(px(0), py(0))
        for (i in 1 until waypoints.size - 1) {
            val currentX = px(i)
            val currentY = py(i)
            val nextX = px(i + 1)
            val nextY = py(i + 1)
            if (currentX == nextX && currentY == nextY) continue
            path.quadTo(currentX, currentY, (currentX + nextX) / 2f, (currentY + nextY) / 2f)
        }
        path.lineTo(px(waypoints.size - 1), py(waypoints.size - 1))

        // ---- Outer glow: two blurred strokes
        val glowStep1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = withAlpha(routeColor, 90)
            strokeWidth = 30f * s
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            maskFilter = BlurMaskFilter(22f * s, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawPath(path, glowStep1)
        val glowStep2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = withAlpha(routeColor, 60)
            strokeWidth = 58f * s
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            maskFilter = BlurMaskFilter(40f * s, BlurMaskFilter.Blur.OUTER)
        }
        canvas.drawPath(path, glowStep2)

        // ---- Main stroke: gradient along the route's bounding box
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 14f * s
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            shader = LinearGradient(
                pxs.min().toFloat(), pys.min().toFloat(),
                pxs.max().toFloat(), pys.max().toFloat(),
                routeColor, pal.routeTo,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawPath(path, stroke)

        // ---- Start (accent) / end (red-ish) dots with halos
        fun dot(x: Float, y: Float, dotColor: Int) {
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = withAlpha(Color.WHITE, 235)
                strokeWidth = 4.5f * s
            }
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dotColor }
            val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = dotColor
                alpha = 40
                maskFilter = BlurMaskFilter(10f * s, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawCircle(x, y, 17f * s, halo)
            canvas.drawCircle(x, y, 13f * s, fill)
            canvas.drawCircle(x, y, 13f * s, ring)
        }
        dot(px(0), py(0), routeColor)
        dot(px(waypoints.size - 1), py(waypoints.size - 1), pal.endDotColor)

        // ---- True-north compass (N with an up needle), under the date
        val comp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.subTextColor }
        val needleX = margin + 8f * s
        val triTop = 128f * s
        val triBase = 140f * s
        val needlePath = Path().apply {
            moveTo(needleX, triTop)
            lineTo(needleX - 7f * s, triBase)
            lineTo(needleX + 7f * s, triBase)
            close()
        }
        canvas.drawPath(needlePath, comp)
        comp.typeface = fonts.label
        comp.textSize = 24f * s
        canvas.drawText("N", margin, 168f * s, comp)

        // ---- Header: date (left) + brand (right)
        val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.headline
            isFakeBoldText = fonts.syntheticBold
        }
        bold.textSize = 38f * s
        bold.color = pal.subTextColor
        canvas.drawText(
            SimpleDateFormat("EEE, MMM d yyyy", Locale.getDefault()).format(Date(trip.startedAtMs)),
            64f * s,
            112f * s,
            bold,
        )
        bold.textAlign = Paint.Align.RIGHT
        bold.color = routeColor
        canvas.drawText("APEX", sizePx - 64f * s, 112f * s, bold)
        bold.textAlign = Paint.Align.LEFT

        // ---- Stats row
        val stats = listOf(
            "DISTANCE" to SpeedMath.formatDistance(trip.distanceMeters),
            "TIME" to SpeedMath.formatDuration(trip.durationMs),
            "AVG" to String.format(Locale.US, "%.1f", trip.avgMovingKmh),
            "TOP" to String.format(Locale.US, "%.1f", trip.maxSpeedKmh),
        )
        val colW = (sizePx - 2 * margin) / 4f
        val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = routeColor
            strokeWidth = 6f * s
        }
        canvas.drawLine(margin, 724f * s, margin + 64f * s, 724f * s, tick)
        bold.textSize = 28f * s
        bold.color = pal.subTextColor
        stats.forEachIndexed { i, (label, _) ->
            canvas.drawText(label, margin + i * colW, 776f * s, bold)
        }
        bold.textSize = 46f * s
        bold.color = pal.textColor
        stats.forEachIndexed { i, (_, value) ->
            canvas.drawText(value, margin + i * colW, 840f * s, bold)
        }
        bold.textSize = 26f * s
        bold.color = pal.subTextColor
        bold.textAlign = Paint.Align.RIGHT
        canvas.drawText("km/h", sizePx - margin, 840f * s, bold)
        bold.textAlign = Paint.Align.LEFT

        // ---- Footer
        bold.textSize = 28f * s
        bold.color = pal.subTextColor
        canvas.drawText("Recorded with Apex", margin, sizePx - 56f * s, bold)
        bold.textAlign = Paint.Align.RIGHT
        canvas.drawText("${waypoints.size} GPS points", sizePx - margin, sizePx - 56f * s, bold)
        bold.textAlign = Paint.Align.LEFT

        return bitmap
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        (alpha shl 24) or (color and 0x00FFFFFF)
}
