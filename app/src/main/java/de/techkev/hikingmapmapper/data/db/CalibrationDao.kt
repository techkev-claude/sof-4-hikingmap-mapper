package de.techkev.hikingmapmapper.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CalibrationDao {
    @Query("SELECT * FROM calibrations ORDER BY createdAt DESC")
    fun getAllCalibrations(): Flow<List<CalibrationEntity>>

    @Query("SELECT * FROM calibrations WHERE id = :id")
    suspend fun getCalibrationById(id: Long): CalibrationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalibration(calibration: CalibrationEntity): Long

    @Query("DELETE FROM calibrations WHERE id = :id")
    suspend fun deleteCalibration(id: Long)
}
