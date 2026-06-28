package de.techkev.hikingmapmapper.ui.screens.calibration

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import de.techkev.hikingmapmapper.ui.components.OpacitySlider
import de.techkev.hikingmapmapper.ui.components.TransformableOverlay
import de.techkev.hikingmapmapper.ui.theme.TrailGreen
import de.techkev.hikingmapmapper.util.GeoMathUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalibrationScreen(
    photoUri: Uri?,
    calibrationId: Long?,
    onSaved: () -> Unit,
    onBack: () -> Unit,
    viewModel: CalibrationViewModel = hiltViewModel()
) {
    val context = LocalContext.current

    LaunchedEffect(photoUri) {
        photoUri?.let { viewModel.loadBitmap(context, it) }
    }
    LaunchedEffect(calibrationId) {
        calibrationId?.let { viewModel.loadCalibration(it, context) }
    }
    LaunchedEffect(viewModel.isSaved) {
        if (viewModel.isSaved) onSaved()
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(viewModel.mapCenter, viewModel.mapZoom)
    }

    var showSaveDialog by remember { mutableStateOf(false) }
    var calibrationName by remember { mutableStateOf("") }
    var screenSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kalibrierung") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück",
                            tint = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showSaveDialog = true },
                        enabled = viewModel.canSave
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Speichern",
                            tint = if (viewModel.canSave) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.4f))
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
            // Layer 1: Google Maps (always interactive in map mode; frozen in overlay mode)
            GoogleMap(
                modifier = Modifier.fillMaxSize().clipToBounds(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(isMyLocationEnabled = false),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = !viewModel.isOverlayMode,
                    scrollGesturesEnabled = !viewModel.isOverlayMode && !viewModel.isPickingAnchorOnMap,
                    zoomGesturesEnabled = !viewModel.isOverlayMode,
                    tiltGesturesEnabled = false,
                    rotationGesturesEnabled = false
                ),
                onMapClick = { latLng ->
                    if (viewModel.isPickingAnchorOnMap) {
                        viewModel.onMapTappedForAnchor(latLng)
                    }
                },
                onMapLongClick = { latLng ->
                    if (viewModel.isPickingAnchorOnMap) {
                        viewModel.onMapTappedForAnchor(latLng)
                    }
                }
            ) {
                // Show existing anchor points as map markers
                viewModel.anchorPoints.forEachIndexed { index, anchor ->
                    Marker(
                        state = MarkerState(
                            position = com.google.android.gms.maps.model.LatLng(
                                anchor.geoPoint.lat, anchor.geoPoint.lng
                            )
                        ),
                        title = "Ankerpunkt ${index + 1}",
                        onClick = { false }
                    )
                }
            }

            // Layer 2: Bitmap overlay — captures long-press in overlay mode
            viewModel.bitmap?.let { bmp ->
                val overlayModifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .then(
                        if (viewModel.isOverlayMode && !viewModel.isPickingAnchorOnMap) {
                            Modifier.pointerInput(Unit) {
                                detectTapGestures(
                                    onLongPress = { offset ->
                                        viewModel.onOverlayLongPress(
                                            screenPoint = offset,
                                            screenWidth = screenSize.width,
                                            screenHeight = screenSize.height
                                        )
                                    }
                                )
                            }
                        } else Modifier
                    )

                TransformableOverlay(
                    bitmap = bmp,
                    transformState = viewModel.transformState,
                    isOverlayMode = viewModel.isOverlayMode && !viewModel.isPickingAnchorOnMap,
                    modifier = overlayModifier
                )

                // Draw anchor point dots on the overlay in screen space
                if (viewModel.anchorPoints.isNotEmpty()) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        viewModel.anchorPoints.forEachIndexed { idx, anchor ->
                            val screenPos = GeoMathUtil.imagePixelToScreen(
                                imagePixel = Offset(anchor.pixelX, anchor.pixelY),
                                offsetX = viewModel.transformState.offsetX,
                                offsetY = viewModel.transformState.offsetY,
                                rotation = viewModel.transformState.rotation,
                                scale = viewModel.transformState.scale,
                                screenWidth = size.width,
                                screenHeight = size.height,
                                imageWidth = bmp.width.toFloat(),
                                imageHeight = bmp.height.toFloat()
                            )
                            drawCircle(color = Color(0xFFFF4444), radius = 12f, center = screenPos)
                            drawCircle(color = Color.White, radius = 6f, center = screenPos)
                        }
                    }
                }
            }

            // Layer 3: Bottom control panel
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Anchor picking hint
                if (viewModel.isPickingAnchorOnMap) {
                    Snackbar(
                        action = {
                            TextButton(onClick = { viewModel.cancelAnchorPicking() }) {
                                Text("Abbrechen")
                            }
                        }
                    ) {
                        Text("Tippe auf die Karte um den GPS-Punkt anzugeben")
                    }
                }

                // Mode toggle + anchor count
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mode toggle button
                    Button(
                        onClick = {
                            if (!viewModel.isPickingAnchorOnMap) {
                                viewModel.isOverlayMode = !viewModel.isOverlayMode
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (viewModel.isOverlayMode) TrailGreen
                            else MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Icon(
                            imageVector = if (viewModel.isOverlayMode) Icons.Default.Layers else Icons.Default.Map,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (viewModel.isOverlayMode) "Overlay-Modus" else "Karten-Modus")
                    }

                    // Anchor point info
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "${viewModel.anchorPoints.size} Ankerpunkt(e)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (viewModel.anchorPoints.size < 2) {
                            Text(
                                "Mind. 2 benötigt",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        if (viewModel.isOverlayMode) {
                            Text(
                                "Lang-Tipp auf Bild → Ankerpunkt",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Opacity slider
                OpacitySlider(
                    alpha = viewModel.transformState.alpha,
                    onAlphaChange = { viewModel.transformState.alpha = it },
                    modifier = Modifier.fillMaxWidth()
                )

                // Anchor point list (removable)
                if (viewModel.anchorPoints.isNotEmpty()) {
                    Text("Ankerpunkte:", style = MaterialTheme.typography.labelSmall)
                    viewModel.anchorPoints.forEachIndexed { idx, anchor ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "#${idx + 1}: Pixel(${anchor.pixelX.toInt()}, ${anchor.pixelY.toInt()}) " +
                                        "→ %.4f, %.4f".format(anchor.geoPoint.lat, anchor.geoPoint.lng),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.removeAnchorPoint(idx) }) {
                                Text("×", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (viewModel.showAnchorTooCloseWarning) {
        AlertDialog(
            onDismissRequest = { viewModel.showAnchorTooCloseWarning = false },
            title = { Text("Ankerpunkte zu nah") },
            text = { Text("Die Ankerpunkte liegen zu nah beieinander. Bitte wähle Punkte die weiter auseinanderliegen, um numerische Fehler zu vermeiden.") },
            confirmButton = {
                TextButton(onClick = { viewModel.showAnchorTooCloseWarning = false }) {
                    Text("OK")
                }
            }
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Kalibrierung speichern") },
            text = {
                OutlinedTextField(
                    value = calibrationName,
                    onValueChange = { calibrationName = it },
                    label = { Text("Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (calibrationName.isNotBlank()) {
                            viewModel.saveCalibration(calibrationName.trim())
                            showSaveDialog = false
                        }
                    },
                    enabled = calibrationName.isNotBlank()
                ) { Text("Speichern") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Abbrechen") }
            }
        )
    }
}
