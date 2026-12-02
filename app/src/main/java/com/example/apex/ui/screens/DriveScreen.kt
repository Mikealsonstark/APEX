package com.example.apex.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.view.GestureDetector
import android.view.MotionEvent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.apex.tracking.LastMapLocation
import com.example.apex.tracking.LiveState
import com.example.apex.tracking.SpeedMath
import com.example.apex.tracking.SpeedSample
import com.example.apex.tracking.TrackingSession
import kotlinx.coroutines.delay
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

/**
 * The unified drive page: compact speed + trip header on top, live map below,
 * start/stop button floating over the map. Replaces the old Dashboard and Map
 * tabs, which showed overlapping information on two separate screens.
 */
@Composable
fun DriveScreen() {
    val live by TrackingSession.live.collectAsState()
    val tracking = live != null

    // 1 Hz ticker so the duration stays fresh even when GPS fixes pause.
    var nowMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SpeedHeader(tracking = tracking, live = live, nowMs = nowMs)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Bordered panel so the map has a clear edge against the telemetry above
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
        ) {
            LiveMap(live = live, modifier = Modifier.fillMaxSize())

            // Waiting-for-GPS hint
            if (tracking && (live?.fixCount ?: 0) == 0) {
                Card(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        "Waiting for a GPS fix…\nMove outdoors or to a window.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            // Bottom controls floating over the map
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TrackingButton(
                    tracking = tracking,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (tracking)
                        "Recording runs in the background with a notification"
                    else
                        "Record from the passenger seat. Drive safe!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Map data ${currentAttribution()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Speed + trip stats, sized compactly so the map keeps most of the screen. */
@Composable
private fun SpeedHeader(tracking: Boolean, live: LiveState?, nowMs: Long) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GpsStatus(tracking = tracking, live = live)

        val speedColor = when {
            (live?.currentKmh ?: 0.0) > 140.0 -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onBackground
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "%.0f".format(live?.currentKmh ?: 0.0),
                fontSize = 72.sp,
                fontWeight = FontWeight.Bold,
                color = speedColor,
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = "km/h",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 14.dp),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            MiniStat(
                label = "TOP KM/H",
                value = "%.0f".format(live?.maxKmh ?: 0.0),
                accent = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
            MiniStat(
                label = "AVG KM/H",
                value = "%.1f".format(live?.avgOverallKmh ?: 0.0),
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            MiniStat(
                label = "DISTANCE",
                value = SpeedMath.formatDistance(live?.distanceMeters ?: 0.0),
                modifier = Modifier.weight(1f),
            )
            MiniStat(
                label = "TIME",
                value = if (tracking) SpeedMath.formatDuration(
                    (nowMs - live!!.startedAtMs).coerceAtLeast(0L)
                ) else "—",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = Color.Unspecified,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (accent != Color.Unspecified) accent else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun GpsStatus(tracking: Boolean, live: LiveState?) {
    val dotColor by animateColorAsState(
        targetValue = if (tracking) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "recDot",
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(dotColor, CircleShape)
        )
        Spacer(modifier = Modifier.size(8.dp))
        val label = if (!tracking) "Ready to record"
        else {
            val acc = live?.gpsAccuracyM ?: 0f
            if (acc > 0f) "REC • GPS ±${"%.0f".format(acc)} m" else "REC • waiting for GPS…"
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LiveMap(live: LiveState?, modifier: Modifier = Modifier) {
    val samples = remember(live) { live?.samples ?: emptyList() }
    var rig by remember { mutableStateOf<MapRig?>(null) }

    Box(modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                MapView(context).apply {
                    setTileSource(currentTileSource())
                    setMultiTouchControls(true)
                    setBuiltInZoomControls(false) // pinch + double-tap only
                    overlayManager.tilesOverlay?.apply {
                        // Hide the white "loading tile" square so gaps blend in
                        setLoadingBackgroundColor(android.graphics.Color.TRANSPARENT)
                        setLoadingLineColor(android.graphics.Color.TRANSPARENT)
                    }
                    controller.setZoom(17.0)
                    // Restore the camera to where the last drive ended, so the
                    // map opens on familiar ground instead of the mid-ocean
                    // default.
                    LastMapLocation.load(context)?.let { (lat, lng) ->
                        controller.setCenter(GeoPoint(lat, lng))
                    }
                    MapRig(this).also { tag = it; rig = it }
                }
            },
            update = { map ->
                (map.tag as MapRig).render(samples)
            },
        )

        // Camera stopped following (user panned or double-tapped) — offer recenter
        if (live != null && rig?.isFollowing == false) {
            Card(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                shape = CircleShape,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                ),
            ) {
                IconButton(onClick = { rig?.followLatest() }) {
                    Icon(Icons.Filled.MyLocation, contentDescription = "Recenter on my position")
                }
            }
        }
    }
}

/**
 * Owns the live overlays of one [MapView]: the green route polyline and the
 * red current-position dot. Mutates the existing overlays instead of
 * recreating them, so updates stay smooth.
 *
 * Camera follow is user-respecting: panning or double-tap-zooming stops the
 * camera from dragging back to the car until [followLatest] is triggered
 * (recenter chip) or a new trip starts.
 */
private class MapRig(private val map: MapView) {

    var isFollowing by mutableStateOf(true)

    private val route = Polyline(map).apply {
        outlinePaint.color = android.graphics.Color.argb(230, 0, 210, 106) // Apex green
        outlinePaint.strokeWidth = 10f
        outlinePaint.strokeCap = Paint.Cap.ROUND
        outlinePaint.strokeJoin = Paint.Join.ROUND
    }
    private val dot = Marker(map).apply {
        icon = makePositionIcon(map)
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
    }
    private var followed: GeoPoint? = null
    private var lastPointCount = 0

    private val gestures = GestureDetector(
        map.context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onScroll(
                e1: MotionEvent?,
                e2: MotionEvent,
                distanceX: Float,
                distanceY: Float,
            ): Boolean {
                isFollowing = false
                return false // let the MapView do the actual panning
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                val tapped = map.projection.fromPixels(e.x.toInt(), e.y.toInt())
                map.controller.animateTo(tapped, map.zoomLevel + 1.0, 350L)
                isFollowing = false
                return true
            }
        },
    )

    init {
        map.overlays.add(route)
        map.overlays.add(dot)
        // Peek at gestures for follow control; the MapView still handles them.
        map.setOnTouchListener { v, e ->
            gestures.onTouchEvent(e)
            v.onTouchEvent(e)
        }
    }

    /** Snap the camera back to the current position and resume following. */
    fun followLatest() {
        isFollowing = true
        followed = null
    }

    fun render(samples: List<SpeedSample>) {
        // Deduplicate consecutive points so GPS jitter doesn't shorten strokes.
        val points = mutableListOf<GeoPoint>()
        for (sample in samples) {
            val point = GeoPoint(sample.lat, sample.lng)
            if (points.isEmpty() || points.last().distanceToAsDouble(point) > 1.0) {
                points.add(point)
            }
        }

        route.setPoints(points)
        if (points.isNotEmpty()) {
            dot.position = points.last()
        }

        // A new trip starts when the sample list shrinks — resume following.
        if (points.size < lastPointCount) isFollowing = true
        lastPointCount = points.size

        if (isFollowing && points.isNotEmpty()) {
            val last = points.last()
            val previous = followed
            if (previous == null) {
                map.controller.setCenter(last)
            } else if (previous.distanceToAsDouble(last) > 5.0) {
                map.controller.animateTo(last)
            }
            followed = last
        }
        map.invalidate()
    }

    companion object {
        /** Simple red circle with a white ring used as the "you are here" dot. */
        private fun makePositionIcon(map: MapView): BitmapDrawable {
            val size = 26
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = android.graphics.Color.rgb(255, 78, 80)
            }
            canvas.drawCircle(size / 2f, size / 2f, size / 2f - 2f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            paint.color = android.graphics.Color.WHITE
            canvas.drawCircle(size / 2f, size / 2f, size / 2f - 2f, paint)
            return BitmapDrawable(map.context.resources, bitmap)
        }
    }
}
