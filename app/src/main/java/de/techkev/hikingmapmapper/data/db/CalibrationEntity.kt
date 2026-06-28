package de.techkev.hikingmapmapper.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import de.techkev.hikingmapmapper.data.model.AnchorPoint
import de.techkev.hikingmapmapper.data.model.MapTransform

@Entity(tableName = "calibrations")
@TypeConverters(CalibrationConverters::class)
data class CalibrationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val photoUri: String,
    val createdAt: Long,
    val transform: MapTransform,
    val anchorPoints: List<AnchorPoint>
)

class CalibrationConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromMapTransform(value: MapTransform): String = gson.toJson(value)

    @TypeConverter
    fun toMapTransform(value: String): MapTransform = gson.fromJson(value, MapTransform::class.java)

    @TypeConverter
    fun fromAnchorPoints(value: List<AnchorPoint>): String = gson.toJson(value)

    @TypeConverter
    fun toAnchorPoints(value: String): List<AnchorPoint> {
        val type = object : TypeToken<List<AnchorPoint>>() {}.type
        return gson.fromJson(value, type)
    }
}
