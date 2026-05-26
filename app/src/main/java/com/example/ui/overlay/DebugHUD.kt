package com.example.ui.overlay

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vision.Detection

@Composable
fun DebugHUD(
    detections: List<Detection>,
    isProcessingActive: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp)
            .border(2.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
            .background(Color(0xFF0F172A), RoundedCornerShape(12.dp)) // Slate background
    ) {
        // Draw Simulated Game Field Background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height

            // Render PUBG horizontal HUD separators (simulation guides)
            drawLine(
                color = Color(0x3300FFCC),
                start = Offset(0f, canvasHeight * 0.85f),
                end = Offset(canvasWidth, canvasHeight * 0.85f),
                strokeWidth = 2f
            )

            // Draw Concentric Circular Tactical Sonar Radar grid (top-right simulation layout)
            val radarCenterX = canvasWidth * 0.87f
            val radarCenterY = canvasHeight * 0.22f
            val radarMaxRadius = canvasWidth * 0.08f

            // Inner, Middle, and Outer Radar Bounds
            drawCircle(
                color = Color(0x1B00FFCC),
                center = Offset(radarCenterX, radarCenterY),
                radius = radarMaxRadius,
                style = Stroke(width = 1.5f)
            )
            drawCircle(
                color = Color(0x2600FFCC),
                center = Offset(radarCenterX, radarCenterY),
                radius = radarMaxRadius * 0.66f,
                style = Stroke(width = 1f)
            )
            drawCircle(
                color = Color(0x3300FFCC),
                center = Offset(radarCenterX, radarCenterY),
                radius = radarMaxRadius * 0.33f,
                style = Stroke(width = 1f)
            )

            // Dynamic sweeping radar scan line
            val sweepTimeSec = (System.currentTimeMillis() % 2400) / 2400f
            val sweepAngleRad = sweepTimeSec * 2f * Math.PI
            val sweepEndX = radarCenterX + (radarMaxRadius * kotlin.math.cos(sweepAngleRad)).toFloat()
            val sweepEndY = radarCenterY + (radarMaxRadius * kotlin.math.sin(sweepAngleRad)).toFloat()
            drawLine(
                color = Color(0x9900FFCC),
                start = Offset(radarCenterX, radarCenterY),
                end = Offset(sweepEndX, sweepEndY),
                strokeWidth = 2f
            )

            // Crosshair simulation (center point)
            drawCircle(
                color = Color(0x8800FFCC),
                center = Offset(canvasWidth / 2, canvasHeight / 2),
                radius = 12f,
                style = Stroke(width = 2f)
            )

            // If processing is active, draw YOLO-decoded bounding boxes
            if (isProcessingActive) {
                for (det in detections) {
                    val box = det.boundingBox
                    val left = box.left * canvasWidth
                    val top = box.top * canvasHeight
                    val width = (box.right - box.left) * canvasWidth
                    val height = (box.bottom - box.top) * canvasHeight

                    // Select distinctive border lines per class
                    val color = when (det.className) {
                        "enemy player" -> Color(0xFFEF4444) // Competitor / Enemy: Red
                        "helmet" -> Color(0xFF38BDF8) // Helmet level: Sky blue
                        "knocked player" -> Color(0xFFF97316) // Downed teammate/enemy: Orange
                        "vehicle" -> Color(0xFFEC4899) // Vehicle targets: Pink
                        "loot box" -> Color(0xFFEAB308) // Elite crate info: Yellow
                        "weapon icon" -> Color(0xFFA855F7) // Armament gear: Purple
                        else -> Color(0xFF22C55E) // Aim zones: Green
                    }

                    // Draw bounding box
                    drawRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        style = Stroke(width = 3f)
                    )

                    // Draw tracking centroids
                    drawCircle(
                        color = color,
                        center = Offset(left + width / 2, top + height / 2),
                        radius = 4f
                    )

                    // Draw Corner brackets for polished tactical aesthetic
                    val cornerL = minOf(15f, width * 0.2f)
                    // Top-Left corner
                    drawLine(color = color, start = Offset(left, top), end = Offset(left + cornerL, top), strokeWidth = 5f)
                    drawLine(color = color, start = Offset(left, top), end = Offset(left, top + cornerL), strokeWidth = 5f)
                    // Bottom-Right corner
                    drawLine(color = color, start = Offset(left + width, top + height), end = Offset(left + width - cornerL, top + height), strokeWidth = 5f)
                    drawLine(color = color, start = Offset(left + width, top + height), end = Offset(left + width, top + height - cornerL), strokeWidth = 5f)
                }
            }
        }

        // Overlay status labels
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = "NEURAL COGNITIVE VIEWPORT (YOLOv8 & ByteTrack Active)",
                color = Color.LightGray,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            
            if (isProcessingActive) {
                val targetsSummary = detections.groupBy { it.className }
                    .map { "${it.value.size}x ${it.key}" }
                    .joinToString(", ")
                
                Text(
                    text = if (targetsSummary.isEmpty()) "Scanning frame..." else "Tracking: $targetsSummary",
                    color = Color(0xFF00FFCC),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            } else {
                Text(
                    text = "Engine standby. Click 'ARM EYE' to process active PUBG frames.",
                    color = Color.Yellow,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
