package com.example.apex.ui.screens

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.apex.ApexApp
import com.example.apex.data.TripEntity
import com.example.apex.data.WaypointEntity
import com.example.apex.tracking.SpeedMath
import com.example.apex.ui.theme.ThemeController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class TripDetailUi(val trip: TripEntity, val waypoints: List<WaypointEntity>)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDetailScreen(tripId: Long, onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as ApexApp
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }

    fun shareHighlight(d: TripDetailUi) {
        if (exporting) return
        scope.launch {
            exporting = true
            val uri = withContext(Dispatchers.IO) {
                runCatching {
                    val bitmap = TripHighlight.render(
                        d.trip,
                        d.waypoints,
                        ThemeController.theme.value,
                        context,
                    )
                    if (bitmap == null) return@runCatching null
                    val dir = File(context.cacheDir, "highlights").apply { mkdirs() }
                    val file = File(dir, "apex-highlight-${d.trip.id}.png")
                    file.outputStream().use {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                    FileProvider.getUriForFile(context, "com.example.apex.fileprovider", file)
                }.getOrNull()
            }
            exporting = false
            if (uri == null) {
                Toast.makeText(context, "Route too short for a highlight", Toast.LENGTH_SHORT)
                    .show()
                return@launch
            }
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                // ClipData lets the system share sheet render a preview and
                // hand out read permission to every resolved target.
                clipData = ClipData.newUri(context.contentResolver, "Apex trip highlight", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(share, "Share trip highlight").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }
    }

    val detail by produceState<TripDetailUi?>(initialValue = null, tripId) {
        combine(
            app.database.trips().observeTrip(tripId),
            app.database.trips().observeWaypoints(tripId),
        ) { trip, waypoints ->
            if (trip == null) null else TripDetailUi(trip, waypoints)
        }.collect { value = it }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = detail?.let {
                            SimpleDateFormat("EEE, MMM d • HH:mm", Locale.getDefault())
                                .format(Date(it.trip.startedAtMs))
                        } ?: "Trip",
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    detail?.let { d ->
                        IconButton(onClick = { shareHighlight(d) }) {
                            Icon(Icons.Filled.Share, contentDescription = "Share highlight")
                        }
                    }
                },
            )
        },
    ) { padding ->
        val d = detail
        if (d == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            val t = d.trip
            DetailTile(
                label = "Top speed",
                value = SpeedMath.formatSpeed(t.maxSpeedKmh),
                accent = MaterialTheme.colorScheme.error,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                DetailTile(
                    label = "Avg (moving)",
                    value = SpeedMath.formatSpeed(t.avgMovingKmh),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.size(12.dp))
                DetailTile(
                    label = "Avg (overall)",
                    value = SpeedMath.formatSpeed(t.avgOverallKmh),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                DetailTile(
                    label = "Distance",
                    value = SpeedMath.formatDistance(t.distanceMeters),
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.size(12.dp))
                DetailTile(
                    label = "Duration",
                    value = SpeedMath.formatDuration(t.durationMs),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Route",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    RouteMap(
                        points = d.waypoints.map { org.osmdroid.util.GeoPoint(it.lat, it.lng) },
                        modifier = Modifier.fillMaxWidth().height(240.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Green start • red end • Map data ${currentAttribution()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SpeedChart(speedsKmh = d.waypoints.map { it.speedKmh.toFloat() })
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "${d.waypoints.size} GPS points recorded • " +
                            SimpleDateFormat("HH:mm", Locale.getDefault())
                                .format(Date(t.endedAtMs)) + " end",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = Color.Unspecified,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (accent != Color.Unspecified) accent else MaterialTheme.colorScheme.onSurface,
        )
    }
}
