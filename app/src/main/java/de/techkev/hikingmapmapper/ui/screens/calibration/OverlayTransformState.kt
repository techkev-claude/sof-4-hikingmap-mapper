package de.techkev.hikingmapmapper.ui.screens.calibration

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import de.techkev.hikingmapmapper.data.model.MapTransform

class OverlayTransformState(initial: MapTransform = MapTransform()) {
    var offsetX by mutableFloatStateOf(initial.offsetX)
    var offsetY by mutableFloatStateOf(initial.offsetY)
    var rotation by mutableFloatStateOf(initial.rotation)
    var scale by mutableFloatStateOf(initial.scale)
    var alpha by mutableFloatStateOf(initial.alpha)

    fun toMapTransform(
        mapCenterLat: Double = 0.0,
        mapCenterLng: Double = 0.0,
        mapZoom: Float = 10f
    ) = MapTransform(
        offsetX = offsetX,
        offsetY = offsetY,
        rotation = rotation,
        scale = scale,
        alpha = alpha,
        mapCenterLat = mapCenterLat,
        mapCenterLng = mapCenterLng,
        mapZoom = mapZoom
    )

    fun applyFrom(transform: MapTransform) {
        offsetX = transform.offsetX
        offsetY = transform.offsetY
        rotation = transform.rotation
        scale = transform.scale
        alpha = transform.alpha
    }
}
