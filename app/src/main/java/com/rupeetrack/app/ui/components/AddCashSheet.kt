package com.rupeetrack.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rupeetrack.app.data.local.CustomCategoryEntity
import com.rupeetrack.app.data.local.TransactionCategory
import com.rupeetrack.app.data.local.TransactionType
import com.rupeetrack.app.ui.theme.CategoryCircleIcon
import com.rupeetrack.app.ui.theme.CreditGreen
import com.rupeetrack.app.ui.theme.DebitRed
import com.rupeetrack.app.ui.theme.resolveCategoryColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCashSheet(
    customCategories: List<CustomCategoryEntity>,
    onAddCustomCategory: (name: String, colorHex: Long) -> Unit,
    onDeleteCustomCategory: (CustomCategoryEntity) -> Unit,
    onDismiss: () -> Unit,
    onAdd: (
        amount: Double,
        type: TransactionType,
        merchant: String,
        category: TransactionCategory,
        customCategoryName: String?,
        note: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember { mutableStateOf(TransactionType.DEBIT) }
    var amountText by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(TransactionCategory.FOOD) }
    var customCategoryName by remember { mutableStateOf<String?>(null) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var amountError by remember { mutableStateOf<String?>(null) }

    val catColor = resolveCategoryColor(category, customCategoryName, customCategories)
    val catDisplayName = customCategoryName?.takeIf { it.isNotBlank() } ?: category.displayName

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Add Cash Transaction",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TransactionType.entries.forEachIndexed { index, item ->
                    val isSelected = type == item
                    SegmentedButton(
                        selected = isSelected,
                        onClick = { type = item },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = if (item == TransactionType.CREDIT) {
                                CreditGreen.copy(alpha = 0.16f)
                            } else {
                                DebitRed.copy(alpha = 0.14f)
                            },
                            activeContentColor = if (item == TransactionType.CREDIT) CreditGreen else DebitRed
                        )
                    ) {
                        Text(if (item == TransactionType.DEBIT) "Cash Paid (-)" else "Cash Received (+)")
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    if (it.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                        amountText = it
                        amountError = null
                    }
                },
                label = { Text("Amount (₹)") },
                prefix = { Text("₹ ") },
                isError = amountError != null,
                supportingText = amountError?.let { msg -> { Text(msg) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = merchant,
                onValueChange = { merchant = it },
                label = { Text(if (type == TransactionType.DEBIT) "Merchant / Description" else "Received From") },
                placeholder = { Text(if (type == TransactionType.DEBIT) "e.g., Auto Rickshaw, Tea Stall" else "e.g., Friend, Refund") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Category row opening 3-column Categories sheet
            PaperCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 10.dp,
                shadowOffset = 1.5.dp,
                onClick = { showCategoryPicker = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryCircleIcon(
                        category = category,
                        customCategoryName = customCategoryName,
                        customColor = catColor,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CATEGORY",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = catDisplayName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                shape = RoundedCornerShape(10.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val parsedAmount = amountText.toDoubleOrNull()
                    if (parsedAmount == null || parsedAmount <= 0.0) {
                        amountError = "Enter a valid amount greater than 0"
                    } else {
                        onAdd(parsedAmount, type, merchant, category, customCategoryName, note)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Add Cash Transaction", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showCategoryPicker) {
        CategoryPickerSheet(
            selectedCategory = category,
            selectedCustomCategoryName = customCategoryName,
            customCategories = customCategories,
            onSelectBuiltIn = {
                category = it
                customCategoryName = null
                showCategoryPicker = false
            },
            onSelectCustom = {
                customCategoryName = it.name
                showCategoryPicker = false
            },
            onAddCustomCategory = { name, colorHex ->
                onAddCustomCategory(name, colorHex)
                customCategoryName = name
            },
            onDeleteCustomCategory = { deleted ->
                if (customCategoryName.equals(deleted.name, ignoreCase = true)) {
                    customCategoryName = null
                }
                onDeleteCustomCategory(deleted)
            },
            onDismiss = { showCategoryPicker = false }
        )
    }
}
