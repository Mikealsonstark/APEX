package com.example.apex.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.apex.tracking.SpeedTrackingService
import kotlinx.coroutines.delay

private fun permissionsToRequest(): Array<String> = buildList {
    add(Manifest.permission.ACCESS_FINE_LOCATION)
    add(Manifest.permission.ACCESS_COARSE_LOCATION)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.POST_NOTIFICATIONS)
    }
}.toTypedArray()

/**
 * The single Start-tracking / Stop-&-save button shared by the Dashboard and
 * the live Map screen. Handles location permission requests itself.
 */
@Composable
fun TrackingButton(
    tracking: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            SpeedTrackingService.start(context)
        } else {
            Toast.makeText(
                context,
                "Location permission is required to record a drive",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Open Road-style start countdown: 3…2…1 then go.
    var countdown by remember { mutableIntStateOf(0) }
    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1_000L)
            if (countdown == 1) {
                SpeedTrackingService.start(context)
                countdown = 0
            } else {
                countdown -= 1
            }
        }
    }

    Button(
        onClick = {
            if (tracking) {
                SpeedTrackingService.stop(context)
            } else {
                val fine = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                if (fine) {
                    countdown = 3
                } else {
                    launcher.launch(permissionsToRequest())
                }
            }
        },
        enabled = countdown == 0,
        modifier = modifier.fillMaxWidth().height(56.dp),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (tracking) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.primary,
            contentColor = if (tracking) MaterialTheme.colorScheme.onError
            else MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Text(
            text = when {
                countdown > 0 -> "Starting in $countdown…"
                tracking -> "Stop & save trip"
                else -> "Start trip"
            },
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
