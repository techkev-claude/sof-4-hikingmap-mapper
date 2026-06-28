package de.techkev.hikingmapmapper.ui.screens.calibration

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import de.techkev.hikingmapmapper.data.model.AnchorPoint
import de.techkev.hikingmapmapper.data.model.Calibration
import de.techkev.hikingmapmapper.data.model.GeoPoint
import de.techkev.hikingmapmapper.data.repository.CalibrationRepository
import de.techkev.hikingmapmapper.util.GeoMathUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class CalibrationViewModel @Inject constructor(
    private val repository: CalibrationRepository
) : ViewModel() {

    val transformState = OverlayTransformState()

    var bitmap: Bitmap? by mutableStateOf(null)
        private set

    var photoUriString: String by mutableStateOf("")

    // true = overlay reacts to gestures, false = map reacts to gestures
    var isOverlayMode by mutableStateOf(false)

    var anchorPoints by mutableStateOf<List<AnchorPoint>>(emptyList())
        private set

    // Pixel position (in image space) waiting for the user to tap the map
    var pendingAnchorImagePixel: Offset? by mutableStateOf(null)

    var mapCenter by mutableStateOf(LatLng(47.5, 11.5))
    var mapZoom by mutableStateOf(10f)

    var isSaved by mutableStateOf(false)
    var showAnchorTooCloseWarning by mutableStateOf(false)

    // Signals that the user should now tap on the map to pick a geo position
    val isPickingAnchorOnMap: Boolean get() = pendingAnchorImagePixel != null

    val canSave: Boolean get() = anchorPoints.size >= 2 && bitmap != null

    fun loadCalibration(id: Long, context: Context) {
        viewModelScope.launch {
            val calibration = repository.getCalibrationById(id) ?: return@launch
            photoUriString = calibration.photoUri
            anchorPoints = calibration.anchorPoints
            transformState.applyFrom(calibration.transform)
            mapCenter = LatLng(calibration.transform.mapCenterLat, calibration.transform.mapCenterLng)
            mapZoom = calibration.transform.mapZoom
            loadBitmap(context, Uri.parse(calibration.photoUri))
        }
    }

    fun loadBitmap(context: Context, uri: Uri) {
        photoUriString = uri.toString()
        viewModelScope.launch(Dispatchers.IO) {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
            val display = context.resources.displayMetrics
            options.inSampleSize = calculateInSampleSize(options, display.widthPixels, display.heightPixels)
            options.inJustDecodeBounds = false

            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
            withContext(Dispatchers.Main) { bitmap = bmp }
        }
    }

    /**
     * Called when the user long-presses on the overlay image.
     * screenPoint is the raw screen coordinate of the long-press.
     * We convert it to image-space pixel using the current transform.
     */
    fun onOverlayLongPress(
        screenPoint: Offset,
        screenWidth: Float,
        screenHeight: Float
    ) {
        val bmp = bitmap ?: return
        val imagePixel = GeoMathUtil.screenToImagePixel(
            screenPoint = screenPoint,
            offsetX = transformState.offsetX,
            offsetY = transformState.offsetY,
            rotation = transformState.rotation,
            scale = transformState.scale,
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            imageWidth = bmp.width.toFloat(),
            imageHeight = bmp.height.toFloat()
        )
        pendingAnchorImagePixel = imagePixel
        isOverlayMode = false // switch to map mode so user can tap map
    }

    fun onMapTappedForAnchor(latLng: LatLng) {
        val pixelOffset = pendingAnchorImagePixel ?: return

        val newPoint = AnchorPoint(
            pixelX = pixelOffset.x,
            pixelY = pixelOffset.y,
            geoPoint = GeoPoint(latLng.latitude, latLng.longitude)
        )

        if (anchorPoints.isNotEmpty()) {
            val existing = anchorPoints.last()
            if (GeoMathUtil.anchorPointsAreTooClose(existing, newPoint)) {
                showAnchorTooCloseWarning = true
                pendingAnchorImagePixel = null
                return
            }
        }

        anchorPoints = anchorPoints + newPoint
        pendingAnchorImagePixel = null
        isOverlayMode = true
    }

    fun cancelAnchorPicking() {
        pendingAnchorImagePixel = null
        isOverlayMode = true
    }

    fun removeAnchorPoint(index: Int) {
        anchorPoints = anchorPoints.toMutableList().also { it.removeAt(index) }
    }

    fun saveCalibration(name: String) {
        viewModelScope.launch {
            repository.saveCalibration(
                Calibration(
                    name = name,
                    photoUri = photoUriString,
                    createdAt = System.currentTimeMillis(),
                    transform = transformState.toMapTransform(
                        mapCenterLat = mapCenter.latitude,
                        mapCenterLng = mapCenter.longitude,
                        mapZoom = mapZoom
                    ),
                    anchorPoints = anchorPoints
                )
            )
            isSaved = true
        }
    }

    private fun calculateInSampleSize(opts: BitmapFactory.Options, reqW: Int, reqH: Int): Int {
        var size = 1
        if (opts.outHeight > reqH || opts.outWidth > reqW) {
            val hh = opts.outHeight / 2
            val hw = opts.outWidth / 2
            while (hh / size >= reqH && hw / size >= reqW) size *= 2
        }
        return size
    }
}
