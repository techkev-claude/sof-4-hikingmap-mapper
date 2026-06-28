package de.techkev.hikingmapmapper.ui.screens.tracking

import android.Manifest
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import de.techkev.hikingmapmapper.ui.components.LocationMarker
import de.techkev.hikingmapmapper.ui.components.TransformableOverlay
import de.techkev.hikingmapmapper.ui.theme.LocationBlue
import de.techkev.hikingmapmapper.ui.theme.WarningOrange
import de.techkev.hikingmapmapper.util.GeoMathUtil

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun TrackingScreen(
    calibrationId: Long,
    onBack: () -> Unit,
    viewModel: TrackingViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val locationPermission = rememberPermissionState(Manifest.permission.ACCESS_FINE_LOCATION)
    var screenSize by remember { mutableStateOf(Size.Zero) }

    LaunchedEffect(calibrationId) {
        viewModel.load(calibrationId, context)
    }

    LaunchedEffect(locationPermission.status.isGranted) {
        if (locationPermission.status.isGranted) {
            viewModel.startLocationUpdates(context)
        } else {
            locationPermission.launchPermissionRequest()
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stopLocationUpdates(context) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tracking") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück",
                            tint = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.showMap = !viewModel.showMap }) {
                        Icon(Icons.Default.Map, contentDescription = "Karte umschalten",
                            tint = if (viewModel.showMap) Color.Yellow
                            else MaterialTheme.colorScheme.onPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .onSizeChanged { screenSize = it.toSize() }
        ) {
            // Map overlay (fixed, non-interactive)
            viewModel.bitmap?.let { bmp ->
                TransformableOverlay(
                    bitmap = bmp,
                    transformState = viewModel.transformState,
                    isOverlayMode = false, // frozen during tracking
                    modifier = Modifier.fillMaxSize().clipToBounds()
                )

                // Draw the recorded track path
                if (viewModel.trackPoints.size >= 2) {
                    val cal = viewModel.calibration
                    if (cal != null && cal.anchorPoints.size >= 2 && screenSize != Size.Zero) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val screenPoints = viewModel.trackPoints.map { geoPoint ->
                                GeoMathUtil.imagePixelToScreen(
                                    imagePixel = GeoMathUtil.geoToPixel(geoPoint, cal.anchorPoints),
                                    offsetX = viewModel.transformState.offsetX,
                                    offsetY = viewModel.transformState.offsetY,
                                    rotation = viewModel.transformState.rotation,
                                    scale = viewModel.transformState.scale,
                                    screenWidth = screenSize.width,
                                    screenHeight = screenSize.height,
                                    imageWidth = bmp.width.toFloat(),
                                    imageHeight = bmp.height.toFloat()
                                )
                            }
                            val path = Path().apply {
                                moveTo(screenPoints.first().x, screenPoints.first().y)
                                screenPoints.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(
                                path = path,
                                color = LocationBlue.copy(alpha = 0.8f),
                                style = Stroke(width = 4f, cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                // Location marker
                val markerPos = if (screenSize != Size.Zero) {
                    viewModel.currentLocationScreenPosition(screenSize.width, screenSize.height)
                } else null

                if (markerPos != null) {
                    LocationMarker(
                        position = markerPos,
                        bearing = viewModel.currentBearing,
                        accuracyRadius = viewModel.accuracyMeters,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Bottom info panel
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (viewModel.isOutsideCalibration) {
                    Text(
                        "⚠ Außerhalb der kalibrierten Karte",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarningOrange
                    )
                }

                viewModel.currentLocation?.let { loc ->
                    Text(
                        "GPS: %.5f, %.5f".format(loc.lat, loc.lng),
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (viewModel.accuracyMeters > 0) {
                        val accuracyColor = when {
                            viewModel.accuracyMeters <= 10f -> Color(0xFF2E7D32)
                            viewModel.accuracyMeters <= 20f -> Color(0xFFF57F17)
                            else -> MaterialTheme.colorScheme.error
                        }
                        Text(
                            "Genauigkeit: ±${viewModel.accuracyMeters.toInt()}m",
                            style = MaterialTheme.typography.bodySmall,
                            color = accuracyColor
                        )
                    }
                } ?: Text(
                    "GPS-Signal wird gesucht…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { viewModel.toggleTrackRecording() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (viewModel.isRecordingTrack) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = if (viewModel.isRecordingTrack) Icons.Default.Stop
                            else Icons.Default.FiberManualRecord,
                            contentDescription = null
                        )
                        Text(
                            if (viewModel.isRecordingTrack) " Aufnahme stoppen"
                            else " Track aufzeichnen"
                        )
                    }

                    if (viewModel.trackPoints.isNotEmpty()) {
                        Text(
                            "${viewModel.trackPoints.size} Punkte",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
