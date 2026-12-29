package com.rupeetrack.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rupeetrack.app.data.local.TransactionCategory
import com.rupeetrack.app.ui.CategorySpend
import com.rupeetrack.app.ui.theme.color
import com.rupeetrack.app.util.FormatUtils
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun InteractiveDonutChart(
    items: List<CategorySpend>,
    totalSpent: Double,
    selectedCategory: TransactionCategory?,
    onSelectCategory: (TransactionCategory?) -> Unit,
    modifier: Modifier = Modifier,
    chartSize: Dp = 232.dp
) {
    val animationProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "donut_progress"
    )

    val selectedItem = items.find { it.category == selectedCategory }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val inkOutline = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val totalDegrees = 360f
    val gapDegrees = if (items.size > 1) 3.5f else 0f

    Box(
        modifier = modifier.size(chartSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(chartSize)
                .pointerInput(items, selectedCategory) {
                    detectTapGestures { tapOffset ->
                        if (items.isEmpty() || totalSpent <= 0.0) return@detectTapGestures
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = tapOffset.x - cx
                        val dy = tapOffset.y - cy
                        val distance = hypot(dx, dy)
                        val outerRadius = minOf(size.width, size.height) / 2f
                        val innerRadius = outerRadius * 0.50f

                        if (distance < innerRadius || distance > outerRadius) {
                            onSelectCategory(null)
                            return@detectTapGestures
                        }

                        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                        if (angle < 0f) angle += 360f

                        var cumulative = 0f
                        var tapped: TransactionCategory? = null
                        for (item in items) {
                            val sweep = (item.percentage / 100f) * totalDegrees
                            if (angle in cumulative..(cumulative + sweep)) {
                                tapped = item.category
                                break
                            }
                            cumulative += sweep
                        }
                        onSelectCategory(if (tapped == selectedCategory) null else tapped)
                    }
                }
        ) {
            val baseStroke = 26.dp.toPx()
            val selectedExtra = 9.dp.toPx()
            val inset = (baseStroke + selectedExtra) / 2f + 6.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Outer fine drafting ring
            drawCircle(
                color = inkOutline,
                radius = arcSize.width / 2f + baseStroke / 2f + 5.dp.toPx(),
                style = Stroke(width = 1.dp.toPx())
            )

            // Base paper track
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = baseStroke, cap = StrokeCap.Butt)
            )

            if (items.isEmpty() || totalSpent <= 0.0) return@Canvas

            var startAngle = -90f
            items.forEach { item ->
                val rawSweep = (item.percentage / 100f) * totalDegrees * animationProgress
                val sweep = (rawSweep - gapDegrees).coerceAtLeast(1.2f)
                val isSelected = item.category == selectedCategory
                val strokeWidth = if (isSelected) baseStroke + selectedExtra else baseStroke
                val alpha = if (selectedCategory == null || isSelected) 1f else 0.30f
                val sliceColor = item.category.color()

                drawArc(
                    color = sliceColor.copy(alpha = alpha),
                    startAngle = startAngle + gapDegrees / 2f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
                startAngle += rawSweep
            }
        }

        // Paper-bordered inner readout medallion
        Box(
            modifier = Modifier
                .size(chartSize * 0.56f)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.background)
                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (selectedItem != null) {
                    Text(
                        text = selectedItem.category.displayName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = selectedItem.category.color(),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    Text(
                        text = FormatUtils.formatCurrency(selectedItem.amount, showDecimalsIfNonZero = false),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${"%.1f".format(selectedItem.percentage)}% share",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "TOTAL SPEND",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatUtils.formatCurrency(totalSpent, showDecimalsIfNonZero = false),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (items.isNotEmpty()) "Tap a slice" else "No expenses",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
