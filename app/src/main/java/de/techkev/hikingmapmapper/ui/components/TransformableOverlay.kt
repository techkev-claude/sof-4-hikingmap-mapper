package de.techkev.hikingmapmapper.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import de.techkev.hikingmapmapper.ui.screens.calibration.OverlayTransformState

@Composable
fun TransformableOverlay(
    bitmap: Bitmap,
    transformState: OverlayTransformState,
    isOverlayMode: Boolean,
    modifier: Modifier = Modifier
) {
    val imageBitmap = bitmap.asImageBitmap()

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .then(
                if (isOverlayMode) {
                    Modifier.pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, rotation ->
                            transformState.offsetX += pan.x
                            transformState.offsetY += pan.y
                            transformState.scale = (transformState.scale * zoom).coerceIn(0.1f, 20f)
                            transformState.rotation += rotation
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        withTransform({
            translate(
                left = transformState.offsetX + size.width / 2f,
                top = transformState.offsetY + size.height / 2f
            )
            rotate(transformState.rotation)
            scale(transformState.scale, transformState.scale)
            translate(-imageBitmap.width / 2f, -imageBitmap.height / 2f)
        }) {
            drawImage(
                image = imageBitmap,
                alpha = transformState.alpha
            )
        }
    }
}
