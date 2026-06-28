package de.techkev.hikingmapmapper.data.model

data class GeoPoint(val lat: Double, val lng: Double)

data class AnchorPoint(
    val pixelX: Float,
    val pixelY: Float,
    val geoPoint: GeoPoint
)
