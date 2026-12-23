package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

private data class SigStroke(val points: MutableList<Offset>)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignatureCaptureSheet(
    defaultSignerName: String,
    docTitle: String,
    onDismiss: () -> Unit,
    onSaveSignature: (signerName: String, bitmap: Bitmap) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var signerName by remember(defaultSignerName) { mutableStateOf(defaultSignerName) }
    val strokes = remember { mutableStateListOf<SigStroke>() }
    var redrawTick by remember { mutableIntStateOf(0) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    val hasInk = strokes.isNotEmpty() && strokes.any { it.points.size >= 2 }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Homeowner Sign-Off", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = docTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close signature pad")
                }
            }

            OutlinedTextField(
                value = signerName,
                onValueChange = { signerName = it.take(100) },
                label = { Text("Printed Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signature_signer_name_input")
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { start ->
                                strokes.add(SigStroke(mutableListOf(start)))
                                redrawTick++
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                strokes.lastOrNull()?.points?.add(change.position)
                                redrawTick++
                            }
                        )
                    }
                    .testTag("signature_canvas")
            ) {
                if (!hasInk) {
                    Text(
                        text = "Sign here with your finger",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF94A39D),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                // Baseline guide
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 34.dp)
                        .height(1.dp)
                        .background(Color(0xFFD6DCD4))
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Read tick so Compose redraws on drag updates
                    val unused = redrawTick
                    val path = Path()
                    strokes.forEach { stroke ->
                        if (stroke.points.isNotEmpty()) {
                            path.reset()
                            path.moveTo(stroke.points[0].x, stroke.points[0].y)
                            for (i in 1 until stroke.points.size) {
                                path.lineTo(stroke.points[i].x, stroke.points[i].y)
                            }
                            drawPath(
                                path = path,
                                color = Color(0xFF0E2920),
                                style = Stroke(
                                    width = 6f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                    if (unused < 0) drawCircle(Color.Transparent, radius = 0f)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        strokes.clear()
                        redrawTick++
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.45f)
                        .height(50.dp)
                        .testTag("signature_clear_button")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear")
                }
                Button(
                    onClick = {
                        val bmp = renderSignatureBitmap(
                            strokes = strokes,
                            sourceW = canvasSize.width.coerceAtLeast(1),
                            sourceH = canvasSize.height.coerceAtLeast(1)
                        )
                        onSaveSignature(signerName.trim(), bmp)
                    },
                    enabled = hasInk,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.55f)
                        .height(50.dp)
                        .testTag("signature_save_button")
                ) {
                    Text("Save Approval")
                }
            }
        }
    }
}

private fun renderSignatureBitmap(
    strokes: List<SigStroke>,
    sourceW: Int,
    sourceH: Int
): Bitmap {
    val outW = 900
    val outH = 300
    val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(AndroidColor.TRANSPARENT)

    val scaleX = outW.toFloat() / sourceW.toFloat()
    val scaleY = outH.toFloat() / sourceH.toFloat()
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#0E2920")
        style = AndroidPaint.Style.STROKE
        strokeWidth = 7f
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }
    val path = AndroidPath()
    strokes.forEach { stroke ->
        if (stroke.points.isNotEmpty()) {
            path.reset()
            path.moveTo(stroke.points[0].x * scaleX, stroke.points[0].y * scaleY)
            for (i in 1 until stroke.points.size) {
                path.lineTo(stroke.points[i].x * scaleX, stroke.points[i].y * scaleY)
            }
            canvas.drawPath(path, paint)
        }
    }
    return bitmap
}
