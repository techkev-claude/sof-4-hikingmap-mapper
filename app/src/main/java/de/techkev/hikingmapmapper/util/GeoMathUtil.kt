package de.techkev.hikingmapmapper.util

import androidx.compose.ui.geometry.Offset
import de.techkev.hikingmapmapper.data.model.AnchorPoint
import de.techkev.hikingmapmapper.data.model.GeoPoint
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object GeoMathUtil {

    /**
     * Converts a GPS coordinate to image-space pixel position using 2+ anchor points.
     * Uses affine transformation derived from anchor point pairs.
     */
    fun geoToPixel(
        geoPoint: GeoPoint,
        anchorPoints: List<AnchorPoint>
    ): Offset {
        if (anchorPoints.size < 2) return Offset.Zero

        val a1 = anchorPoints[0]
        val a2 = anchorPoints[1]

        val dGeoLng = a2.geoPoint.lng - a1.geoPoint.lng
        val dGeoLat = a2.geoPoint.lat - a1.geoPoint.lat
        val dPixX = (a2.pixelX - a1.pixelX).toDouble()
        val dPixY = (a2.pixelY - a1.pixelY).toDouble()

        val geoLen = sqrt(dGeoLng * dGeoLng + dGeoLat * dGeoLat)
        val pixLen = sqrt(dPixX * dPixX + dPixY * dPixY)
        if (geoLen == 0.0 || pixLen == 0.0) return Offset.Zero

        val scale = pixLen / geoLen

        // Angle from geo-space vector to pixel-space vector
        val geoAngle = atan2(dGeoLat, dGeoLng)
        val pixAngle = atan2(dPixY, dPixX)
        val rotAngle = pixAngle - geoAngle

        val dLng = geoPoint.lng - a1.geoPoint.lng
        val dLat = geoPoint.lat - a1.geoPoint.lat

        val rotatedX = (dLng * cos(rotAngle) - dLat * sin(rotAngle)) * scale
        val rotatedY = (dLng * sin(rotAngle) + dLat * cos(rotAngle)) * scale

        return Offset(
            x = a1.pixelX + rotatedX.toFloat(),
            y = a1.pixelY + rotatedY.toFloat()
        )
    }

    /**
     * Converts an image-space pixel position back to a GPS coordinate using 2+ anchor points.
     */
    fun pixelToGeo(
        pixelOffset: Offset,
        anchorPoints: List<AnchorPoint>
    ): GeoPoint {
        if (anchorPoints.size < 2) return GeoPoint(0.0, 0.0)

        val a1 = anchorPoints[0]
        val a2 = anchorPoints[1]

        val dGeoLng = a2.geoPoint.lng - a1.geoPoint.lng
        val dGeoLat = a2.geoPoint.lat - a1.geoPoint.lat
        val dPixX = (a2.pixelX - a1.pixelX).toDouble()
        val dPixY = (a2.pixelY - a1.pixelY).toDouble()

        val geoLen = sqrt(dGeoLng * dGeoLng + dGeoLat * dGeoLat)
        val pixLen = sqrt(dPixX * dPixX + dPixY * dPixY)
        if (geoLen == 0.0 || pixLen == 0.0) return GeoPoint(0.0, 0.0)

        val scale = geoLen / pixLen

        val geoAngle = atan2(dGeoLat, dGeoLng)
        val pixAngle = atan2(dPixY, dPixX)
        val rotAngle = geoAngle - pixAngle

        val dPx = (pixelOffset.x - a1.pixelX).toDouble()
        val dPy = (pixelOffset.y - a1.pixelY).toDouble()

        val rotatedLng = (dPx * cos(rotAngle) - dPy * sin(rotAngle)) * scale
        val rotatedLat = (dPx * sin(rotAngle) + dPy * cos(rotAngle)) * scale

        return GeoPoint(
            lat = a1.geoPoint.lat + rotatedLat,
            lng = a1.geoPoint.lng + rotatedLng
        )
    }

    /**
     * Converts image-space pixel to screen-space position, applying the overlay transform.
     */
    fun imagePixelToScreen(
        imagePixel: Offset,
        offsetX: Float,
        offsetY: Float,
        rotation: Float,
        scale: Float,
        screenWidth: Float,
        screenHeight: Float,
        imageWidth: Float,
        imageHeight: Float
    ): Offset {
        // Center of image in image coordinates
        val cx = imageWidth / 2f
        val cy = imageHeight / 2f

        // Translate to image center
        val dx = (imagePixel.x - cx) * scale
        val dy = (imagePixel.y - cy) * scale

        // Apply rotation
        val rad = rotation * PI.toFloat() / 180f
        val rotX = dx * cos(rad) - dy * sin(rad)
        val rotY = dx * sin(rad) + dy * cos(rad)

        return Offset(
            x = screenWidth / 2f + offsetX + rotX,
            y = screenHeight / 2f + offsetY + rotY
        )
    }

    /**
     * Converts a screen touch position to image-space pixel coordinates, inverting the overlay transform.
     */
    fun screenToImagePixel(
        screenPoint: Offset,
        offsetX: Float,
        offsetY: Float,
        rotation: Float,
        scale: Float,
        screenWidth: Float,
        screenHeight: Float,
        imageWidth: Float,
        imageHeight: Float
    ): Offset {
        // Translate to transform center
        val dx = screenPoint.x - (screenWidth / 2f + offsetX)
        val dy = screenPoint.y - (screenHeight / 2f + offsetY)

        // Un-rotate
        val rad = -rotation * PI.toFloat() / 180f
        val unRotX = dx * cos(rad) - dy * sin(rad)
        val unRotY = dx * sin(rad) + dy * cos(rad)

        // Un-scale
        val unScaledX = unRotX / scale
        val unScaledY = unRotY / scale

        return Offset(
            x = unScaledX + imageWidth / 2f,
            y = unScaledY + imageHeight / 2f
        )
    }

    fun isPointOutsideBounds(
        pixelOffset: Offset,
        imageWidth: Float,
        imageHeight: Float,
        margin: Float = 50f
    ): Boolean = pixelOffset.x < -margin || pixelOffset.x > imageWidth + margin ||
            pixelOffset.y < -margin || pixelOffset.y > imageHeight + margin

    fun anchorPointsAreTooClose(a1: AnchorPoint, a2: AnchorPoint, minDistance: Float = 50f): Boolean {
        val dx = a2.pixelX - a1.pixelX
        val dy = a2.pixelY - a1.pixelY
        return sqrt((dx * dx + dy * dy).toDouble()) < minDistance
    }
}
