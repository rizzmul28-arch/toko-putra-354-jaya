package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldLeaf

@Composable
fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                color = textColor.copy(alpha = 0.7f),
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = textColor.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OutlineMetricCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color = EmeraldPrimary,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = CardStroke(1.dp, accentColor.copy(alpha = 0.2f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = scaleColorForBalance(accentColor)
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
        }
    }
}

private fun scaleColorForBalance(original: Color): Color {
    // Simply return the original, or adjust
    return original
}

@Composable
fun CardStroke(width: Dp, color: Color) = CardDefaults.outlinedCardBorder().copy(width = width, brush = androidx.compose.ui.graphics.SolidColor(color))

// Custom Native Chart Component drawn via Canvas
@Composable
fun SimpleLineChart(
    data: List<Double>,
    labels: List<String>,
    modifier: Modifier = Modifier
) {
    val emerald = EmeraldPrimary
    val gold = GoldLeaf
    
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        if (data.isEmpty()) {
            Text(
                text = "Belum Ada Data Tren",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            Column {
                Text(
                    text = "Aktivitas Penjualan Harian",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = emerald,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                ) {
                    val width = size.width
                    val height = size.height
                    val maxVal = maxOf(100.0, data.maxOrNull() ?: 1.0)
                    
                    val pointsCount = data.size
                    val spacingX = width / (pointsCount - 1).coerceAtLeast(1)
                    
                    // Draw horizontal baseline
                    drawLine(
                        color = Color.LightGray.copy(alpha = 0.4f),
                        start = Offset(0f, height),
                        end = Offset(width, height),
                        strokeWidth = 2f
                    )
                    
                    val points = data.mapIndexed { idx, valItem ->
                        val x = idx * spacingX
                        val ratio = valItem / maxVal
                        val y = height - (ratio * (height - 20f)).toFloat()
                        Offset(x, y)
                    }
                    
                    // Connect lines
                    for (i in 0 until points.size - 1) {
                        drawLine(
                            color = emerald,
                            start = points[i],
                            end = points[i + 1],
                            strokeWidth = 5f
                        )
                    }
                    
                    // Draw node dots
                    points.forEach { pt ->
                        drawCircle(
                            color = gold,
                            radius = 6f,
                            center = pt
                        )
                        drawCircle(
                            color = emerald,
                            radius = 4f,
                            center = pt
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    labels.forEach { lbl ->
                        Text(
                            text = lbl,
                            fontSize = 8.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(0.5f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

// Custom Native Bar Chart Component drawn via Canvas
@Composable
fun SimpleBarChart(
    data: List<Double>,
    labels: List<String>,
    modifier: Modifier = Modifier
) {
    val primaryColor = EmeraldPrimary
    
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        if (data.isEmpty()) {
            Text(
                text = "Belum Ada Data Distribusi",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            Column {
                Text(
                    text = "Distribusi Category Terlaris",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                ) {
                    val width = size.width
                    val height = size.height
                    val maxVal = maxOf(1.0, data.maxOrNull() ?: 1.0)
                    
                    val barCount = data.size
                    val spacing = 15f
                    val totalSpacing = spacing * (barCount + 1)
                    val barWidth = (width - totalSpacing) / barCount
                    
                    // Draw baseline
                    drawLine(
                        color = Color.LightGray.copy(alpha = 0.4f),
                        start = Offset(0f, height),
                        end = Offset(width, height),
                        strokeWidth = 2f
                    )
                    
                    for (i in 0 until barCount) {
                        val x = spacing + i * (barWidth + spacing)
                        val valPercent = data[i] / maxVal
                        val barHeight = (valPercent * (height - 15f)).toFloat()
                        val y = height - barHeight
                        
                        drawRect(
                            color = primaryColor.copy(alpha = 0.15f + (0.8f * (i.toFloat()/barCount).coerceIn(0f, 1f))),
                            topLeft = Offset(x, y),
                            size = Size(barWidth, barHeight)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    labels.forEach { lbl ->
                        Text(
                            text = lbl,
                            fontSize = 8.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(0.6f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
