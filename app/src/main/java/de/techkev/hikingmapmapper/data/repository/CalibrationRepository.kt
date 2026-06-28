package de.techkev.hikingmapmapper.data.repository

import de.techkev.hikingmapmapper.data.db.CalibrationDao
import de.techkev.hikingmapmapper.data.db.CalibrationEntity
import de.techkev.hikingmapmapper.data.model.Calibration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalibrationRepository @Inject constructor(
    private val dao: CalibrationDao
) {
    fun getAllCalibrationsFlow(): Flow<List<Calibration>> =
        dao.getAllCalibrations().map { it.map(CalibrationEntity::toModel) }

    suspend fun saveCalibration(calibration: Calibration): Long =
        dao.insertCalibration(calibration.toEntity())

    suspend fun deleteCalibration(id: Long) = dao.deleteCalibration(id)

    suspend fun getCalibrationById(id: Long): Calibration? =
        dao.getCalibrationById(id)?.toModel()
}

private fun CalibrationEntity.toModel() = Calibration(
    id = id, name = name, photoUri = photoUri,
    createdAt = createdAt, transform = transform, anchorPoints = anchorPoints
)

private fun Calibration.toEntity() = CalibrationEntity(
    id = id, name = name, photoUri = photoUri,
    createdAt = createdAt, transform = transform, anchorPoints = anchorPoints
)
