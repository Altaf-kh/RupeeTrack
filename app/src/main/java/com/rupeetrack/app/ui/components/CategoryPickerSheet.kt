package com.rupeetrack.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeetrack.app.data.local.CustomCategoryEntity
import com.rupeetrack.app.data.local.TransactionCategory
import com.rupeetrack.app.ui.theme.CUSTOM_CATEGORY_COLORS
import com.rupeetrack.app.ui.theme.CategoryCircleIcon
import com.rupeetrack.app.ui.theme.DebitRed

private sealed class CategoryGridItem {
    abstract val label: String

    data class BuiltIn(val category: TransactionCategory) : CategoryGridItem() {
        override val label: String = category.displayName
    }

    data class Custom(val entity: CustomCategoryEntity) : CategoryGridItem() {
        override val label: String = entity.name
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CategoryPickerSheet(
    selectedCategory: TransactionCategory,
    selectedCustomCategoryName: String?,
    customCategories: List<CustomCategoryEntity>,
    onSelectBuiltIn: (TransactionCategory) -> Unit,
    onSelectCustom: (CustomCategoryEntity) -> Unit,
    onAddCustomCategory: (name: String, colorHex: Long) -> Unit,
    onDeleteCustomCategory: (CustomCategoryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newCategoryText by remember { mutableStateOf("") }
    var colorIndex by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<CustomCategoryEntity?>(null) }

    val selectedNewColorHex = CUSTOM_CATEGORY_COLORS[colorIndex % CUSTOM_CATEGORY_COLORS.size]
    val selectedNewColor = Color(selectedNewColorHex)

    // Combine built-in + custom sorted alphabetically just like the screenshot
    val allItems = remember(customCategories) {
        val builtIns = TransactionCategory.entries.map { CategoryGridItem.BuiltIn(it) }
        val customs = customCategories.map { CategoryGridItem.Custom(it) }
        (builtIns + customs).sortedBy { it.label.lowercase() }
    }
    val rows = remember(allItems) { allItems.chunked(3) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 48.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFDCDCDC))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp)
        ) {
            // Header: X  Categories
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color(0xFF424242)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Categories",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFF1F1F1F)
                )
            }

            // 3-Column Icon Grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        rowItems.forEach { item ->
                            when (item) {
                                is CategoryGridItem.BuiltIn -> {
                                    val isSelected = selectedCustomCategoryName.isNullOrBlank() &&
                                        selectedCategory == item.category
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectBuiltIn(item.category) }
                                            .padding(vertical = 4.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CategoryCircleIcon(
                                            category = item.category,
                                            size = 48.dp,
                                            iconSize = 24.dp,
                                            selected = isSelected
                                        )
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = Color(0xFF212121),
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                is CategoryGridItem.Custom -> {
                                    val isSelected = selectedCustomCategoryName.equals(item.entity.name, ignoreCase = true)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .combinedClickable(
                                                onClick = { onSelectCustom(item.entity) },
                                                onLongClick = { pendingDelete = item.entity }
                                            )
                                            .padding(vertical = 4.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CategoryCircleIcon(
                                            category = TransactionCategory.OTHER,
                                            customCategoryName = item.entity.name,
                                            customColor = Color(item.entity.colorHex),
                                            size = 48.dp,
                                            iconSize = 22.dp,
                                            selected = isSelected
                                        )
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = Color(0xFF212121),
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Fill empty slots so 3-column alignment stays exact
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Bottom "New category" rounded bar with color dot picker
            val submitNewCategory = {
                val trimmed = newCategoryText.trim()
                if (trimmed.isNotEmpty()) {
                    onAddCustomCategory(trimmed, selectedNewColorHex)
                    newCategoryText = ""
                    colorIndex = (colorIndex + 1) % CUSTOM_CATEGORY_COLORS.size
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFF3F4F6)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tap to cycle monogram color
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(selectedNewColor)
                            .clickable {
                                colorIndex = (colorIndex + 1) % CUSTOM_CATEGORY_COLORS.size
                            }
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (newCategoryText.isEmpty()) {
                                Text(
                                    text = "New category",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 15.sp
                                )
                            }
                            BasicTextField(
                                value = newCategoryText,
                                onValueChange = { newCategoryText = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = Color(0xFF1F2937),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(selectedNewColor),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { submitNewCategory() }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color(0xFF4B5563))
                        )
                    }

                    if (newCategoryText.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = submitNewCategory,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(selectedNewColor)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Add category",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete category?") },
            text = {
                Text("Remove \"${cat.name}\"? Existing transactions using it will revert to their default category.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCustomCategory(cat)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = DebitRed)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
