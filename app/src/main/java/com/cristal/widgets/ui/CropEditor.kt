package com.cristal.widgets.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cristal.widgets.data.Crop
import com.cristal.widgets.data.PhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Editor de encuadre a pantalla completa: pellizca para acercar y arrastra para mover,
 * como al poner la foto de perfil en WhatsApp. El marco tiene la forma real del widget.
 */
@Composable
fun CropEditor(
    file: File,
    aspect: Float,
    initial: Crop,
    cornerFraction: Float,
    onDismiss: () -> Unit,
    onSave: (Crop) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val image by produceState<ImageBitmap?>(null, file.path) {
            value = withContext(Dispatchers.IO) { PhotoStore.decode(file, 1600)?.asImageBitmap() }
        }
        var zoom by remember { mutableFloatStateOf(initial.zoom.coerceIn(1f, 6f)) }
        var cx by remember { mutableFloatStateOf(initial.cx) }
        var cy by remember { mutableFloatStateOf(initial.cy) }

        Column(Modifier.fillMaxSize().background(Color.Black)) {
            Text(
                "Encuadre",
                style = IosType.headline,
                color = Color.White,
                modifier = Modifier.statusBarsPadding().padding(top = 16.dp).align(Alignment.CenterHorizontally),
            )
            Text(
                "Pellizca para acercar · arrastra para mover",
                style = IosType.footnote,
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.padding(top = 4.dp).align(Alignment.CenterHorizontally),
            )
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(20.dp), contentAlignment = Alignment.Center) {
                val maxW = constraints.maxWidth.toFloat()
                val maxH = constraints.maxHeight.toFloat()
                // Marco con la forma del widget
                val fw: Float
                val fh: Float
                if (maxW / maxH > aspect) {
                    fh = maxH
                    fw = maxH * aspect
                } else {
                    fw = maxW
                    fh = maxW / aspect
                }
                val img = image

                /** Mantiene el centro dentro de lo posible para que la foto siempre cubra el marco. */
                fun clamp(im: ImageBitmap) {
                    val scale = max(fw / im.width, fh / im.height) * zoom
                    val hw = (fw / scale) / 2f / im.width
                    val hh = (fh / scale) / 2f / im.height
                    cx = cx.coerceIn(hw.coerceAtMost(0.5f), (1f - hw).coerceAtLeast(0.5f))
                    cy = cy.coerceIn(hh.coerceAtMost(0.5f), (1f - hh).coerceAtLeast(0.5f))
                }

                Canvas(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(img, fw, fh) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                val im = img ?: return@detectTransformGestures
                                zoom = (zoom * gestureZoom).coerceIn(1f, 6f)
                                val scale = max(fw / im.width, fh / im.height) * zoom
                                cx -= pan.x / (scale * im.width)
                                cy -= pan.y / (scale * im.height)
                                clamp(im)
                            }
                        },
                ) {
                    val im = img ?: return@Canvas
                    clamp(im)
                    val scale = max(fw / im.width, fh / im.height) * zoom
                    val frameLeft = (size.width - fw) / 2f
                    val frameTop = (size.height - fh) / 2f
                    val left = cx * im.width * scale - fw / 2f
                    val top = cy * im.height * scale - fh / 2f
                    drawImage(
                        image = im,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(im.width, im.height),
                        dstOffset = IntOffset((frameLeft - left).roundToInt(), (frameTop - top).roundToInt()),
                        dstSize = IntSize((im.width * scale).roundToInt(), (im.height * scale).roundToInt()),
                    )
                    val r = cornerFraction.coerceIn(0f, 0.5f) * minOf(fw, fh)
                    val frame = Path().apply {
                        addRoundRect(RoundRect(frameLeft, frameTop, frameLeft + fw, frameTop + fh, CornerRadius(r, r)))
                    }
                    clipPath(frame, clipOp = ClipOp.Difference) {
                        drawRect(Color.Black.copy(alpha = 0.62f))
                    }
                    drawPath(frame, Color.White.copy(alpha = 0.9f), style = Stroke(width = 2.dp.toPx()))
                }
            }
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PillButton("Cancelar", Modifier.weight(1f), filled = false, onClick = onDismiss)
                PillButton("Centrar", Modifier.weight(1f), filled = false) {
                    zoom = 1f
                    cx = 0.5f
                    cy = 0.5f
                }
                PillButton("Listo", Modifier.weight(1f)) { onSave(Crop(zoom, cx, cy)) }
            }
        }
    }
}
