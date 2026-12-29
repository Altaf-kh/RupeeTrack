package com.rupeetrack.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.rupeetrack.app.data.local.CustomCategoryEntity
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.local.TransactionType
import com.rupeetrack.app.ui.theme.CategoryCircleIcon
import com.rupeetrack.app.ui.theme.CreditGreen
import com.rupeetrack.app.ui.theme.DebitRed
import com.rupeetrack.app.ui.theme.bankAccentColor
import com.rupeetrack.app.ui.theme.resolveCategoryColor
import com.rupeetrack.app.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    transaction: TransactionEntity,
    customCategories: List<CustomCategoryEntity>,
    onAddCustomCategory: (name: String, colorHex: Long) -> Unit,
    onDeleteCustomCategory: (CustomCategoryEntity) -> Unit,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity) -> Unit,
    onDelete: (TransactionEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember(transaction.id) { mutableStateOf(transaction.category) }
    var selectedCustomName by remember(transaction.id) { mutableStateOf(transaction.customCategoryName) }
    var note by remember(transaction.id) { mutableStateOf(transaction.note) }
    var isExcluded by remember(transaction.id) { mutableStateOf(transaction.isExcludedFromSpend) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val isCredit = transaction.type == TransactionType.CREDIT
    val amountColor = if (isCredit) CreditGreen else DebitRed
    val catColor = resolveCategoryColor(selectedCategory, selectedCustomName, customCategories)
    val catDisplayName = selectedCustomName?.takeIf { it.isNotBlank() } ?: selectedCategory.displayName
    val bankColor = bankAccentColor(transaction.bankName)
    val dateLabel = FormatUtils.formatDateHeader(FormatUtils.toLocalDate(transaction.timestamp))
    val timeLabel = FormatUtils.formatTime(transaction.timestamp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Receipt Header Paper Card
            PaperCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 12.dp,
                shadowOffset = 2.5.dp,
                accentStripColor = amountColor
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CategoryCircleIcon(
                            category = selectedCategory,
                            customCategoryName = selectedCustomName,
                            customColor = catColor,
                            size = 46.dp,
                            iconSize = 23.dp
                        )

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = transaction.merchant,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(bankColor)
                                )
                                Text(
                                    text = "${transaction.accountBadge} • $dateLabel, $timeLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(amountColor.copy(alpha = 0.10f))
                                .border(
                                    BorderStroke(1.dp, amountColor.copy(alpha = 0.4f)),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = FormatUtils.formatSignedCurrency(transaction.amount, isCredit),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = amountColor
                            )
                        }
                    }

                    PaperDashedDivider()

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sms,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (!transaction.sender.isNullOrBlank()) {
                                    "ORIGINAL SMS  •  ${transaction.sender}"
                                } else if (transaction.isManual) {
                                    "MANUAL CASH ENTRY"
                                } else {
                                    "ORIGINAL SMS"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = transaction.rawSms ?: "Added manually without an SMS message.",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Category picker trigger row (opens 3-column Categories sheet matching screenshot)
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
                        category = selectedCategory,
                        customCategoryName = selectedCustomName,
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

            // Custom Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Custom Note") },
                placeholder = { Text("Add a note (e.g., split with friends)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                singleLine = false,
                maxLines = 3
            )

            // Exclude from Spend paper card
            PaperCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 10.dp,
                shadowOffset = 1.5.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Exclude from Spend",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Hide from monthly totals, budget & analytics",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = isExcluded,
                        onCheckedChange = { isExcluded = it }
                    )
                }
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DebitRed),
                    border = BorderStroke(1.dp, DebitRed.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        onSave(
                            transaction.copy(
                                category = selectedCategory,
                                customCategoryName = selectedCustomName,
                                note = note.trim(),
                                isExcludedFromSpend = isExcluded
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showCategoryPicker) {
        CategoryPickerSheet(
            selectedCategory = selectedCategory,
            selectedCustomCategoryName = selectedCustomName,
            customCategories = customCategories,
            onSelectBuiltIn = {
                selectedCategory = it
                selectedCustomName = null
                showCategoryPicker = false
            },
            onSelectCustom = {
                selectedCustomName = it.name
                showCategoryPicker = false
            },
            onAddCustomCategory = { name, colorHex ->
                onAddCustomCategory(name, colorHex)
                selectedCustomName = name
            },
            onDeleteCustomCategory = { deleted ->
                if (selectedCustomName.equals(deleted.name, ignoreCase = true)) {
                    selectedCustomName = null
                }
                onDeleteCustomCategory(deleted)
            },
            onDismiss = { showCategoryPicker = false }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete transaction?") },
            text = {
                Text(
                    "Remove ${transaction.merchant} (${FormatUtils.formatSignedCurrency(transaction.amount, isCredit)}) from your ledger?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(transaction)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = DebitRed)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
