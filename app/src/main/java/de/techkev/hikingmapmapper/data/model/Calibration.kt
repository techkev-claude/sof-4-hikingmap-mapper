package de.techkev.hikingmapmapper.data.model

data class Calibration(
    val id: Long = 0,
    val name: String,
    val photoUri: String,
    val createdAt: Long,
    val transform: MapTransform,
    val anchorPoints: List<AnchorPoint> = emptyList()
)
