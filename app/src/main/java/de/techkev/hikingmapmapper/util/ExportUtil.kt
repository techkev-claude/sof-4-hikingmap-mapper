package de.techkev.hikingmapmapper.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import de.techkev.hikingmapmapper.data.model.AnchorPoint
import de.techkev.hikingmapmapper.data.model.Calibration
import de.techkev.hikingmapmapper.data.model.GeoPoint
import de.techkev.hikingmapmapper.data.model.MapTransform
import java.io.File

object ExportUtil {

    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    data class ExportFormat(
        val version: String = "1.0",
        val name: String,
        val createdAt: Long,
        val photoUri: String,
        val transform: MapTransform,
        val anchorPoints: List<AnchorPoint>
    )

    fun exportCalibrationAsJson(calibration: Calibration, context: Context): Uri? {
        return runCatching {
            val exportDir = File(context.filesDir, "exports").also { it.mkdirs() }
            val safeName = calibration.name.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val file = File(exportDir, "${safeName}_${calibration.createdAt}.json")

            file.writeText(
                gson.toJson(
                    ExportFormat(
                        name = calibration.name,
                        createdAt = calibration.createdAt,
                        photoUri = calibration.photoUri,
                        transform = calibration.transform,
                        anchorPoints = calibration.anchorPoints
                    )
                )
            )

            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }

    fun importCalibrationFromJson(uri: Uri, context: Context): Calibration? {
        return runCatching {
            val json = context.contentResolver.openInputStream(uri)
                ?.bufferedReader()?.readText() ?: return null

            val raw = gson.fromJson(json, Map::class.java)
            val name = raw["name"] as? String ?: "Imported"
            val createdAt = (raw["createdAt"] as? Double)?.toLong() ?: System.currentTimeMillis()
            val photoUri = raw["photoUri"] as? String ?: ""

            val transform = gson.fromJson(
                gson.toJson(raw["transform"]),
                MapTransform::class.java
            )
            val anchorPoints: List<AnchorPoint> = gson.fromJson(
                gson.toJson(raw["anchorPoints"]),
                object : TypeToken<List<AnchorPoint>>() {}.type
            )

            Calibration(
                name = name,
                photoUri = photoUri,
                createdAt = createdAt,
                transform = transform,
                anchorPoints = anchorPoints
            )
        }.getOrNull()
    }

    fun exportTrackAsGpx(
        trackName: String,
        trackPoints: List<GeoPoint>,
        context: Context
    ): Uri? {
        return runCatching {
            val exportDir = File(context.filesDir, "exports").also { it.mkdirs() }
            val safeName = trackName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val file = File(exportDir, "${safeName}_track_${System.currentTimeMillis()}.gpx")

            val gpx = buildString {
                appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
                appendLine("""<gpx version="1.1" creator="HikingMapMapper">""")
                appendLine("""  <trk><name>$trackName</name><trkseg>""")
                trackPoints.forEach { pt ->
                    appendLine("""    <trkpt lat="${pt.lat}" lon="${pt.lng}"></trkpt>""")
                }
                appendLine("""  </trkseg></trk>""")
                appendLine("""</gpx>""")
            }

            file.writeText(gpx)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }
}
