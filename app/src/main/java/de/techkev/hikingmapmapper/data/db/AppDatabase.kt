package de.techkev.hikingmapmapper.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [CalibrationEntity::class], version = 1, exportSchema = false)
@TypeConverters(CalibrationConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun calibrationDao(): CalibrationDao
}
