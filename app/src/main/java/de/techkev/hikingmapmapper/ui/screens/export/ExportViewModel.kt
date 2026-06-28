package de.techkev.hikingmapmapper.ui.screens.export

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.techkev.hikingmapmapper.data.model.Calibration
import de.techkev.hikingmapmapper.data.model.GeoPoint
import de.techkev.hikingmapmapper.data.repository.CalibrationRepository
import de.techkev.hikingmapmapper.util.ExportUtil
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExportViewModel @Inject constructor(
    private val repository: CalibrationRepository
) : ViewModel() {

    var calibration: Calibration? by mutableStateOf(null)
        private set

    var exportStatus: String? by mutableStateOf(null)

    fun load(calibrationId: Long) {
        viewModelScope.launch {
            calibration = repository.getCalibrationById(calibrationId)
        }
    }

    fun exportJson(context: Context) {
        val cal = calibration ?: return
        val uri = ExportUtil.exportCalibrationAsJson(cal, context)
        if (uri != null) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Kalibrierung teilen"))
            exportStatus = "JSON exportiert"
        } else {
            exportStatus = "Export fehlgeschlagen"
        }
    }

    fun exportGpx(context: Context, trackPoints: List<GeoPoint>) {
        val cal = calibration ?: return
        val uri = ExportUtil.exportTrackAsGpx(cal.name, trackPoints, context)
        if (uri != null) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/gpx+xml"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Track teilen"))
            exportStatus = "GPX exportiert"
        } else {
            exportStatus = "GPX-Export fehlgeschlagen"
        }
    }
}
