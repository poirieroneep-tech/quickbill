package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseCategory
import com.example.data.JobExpense

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseEditorSheet(
    initialExpense: JobExpense,
    recentJobRefs: List<String>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (JobExpense) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initialExpense) { mutableStateOf(initialExpense.title) }
    var vendor by remember(initialExpense) { mutableStateOf(initialExpense.vendor) }
    var category by remember(initialExpense) { mutableStateOf(initialExpense.parsedCategory) }
    var amountText by remember(initialExpense) {
        mutableStateOf(
            if (initialExpense.amount > 0.0) {
                if (initialExpense.amount % 1.0 == 0.0) initialExpense.amount.toInt().toString()
                else initialExpense.amount.toString()
            } else ""
        )
    }
    var jobRef by remember(initialExpense) { mutableStateOf(initialExpense.jobRef) }
    var deductible by remember(initialExpense) { mutableStateOf(initialExpense.deductible) }
    var notes by remember(initialExpense) { mutableStateOf(initialExpense.notes) }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val canSave = !isSaving && title.isNotBlank() && parsedAmount > 0.0 && parsedAmount <= 1_000_000.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (initialExpense.id.isBlank()) "Log Job Expense" else "Edit Expense",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close expense editor")
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(100) },
                label = { Text("Item or Receipt Description *") },
                placeholder = { Text("e.g., 2 sheets drywall + joint compound") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_title_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ($) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("expense_amount_input")
                )
                OutlinedTextField(
                    value = vendor,
                    onValueChange = { vendor = it.take(80) },
                    label = { Text("Store / Vendor") },
                    placeholder = { Text("e.g., Home Depot") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("expense_vendor_input")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.testTag("expense_cat_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = jobRef,
                onValueChange = { jobRef = it.take(30) },
                label = { Text("Link to Job Ref # (Optional)") },
                placeholder = { Text("e.g., QB-1002") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_job_ref_input")
            )

            if (recentJobRefs.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    recentJobRefs.forEach { ref ->
                        FilterChip(
                            selected = jobRef.equals(ref, ignoreCase = true),
                            onClick = { jobRef = if (jobRef.equals(ref, ignoreCase = true)) "" else ref },
                            label = { Text(ref) }
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tax-Deductible Expense", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Include in Schedule C / deductible CSV summary",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = deductible,
                        onCheckedChange = { deductible = it },
                        modifier = Modifier.testTag("expense_deductible_switch")
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Receipt Notes (Optional)") },
                placeholder = { Text("e.g., Card last 4, warranty or jobsite note") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_notes_input")
            )

            Button(
                onClick = {
                    onSave(
                        initialExpense.copy(
                            title = title.trim(),
                            vendor = vendor.trim(),
                            category = category.name,
                            amount = parsedAmount.coerceIn(0.01, 1_000_000.0),
                            jobRef = jobRef.trim(),
                            deductible = deductible,
                            notes = notes.trim()
                        )
                    )
                },
                enabled = canSave,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_expense_button")
            ) {
                Text(if (isSaving) "Saving…" else if (initialExpense.id.isBlank()) "Save Expense" else "Update Expense")
            }
        }
    }
}
