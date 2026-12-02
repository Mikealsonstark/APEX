package com.example.apex.tracking

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.Looper
import android.os.PowerManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.apex.MainActivity
import com.example.apex.R
import com.example.apex.data.TripEntity
import com.example.apex.data.WaypointEntity
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Foreground service (type = location) that collects GPS fixes while a drive is
 * recorded, computes speed stats, publishes them via [TrackingSession], and
 * persists the finished trip into Room when stopped.
 */
class SpeedTrackingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var fused: FusedLocationProviderClient? = null
    private var callback: LocationCallback? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action ?: SpeedTrackingService.ACTION_START) {
            SpeedTrackingService.ACTION_START -> startSession()
            SpeedTrackingService.ACTION_STOP -> stopSession()
        }
        return START_NOT_STICKY
    }

    // ---------------------------------------------------------------- start
    private fun startSession() {
        val fine = ContextCompat.checkSelfPermission(
            this, android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!fine) {
            stopSelf()
            return
        }

        // Must go live within a few seconds of startForegroundService().
        startForegroundCompat()

        if (TrackingSession.isRunning) return // ignore double taps

        TrackingSession.begin(startedAtMs = System.currentTimeMillis())
        acquireWakeLock()
        requestLocationUpdates()
        updateNotification()
    }

    private fun requestLocationUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1_000L)
            .setMinUpdateIntervalMillis(500L)
            .build()
        val cb = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.locations.forEach(::onFix)
            }
        }
        callback = cb
        fused = LocationServices.getFusedLocationProviderClient(this)
        try {
            fused?.requestLocationUpdates(request, cb, Looper.getMainLooper())
        } catch (e: SecurityException) {
            TrackingSession.end()
            stopSelf()
        }
    }

    private fun startForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }
    }

    private fun acquireWakeLock() {
        wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Apex::tracking")
            .apply { acquire() }
    }

    // ------------------------------------------------------------ gps fixes
    private fun onFix(location: Location) {
        val prev = TrackingSession.current() ?: return
        val now = location.time
        if (now < prev.endedAtMs) return // out-of-order/duplicate fix
        if (location.accuracy > MAX_ACCURACY_M) return // ignore junk fixes

        // Instantaneous speed: prefer the GPS-provided doppler speed, fall back
        // to distance-per-second. Result is in km/h.
        val instantKmh: Double = when {
            location.hasSpeed() && location.speedAccuracyMetersPerSecond < 2f ->
                SpeedMath.kmh(location.speed.toDouble())
            prev.lastLat != null && prev.lastFixMs > 0L -> {
                val seconds = (now - prev.lastFixMs) / 1_000.0
                if (seconds in 0.05..8.0) {
                    SpeedMath.kmh(
                        SpeedMath.haversineMeters(
                            prev.lastLat!!, prev.lastLng!!,
                            location.latitude, location.longitude,
                        ) / seconds
                    )
                } else prev.currentKmh
            }
            else -> prev.currentKmh
        }

        val dtSec = if (prev.lastFixMs in 1 until now) (now - prev.lastFixMs) / 1_000.0 else 0.0
        val moving = instantKmh >= 2.0 && dtSec > 0.0
        var distance = prev.distanceMeters
        if (moving && prev.lastLat != null && dtSec <= 8.0) {
            distance += min(
                SpeedMath.haversineMeters(
                    prev.lastLat!!, prev.lastLng!!, location.latitude, location.longitude
                ),
                instantKmh / 3.6 * min(dtSec, 5.0), // cap GPS gaps
            ).coerceAtLeast(0.0)
        }
        val moveMs = prev.moveMs + if (moving) (dtSec * 1_000).toLong() else 0L

        val smoothed = if (instantKmh < 1.0) 0.0
        else {
            val raw = if (prev.fixCount == 0) instantKmh
            else SpeedMath.smooth(prev.currentKmh, instantKmh)
            min(raw, MAX_DISPLAY_KMH)
        }

        val elapsedSec = (now - prev.startedAtMs) / 1_000.0
        val state = prev.copy(
            endedAtMs = now,
            lastFixMs = now,
            lastLat = location.latitude,
            lastLng = location.longitude,
            currentKmh = smoothed,
            maxKmh = if (instantKmh in 2.0..MAX_VALID_KMH) max(prev.maxKmh, instantKmh) else prev.maxKmh,
            distanceMeters = distance,
            moveMs = moveMs,
            avgMovingKmh = if (moveMs > 0) distance / (moveMs / 1_000.0) * 3.6 else 0.0,
            avgOverallKmh = if (elapsedSec > 0) distance / elapsedSec * 3.6 else 0.0,
            gpsAccuracyM = location.accuracy,
            fixCount = prev.fixCount + 1,
            samples = if (prev.samples.size < MAX_SAMPLES) prev.samples + SpeedSample(
                timeMs = now,
                speedKmh = smoothed,
                lat = location.latitude,
                lng = location.longitude,
                altitude = location.altitude,
            ) else prev.samples,
        )
        TrackingSession.publish(state)

        // Keep the map's launch position fresh (every ~30 fixes ≈ 30 s).
        if (state.fixCount % 30 == 0) {
            state.lastLat?.let { LastMapLocation.save(this, it, state.lastLng!!) }
        }

        // Refresh the notification at ~0.5 Hz.
        if (state.fixCount % 2 == 0) updateNotification()
    }

    // ----------------------------------------------------------------- stop
    private fun stopSession() {
        val state = TrackingSession.current()
        if (state == null) {
            stopSelf()
            return
        }
        // Persist the final position for the map-cameras next launch.
        state.lastLat?.let { LastMapLocation.save(this, it, state.lastLng!!) }
        releaseTracking()
        TrackingSession.end()
        scope.launch {
            val saved = saveTrip(state)
            withContext(Dispatchers.Main) {
                if (!saved) {
                    Toast.makeText(
                        applicationContext,
                        "Trip under 15 m — nothing to save",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            NotificationManagerCompat.from(this@SpeedTrackingService).cancel(NOTIFICATION_ID)
            stopForegroundCompat()
            stopSelf()
        }
    }

    private fun releaseTracking() {
        callback?.let { cb ->
            try {
                fused?.removeLocationUpdates(cb)
            } catch (_: SecurityException) {
            }
        }
        if (wakeLock?.isHeld == true) wakeLock?.release()
        callback = null
    }

    private suspend fun saveTrip(state: LiveState): Boolean {
        // Skip junk sessions (a fix or two, no real movement).
        if (state.fixCount < 2 || state.distanceMeters < 15.0) return false
        val dao = (application as com.example.apex.ApexApp).database.trips()
        val trip = TripEntity(
            startedAtMs = state.startedAtMs,
            endedAtMs = state.endedAtMs,
            durationMs = state.endedAtMs - state.startedAtMs,
            distanceMeters = state.distanceMeters,
            maxSpeedKmh = state.maxKmh,
            avgMovingKmh = state.avgMovingKmh,
            avgOverallKmh = state.avgOverallKmh,
            pointCount = state.samples.size,
        )
        val tripId = dao.insertTrip(trip)
        dao.insertWaypoints(
            state.samples.map {
                WaypointEntity(
                    tripId = tripId,
                    timeMs = it.timeMs,
                    lat = it.lat,
                    lng = it.lng,
                    altitude = it.altitude,
                    speedKmh = it.speedKmh,
                )
            }
        )
        return true
    }

    private fun stopForegroundCompat() {
        stopForeground(android.app.Service.STOP_FOREGROUND_REMOVE)
    }

    // ---------------------------------------------------------- notification
    private fun buildNotification(): Notification {
        val state = TrackingSession.current()
        val text = if (state != null) {
            String.format(
                Locale.US, "%.0f km/h — %s",
                state.currentKmh, SpeedMath.formatDistance(state.distanceMeters)
            )
        } else getString(R.string.notif_text)

        val openPi = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopPi = PendingIntent.getService(
            this, 1,
            Intent(this, SpeedTrackingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tracking)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(text)
            .setContentIntent(openPi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, getString(R.string.notif_stop), stopPi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification() {
        try {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, buildNotification())
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted; the FGS notification still shows.
        }
    }

    override fun onDestroy() {
        releaseTracking()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "apex_tracking"
        const val ACTION_START = "com.example.apex.action.START"
        const val ACTION_STOP = "com.example.apex.action.STOP"
        private const val NOTIFICATION_ID = 41
        private const val MAX_ACCURACY_M = 50f
        private const val MAX_VALID_KMH = 500.0
        private const val MAX_DISPLAY_KMH = 500.0
        private const val MAX_SAMPLES = 20_000

        /** Start/stop helpers the UI calls. */
        fun start(context: Context) = tryOr(context) { intent(context, ACTION_START) }
        fun stop(context: Context) = tryOr(context) { intent(context, ACTION_STOP) }

        private fun intent(context: Context, action: String): Intent =
            Intent(context, SpeedTrackingService::class.java).setAction(action)

        private fun tryOr(context: Context, buildIntent: () -> Intent) {
            try {
                ContextCompat.startForegroundService(context, buildIntent())
            } catch (_: SecurityException) {
                // Location permission lost; nothing we can do.
            } catch (_: IllegalStateException) {
                // App in background on some OEMs; ignore.
            }
        }
    }
}
