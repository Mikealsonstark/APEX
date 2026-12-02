package com.example.apex.tracking

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One saved GPS fix while a drive is being recorded. */
data class SpeedSample(
    val timeMs: Long,
    val speedKmh: Double,
    val lat: Double,
    val lng: Double,
    val altitude: Double,
)

/** Live stats of the drive currently being recorded. Null when idle. */
data class LiveState(
    val startedAtMs: Long,
    val endedAtMs: Long = startedAtMs,
    val lastFixMs: Long = 0L,
    val lastLat: Double? = null,
    val lastLng: Double? = null,
    val currentKmh: Double = 0.0,
    val maxKmh: Double = 0.0,
    val distanceMeters: Double = 0.0,
    val moveMs: Long = 0L,
    val avgMovingKmh: Double = 0.0,
    val avgOverallKmh: Double = 0.0,
    val gpsAccuracyM: Float = 0f,
    val fixCount: Int = 0,
    val samples: List<SpeedSample> = emptyList(),
)

/**
 * Process-wide bridge between [SpeedTrackingService] and the UI.
 * The service publishes stats here once per GPS fix; screens just collect [live].
 */
object TrackingSession {

    private val _live = MutableStateFlow<LiveState?>(null)
    val live: StateFlow<LiveState?> = _live.asStateFlow()

    val isRunning: Boolean get() = _live.value != null

    fun current(): LiveState? = _live.value

    fun begin(startedAtMs: Long) {
        _live.value = LiveState(startedAtMs = startedAtMs)
    }

    fun publish(state: LiveState) {
        _live.value = state
    }

    fun end() {
        _live.value = null
    }
}
