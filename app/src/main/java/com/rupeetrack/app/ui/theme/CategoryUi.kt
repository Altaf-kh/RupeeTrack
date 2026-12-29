package com.rupeetrack.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Pending
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeetrack.app.data.local.CustomCategoryEntity
import com.rupeetrack.app.data.local.TransactionCategory

val CUSTOM_CATEGORY_COLORS: List<Long> = listOf(
    0xFFF59E0B, // Amber
    0xFF0EA5E9, // Sky Blue
    0xFF10B981, // Emerald
    0xFFDB2777, // Pink
    0xFF7C3AED, // Violet
    0xFFF97316, // Orange
    0xFF0D9488, // Teal
    0xFF64748B, // Slate
    0xFFDC2626, // Red
    0xFF2563EB  // Royal Blue
)

fun TransactionCategory.color(): Color = when (this) {
    TransactionCategory.BILLS -> Color(0xFF10B981)          // Green receipt
    TransactionCategory.EMI -> Color(0xFF4B5563)            // Charcoal bars
    TransactionCategory.ENTERTAINMENT -> Color(0xFF2563EB)  // Royal blue stars
    TransactionCategory.FOOD -> Color(0xFFDB2777)           // Magenta fork & knife
    TransactionCategory.FUEL -> Color(0xFFF59E0B)           // Amber fuel pump
    TransactionCategory.GROCERIES -> Color(0xFF22C55E)      // Bright green basket
    TransactionCategory.HEALTH -> Color(0xFFF59E0B)         // Orange-amber heart pulse
    TransactionCategory.INVESTMENT -> Color(0xFF546E7A)     // Slate piggy bank
    TransactionCategory.OTHER -> Color(0xFFF97316)          // Orange circled dots
    TransactionCategory.SHOPPING -> Color(0xFF0EA5E9)       // Sky-blue shopping cart
    TransactionCategory.TRANSFERS -> Color(0xFF9333EA)      // Purple swap arrows
    TransactionCategory.TRANSPORT -> Color(0xFF7C3AED)      // Violet travel bag
    TransactionCategory.SALARY -> Color(0xFF0D9488)         // Teal wallet
}

fun TransactionCategory.icon(): ImageVector = when (this) {
    TransactionCategory.BILLS -> Icons.Rounded.Description
    TransactionCategory.EMI -> Icons.Rounded.SignalCellularAlt
    TransactionCategory.ENTERTAINMENT -> Icons.Rounded.AutoAwesome
    TransactionCategory.FOOD -> Icons.Rounded.Restaurant
    TransactionCategory.FUEL -> Icons.Rounded.LocalGasStation
    TransactionCategory.GROCERIES -> Icons.Rounded.ShoppingBasket
    TransactionCategory.HEALTH -> Icons.Rounded.MonitorHeart
    TransactionCategory.INVESTMENT -> Icons.Rounded.Savings
    TransactionCategory.OTHER -> Icons.Rounded.Pending
    TransactionCategory.SHOPPING -> Icons.Rounded.ShoppingCart
    TransactionCategory.TRANSFERS -> Icons.Rounded.SwapHoriz
    TransactionCategory.TRANSPORT -> Icons.Rounded.Work
    TransactionCategory.SALARY -> Icons.Rounded.AccountBalanceWallet
}

fun resolveCategoryColor(
    category: TransactionCategory,
    customCategoryName: String?,
    customCategories: List<CustomCategoryEntity>
): Color {
    if (!customCategoryName.isNullOrBlank()) {
        val found = customCategories.find { it.name.equals(customCategoryName, ignoreCase = true) }
        if (found != null) return Color(found.colorHex)
        // Deterministic fallback color based on name hash
        val idx = kotlin.math.abs(customCategoryName.hashCode()) % CUSTOM_CATEGORY_COLORS.size
        return Color(CUSTOM_CATEGORY_COLORS[idx])
    }
    return category.color()
}

/**
 * Clean white circular category badge with soft shadow and vibrant flat icon
 * (or bold colored first-letter monogram for custom categories).
 */
@Composable
fun CategoryCircleIcon(
    category: TransactionCategory,
    modifier: Modifier = Modifier,
    customCategoryName: String? = null,
    customColor: Color? = null,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    selected: Boolean = false
) {
    val tint = customColor ?: category.color()
    val hasCustom = !customCategoryName.isNullOrBlank()

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = Color.White,
        shadowElevation = if (selected) 4.dp else 2.dp,
        border = if (selected) BorderStroke(2.dp, tint) else BorderStroke(0.6.dp, Color(0xFFE5E7EB))
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) tint.copy(alpha = 0.08f) else Color.White)
        ) {
            if (hasCustom) {
                val initial = customCategoryName!!.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                Text(
                    text = initial,
                    color = tint,
                    fontSize = (iconSize.value * 0.92f).sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = category.icon(),
                    contentDescription = category.displayName,
                    tint = tint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

fun bankAccentColor(bankName: String): Color {
    return when {
        bankName.contains("HDFC", ignoreCase = true) -> Color(0xFF1D4ED8)
        bankName.contains("ICICI", ignoreCase = true) -> Color(0xFFEA580C)
        bankName.contains("SBI", ignoreCase = true) -> Color(0xFF0284C7)
        bankName.contains("Kotak", ignoreCase = true) -> Color(0xFFDC2626)
        bankName.contains("Axis", ignoreCase = true) -> Color(0xFF9F1239)
        bankName.contains("Paytm", ignoreCase = true) -> Color(0xFF0891B2)
        bankName.contains("PhonePe", ignoreCase = true) -> Color(0xFF7C3AED)
        bankName.contains("GPay", ignoreCase = true) -> Color(0xFF2563EB)
        bankName.contains("Cash", ignoreCase = true) -> Color(0xFF059669)
        else -> TealSecondary
    }
}
