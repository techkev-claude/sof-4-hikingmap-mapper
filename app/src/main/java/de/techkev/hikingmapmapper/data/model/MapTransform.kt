package de.techkev.hikingmapmapper.data.model

data class MapTransform(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotation: Float = 0f,
    val scale: Float = 1f,
    val alpha: Float = 0.5f,
    val mapCenterLat: Double = 0.0,
    val mapCenterLng: Double = 0.0,
    val mapZoom: Float = 10f
)
