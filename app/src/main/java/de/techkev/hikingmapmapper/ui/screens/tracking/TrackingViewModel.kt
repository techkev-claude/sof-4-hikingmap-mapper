package de.techkev.hikingmapmapper.ui.screens.tracking

import android.annotation.SuppressLint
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
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.lifecycle.HiltViewModel
import de.techkev.hikingmapmapper.data.model.Calibration
import de.techkev.hikingmapmapper.data.model.GeoPoint
import de.techkev.hikingmapmapper.data.repository.CalibrationRepository
import de.techkev.hikingmapmapper.ui.screens.calibration.OverlayTransformState
import de.techkev.hikingmapmapper.util.GeoMathUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class TrackingViewModel @Inject constructor(
    private val repository: CalibrationRepository
) : ViewModel() {

    var calibration: Calibration? by mutableStateOf(null)
        private set

    var bitmap: Bitmap? by mutableStateOf(null)
        private set

    val transformState = OverlayTransformState()

    var currentLocation: GeoPoint? by mutableStateOf(null)
        private set

    var currentBearing: Float by mutableStateOf(0f)
        private set

    var accuracyMeters: Float by mutableStateOf(0f)
        private set

    var isOutsideCalibration: Boolean by mutableStateOf(false)
        private set

    var showMap: Boolean by mutableStateOf(false)

    var trackPoints by mutableStateOf<List<GeoPoint>>(emptyList())
        private set

    var isRecordingTrack by mutableStateOf(false)

    private var locationCallback: LocationCallback? = null

    fun load(calibrationId: Long, context: Context) {
        viewModelScope.launch {
            val cal = repository.getCalibrationById(calibrationId) ?: return@launch
            calibration = cal
            transformState.applyFrom(cal.transform)
            loadBitmap(context, Uri.parse(cal.photoUri))
        }
    }

    private suspend fun loadBitmap(context: Context, uri: Uri) {
        withContext(Dispatchers.IO) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
            val dm = context.resources.displayMetrics
            opts.inSampleSize = calculateInSampleSize(opts, dm.widthPixels, dm.heightPixels)
            opts.inJustDecodeBounds = false
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
            withContext(Dispatchers.Main) { bitmap = bmp }
        }
    }

    @SuppressLint("MissingPermission")
    fun startLocationUpdates(context: Context) {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(500L)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                val geoPoint = GeoPoint(location.latitude, location.longitude)
                currentLocation = geoPoint
                currentBearing = location.bearing
                accuracyMeters = location.accuracy

                if (isRecordingTrack) {
                    trackPoints = trackPoints + geoPoint
                }

                val cal = calibration ?: return
                if (cal.anchorPoints.size >= 2) {
                    val imagePixel = GeoMathUtil.geoToPixel(geoPoint, cal.anchorPoints)
                    val bmp = bitmap
                    if (bmp != null) {
                        isOutsideCalibration = GeoMathUtil.isPointOutsideBounds(
                            imagePixel, bmp.width.toFloat(), bmp.height.toFloat()
                        )
                    }
                }
            }
        }

        locationCallback = callback
        client.requestLocationUpdates(request, callback, null)
    }

    fun stopLocationUpdates(context: Context) {
        val callback = locationCallback ?: return
        LocationServices.getFusedLocationProviderClient(context).removeLocationUpdates(callback)
        locationCallback = null
    }

    fun toggleTrackRecording() {
        isRecordingTrack = !isRecordingTrack
    }

    fun clearTrack() {
        trackPoints = emptyList()
    }

    /**
     * Returns the screen-space position of the current GPS location on the overlay.
     */
    fun currentLocationScreenPosition(screenWidth: Float, screenHeight: Float): Offset? {
        val location = currentLocation ?: return null
        val cal = calibration ?: return null
        val bmp = bitmap ?: return null
        if (cal.anchorPoints.size < 2) return null

        val imagePixel = GeoMathUtil.geoToPixel(location, cal.anchorPoints)
        return GeoMathUtil.imagePixelToScreen(
            imagePixel = imagePixel,
            offsetX = transformState.offsetX,
            offsetY = transformState.offsetY,
            rotation = transformState.rotation,
            scale = transformState.scale,
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            imageWidth = bmp.width.toFloat(),
            imageHeight = bmp.height.toFloat()
        )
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
