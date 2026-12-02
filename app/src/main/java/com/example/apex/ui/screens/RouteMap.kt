package com.example.apex.ui.screens

import android.graphics.Color
import android.graphics.Paint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.apex.BuildConfig
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

/**
 * Optional MapTiler key, injected at build time from `local.properties`
 * (`maptiler.key=...`) or `-Pmaptiler.key=...`. Never hard-code keys here.
 * When it is present the app uses MapTiler's dark style; otherwise it falls
 * back to the keyless OpenStreetMap.de server.
 */
private val maptilerKey: String = BuildConfig.MAPTILER_KEY.trim()

/** Standard OpenStreetMap style hosted by the German community server. */
val OsmStandard = XYTileSource(
    "OsmStandard",
    0,
    17,
    256,
    ".png",
    arrayOf("https://tile.openstreetmap.de/"),
    "© OpenStreetMap contributors",
)

/** MapTiler dark style — enabled when a key is supplied at build time. */
private val MapTilerDark: ITileSource? =
    if (maptilerKey.isNotBlank()) {
        XYTileSource(
            "MapTilerDark",
            0,
            18,
            256,
            ".png?key=$maptilerKey", // key rides along as a query parameter
            arrayOf("https://api.maptiler.com/maps/dataviz-dark/"),
            "© MapTiler © OpenStreetMap contributors",
        )
    } else {
        null
    }

/** Best available tile provider for the current configuration. */
fun currentTileSource(): ITileSource = MapTilerDark ?: OsmStandard

/** Attribution string matching [currentTileSource] (both providers require it). */
fun currentAttribution(): String =
    if (MapTilerDark != null) "© MapTiler © OpenStreetMap contributors"
    else "© OpenStreetMap contributors"

/**
 * Static map that fits a finished route into view (used on the trip detail
 * screen). Unlike the live map in DriveScreen, it does not follow the user — it
 * zooms so the whole trail is visible.
 */
@Composable
fun RouteMap(
    points: List<GeoPoint>,
    modifier: Modifier = Modifier,
) {
    if (points.size < 2) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "Route not recorded (too few points)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            MapView(context).apply {
                setTileSource(currentTileSource())
                setMultiTouchControls(true)
                overlayManager.tilesOverlay?.apply {
                    // Hide the white "loading tile" square so gaps blend in
                    setLoadingBackgroundColor(android.graphics.Color.TRANSPARENT)
                    setLoadingLineColor(android.graphics.Color.TRANSPARENT)
                }
                tag = RouteRig(this)
            }
        },
        update = { map ->
            (map.tag as RouteRig).fit(points)
        },
    )
}

/** Owns the polyline + start/end markers of one static route map. */
private class RouteRig(private val map: MapView) {

    private val route = Polyline(map).apply {
        outlinePaint.color = Color.argb(230, 0, 210, 106) // Apex green
        outlinePaint.strokeWidth = 10f
        outlinePaint.strokeCap = Paint.Cap.ROUND
        outlinePaint.strokeJoin = Paint.Join.ROUND
    }
    private val startMarker = Marker(map).apply {
        icon = makeDotIcon(map, Color.rgb(0, 210, 106))
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
    }
    private val endMarker = Marker(map).apply {
        icon = makeDotIcon(map, Color.rgb(255, 78, 80))
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
    }
    private var fitted: Boolean = false
    private var lastKey: String? = null

    init {
        map.overlays.add(route)
        map.overlays.add(startMarker)
        map.overlays.add(endMarker)
    }

    fun fit(points: List<GeoPoint>) {
        val dedup = mutableListOf<GeoPoint>()
        for (p in points) {
            if (dedup.isEmpty() || dedup.last().distanceToAsDouble(p) > 1.0) dedup.add(p)
        }
        if (dedup.size < 2) return

        val key = dedup.size.toString() + "/" + dedup.last().latitude.toString() +
            "/" + dedup.last().longitude.toString()
        if (key == lastKey) return
        lastKey = key

        route.setPoints(dedup)
        startMarker.position = dedup.first()
        endMarker.position = dedup.last()

        if (!fitted) {
            // Wait for layout: the map view has zero size on the first pass,
            // which makes zoomToBoundingBox fall back to a world view.
            val box = BoundingBox.fromGeoPoints(dedup).increaseByScale(1.4f)
            map.post { map.zoomToBoundingBox(box, false) }
            fitted = true
        } else {
            map.invalidate()
        }
    }

    /** Only refit the camera when the data itself changes. */
    companion object {
        private fun makeDotIcon(map: MapView, color: Int): android.graphics.drawable.BitmapDrawable {
            val size = 24
            val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { setColor(color) }
            canvas.drawCircle(size / 2f, size / 2f, size / 2f - 2f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            paint.color = Color.WHITE
            canvas.drawCircle(size / 2f, size / 2f, size / 2f - 2f, paint)
            return android.graphics.drawable.BitmapDrawable(map.context.resources, bitmap)
        }
    }
}
