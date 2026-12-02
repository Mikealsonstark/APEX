package com.example.apex.ui.screens

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apex.ApexApp
import com.example.apex.data.GarageTotals
import com.example.apex.data.TripEntity
import com.example.apex.data.WeeklyTotals
import com.example.apex.tracking.SpeedMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TripsViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = (application as ApexApp).database.trips()

    val trips = dao.observeTrips()
    val garage: Flow<GarageTotals> = dao.observeGarageTotals()
    val thisWeek: Flow<WeeklyTotals> =
        dao.observeSince(System.currentTimeMillis() - 7L * 24 * 3_600_000)

    fun delete(tripId: Long) {
        viewModelScope.launch {
            dao.deleteTrip(tripId)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(onOpenTrip: (Long) -> Unit) {
    val context = LocalContext.current
    val viewModel: TripsViewModel = viewModel()
    val trips by viewModel.trips.collectAsState(initial = emptyList())
    val garage by viewModel.garage.collectAsState(initial = null)
    val thisWeek by viewModel.thisWeek.collectAsState(initial = null)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text("History") })
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if ((garage?.drives ?: 0) > 0) {
                item(key = "garage") {
                    GarageCard(garage = garage!!, thisWeek = thisWeek)
                }
            }
            if (trips.isEmpty()) {
                item(key = "empty") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "No trips yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Start a drive from the dashboard and it will show up here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(trips, key = { it.id }) { trip ->
                    TripCard(trip = trip, onOpen = onOpenTrip, onDelete = {
                        viewModel.delete(trip.id)
                    })
                }
            }
        }
    }
}

@Composable
private fun GarageCard(garage: GarageTotals, thisWeek: WeeklyTotals?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Garage",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                GarageStat(
                    label = "Total distance",
                    value = SpeedMath.formatDistance(garage.distanceMeters),
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.size(12.dp))
                GarageStat(
                    label = "Drives",
                    value = "${garage.drives}",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                GarageStat(
                    label = "This week",
                    value = if (thisWeek != null)
                        "${thisWeek.drives} • ${SpeedMath.formatDistance(thisWeek.distanceMeters)}"
                    else "—",
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.size(12.dp))
                GarageStat(
                    label = "Fastest ever",
                    value = SpeedMath.formatSpeed(garage.maxSpeedKmh),
                    accent = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun GarageStat(label: String, value: String, modifier: Modifier = Modifier, accent: Color = Color.Unspecified) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (accent != Color.Unspecified) accent else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TripCard(trip: TripEntity, onOpen: (Long) -> Unit, onDelete: (Long) -> Unit) {
    val dateFormat = SimpleDateFormat("EEE, MMM d • HH:mm", Locale.getDefault())
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(trip.id) },
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = dateFormat.format(Date(trip.startedAtMs)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onDelete(trip.id) }) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete trip",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = SpeedMath.formatDistance(trip.distanceMeters),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = SpeedMath.formatDuration(trip.durationMs),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Top ${SpeedMath.formatSpeed(trip.maxSpeedKmh)} • " +
                    "Avg ${SpeedMath.formatSpeed(trip.avgMovingKmh)} • ${trip.pointCount} points",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
