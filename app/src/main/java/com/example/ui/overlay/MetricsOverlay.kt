package com.example.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.telemetry.JvmMemoryMetrics

@Composable
fun MetricsOverlay(
    jvmMetrics: JvmMemoryMetrics,
    cpuUsage: Float,
    targetPackage: String,
    avgInferenceMs: Float,
    totalDispatched: Int,
    lastAction: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        modifier = modifier.fillMaxWidth().testTag("metrics_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "EDGE COMPUTATION AND PROCESS SCHEDULER",
                color = Color(0xFF00FFCC),
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(12.dp))

            // First metrics row: Resources
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("CPU Load", color = Color.Gray, fontSize = 9.sp)
                    Text(
                        text = "${"%.1f".format(cpuUsage)}%",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { cpuUsage / 100f },
                        color = Color(0xFF00FFCC),
                        trackColor = Color(0xFF334155),
                        modifier = Modifier.fillMaxWidth().height(4.dp)
                    )
                }

                Spacer(modifier = Modifier.width(20.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text("JVM Free Sandbox Info", color = Color.Gray, fontSize = 9.sp)
                    val memoryRatio = if (jvmMetrics.jvmMaxMb > 0) jvmMetrics.jvmUsedMb.toFloat() / jvmMetrics.jvmMaxMb else 0f
                    Text(
                        text = "${jvmMetrics.jvmUsedMb}MB / ${jvmMetrics.jvmMaxMb}MB",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { memoryRatio },
                        color = Color(0xFFD97706),
                        trackColor = Color(0xFF334155),
                        modifier = Modifier.fillMaxWidth().height(4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Second row: Inference & Action counts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Research Target Package", color = Color.Gray, fontSize = 9.sp)
                    Text(
                        text = targetPackage,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("Model Inference Latency", color = Color.Gray, fontSize = 9.sp)
                    Text(
                        text = "${"%.1f".format(avgInferenceMs)} ms",
                        color = if (avgInferenceMs < 30) Color(0xFF00FFCC) else Color.Yellow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Gesture Dispatched", color = Color.Gray, fontSize = 9.sp)
                    Text(
                        text = "$totalDispatched items queued",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("Last Tactical Cue Status", color = Color.Gray, fontSize = 9.sp)
                    Text(
                        text = lastAction,
                        color = Color(0xFF38BDF8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
