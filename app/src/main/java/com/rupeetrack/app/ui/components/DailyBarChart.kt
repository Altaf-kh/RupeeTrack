package com.rupeetrack.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rupeetrack.app.ui.DailySpendPoint
import com.rupeetrack.app.ui.theme.HeroGlow
import com.rupeetrack.app.ui.theme.TealPrimary
import com.rupeetrack.app.util.FormatUtils

@Composable
fun DailyBarChart(
    points: List<DailySpendPoint>,
    modifier: Modifier = Modifier
) {
    val maxAmount = (points.maxOfOrNull { it.amount } ?: 0.0).coerceAtLeast(1.0)
    var selectedIndex by remember(points) {
        mutableStateOf(points.indexOfLast { it.isToday }.takeIf { it >= 0 })
    }
    val selectedPoint = selectedIndex?.let { points.getOrNull(it) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Last 7 Days",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = selectedPoint?.let {
                        "${it.label} • ${FormatUtils.formatCurrency(it.amount, false)}"
                    } ?: "Tap a bar to inspect daily spend",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (selectedPoint != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = FormatUtils.formatCurrency(selectedPoint.amount, false),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Graph-paper lined bar plot
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            // Dashed ruled gridlines
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 22.dp)
                    .height(92.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                PaperDashedDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                PaperDashedDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                PaperDashedDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                points.forEachIndexed { index, point ->
                    val isSelected = selectedIndex == index
                    val targetRatio = if (point.amount > 0.0) {
                        (point.amount / maxAmount).toFloat().coerceIn(0.08f, 1f)
                    } else {
                        0.04f
                    }
                    val animatedRatio by animateFloatAsState(
                        targetValue = targetRatio,
                        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
                        label = "bar_$index"
                    )

                    val barColor = when {
                        point.amount <= 0.0 -> MaterialTheme.colorScheme.surfaceVariant
                        point.isToday -> HeroGlow
                        isSelected -> TealPrimary
                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    }
                    val barBorder = when {
                        point.amount <= 0.0 -> MaterialTheme.colorScheme.outline
                        point.isToday || isSelected -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { selectedIndex = index },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (isSelected && point.amount > 0.0) {
                            Text(
                                text = formatCompactRupee(point.amount),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        } else {
                            Spacer(modifier = Modifier.height(18.dp))
                        }

                        Box(
                            modifier = Modifier
                                .height(92.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.56f)
                                    .height((92.dp * animatedRatio))
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(barColor)
                                    .border(
                                        BorderStroke(1.dp, barBorder),
                                        RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                                    )
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = point.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (point.isToday || isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (point.isToday || isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun formatCompactRupee(amount: Double): String {
    return when {
        amount >= 100_000 -> "₹${"%.1f".format(amount / 100_000)}L"
        amount >= 1_000 -> "₹${"%.1f".format(amount / 1_000)}k"
        else -> "₹${amount.toInt()}"
    }
}
