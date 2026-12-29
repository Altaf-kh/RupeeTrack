package com.rupeetrack.app.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.rupeetrack.app.data.local.TransactionCategory

fun TransactionCategory.color(): Color = when (this) {
    TransactionCategory.FOOD -> CatFood
    TransactionCategory.GROCERIES -> CatGroceries
    TransactionCategory.TRANSPORT -> CatTransport
    TransactionCategory.SHOPPING -> CatShopping
    TransactionCategory.BILLS -> CatBills
    TransactionCategory.HEALTH -> CatHealth
    TransactionCategory.ENTERTAINMENT -> CatEntertainment
    TransactionCategory.TRANSFERS -> CatTransfers
    TransactionCategory.SALARY -> CatSalary
    TransactionCategory.OTHER -> CatOther
}

fun TransactionCategory.icon(): ImageVector = when (this) {
    TransactionCategory.FOOD -> Icons.Rounded.Restaurant
    TransactionCategory.GROCERIES -> Icons.Rounded.LocalGroceryStore
    TransactionCategory.TRANSPORT -> Icons.Rounded.DirectionsCar
    TransactionCategory.SHOPPING -> Icons.Rounded.ShoppingBag
    TransactionCategory.BILLS -> Icons.Rounded.Bolt
    TransactionCategory.HEALTH -> Icons.Rounded.MedicalServices
    TransactionCategory.ENTERTAINMENT -> Icons.Rounded.Movie
    TransactionCategory.TRANSFERS -> Icons.Rounded.SwapHoriz
    TransactionCategory.SALARY -> Icons.Rounded.AccountBalanceWallet
    TransactionCategory.OTHER -> Icons.Rounded.MoreHoriz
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
