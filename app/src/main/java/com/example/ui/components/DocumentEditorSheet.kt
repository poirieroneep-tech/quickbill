package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DocStatus
import com.example.data.DocType
import com.example.data.InvoiceDoc
import com.example.data.LineItem
import com.example.data.formatCurrency
import java.util.Locale

private data class EditableLineItem(
    val description: String,
    val quantityText: String,
    val priceText: String
) {
    val qty: Double get() = quantityText.toDoubleOrNull()?.coerceIn(0.0, 10000.0) ?: 1.0
    val unitPrice: Double get() = priceText.toDoubleOrNull()?.coerceIn(0.0, 1000000.0) ?: 0.0
    val total: Double get() = qty * unitPrice
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentEditorSheet(
    initialDoc: InvoiceDoc,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (InvoiceDoc) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var docType by remember(initialDoc) { mutableStateOf(initialDoc.parsedType) }
    var docNumber by remember(initialDoc) { mutableStateOf(initialDoc.docNumber) }
    var clientName by remember(initialDoc) { mutableStateOf(initialDoc.clientName) }
    var clientEmail by remember(initialDoc) { mutableStateOf(initialDoc.clientEmail) }
    var clientPhone by remember(initialDoc) { mutableStateOf(initialDoc.clientPhone) }
    var serviceTitle by remember(initialDoc) { mutableStateOf(initialDoc.serviceTitle) }
    var taxText by remember(initialDoc) {
        mutableStateOf(if (initialDoc.taxPercent > 0.0) initialDoc.taxPercent.toString() else "0")
    }
    var discountText by remember(initialDoc) {
        mutableStateOf(if (initialDoc.discountAmount > 0.0) initialDoc.discountAmount.toString() else "0")
    }
    var costText by remember(initialDoc) {
        mutableStateOf(if (initialDoc.estimatedCost > 0.0) initialDoc.estimatedCost.toString() else "0")
    }
    var depositPercent by remember(initialDoc) {
        mutableStateOf(initialDoc.depositPercent.coerceIn(0.0, 100.0))
    }
    var dueDaysText by remember(initialDoc) { mutableStateOf(initialDoc.dueDays.toString()) }
    var notes by remember(initialDoc) { mutableStateOf(initialDoc.notes) }

    val items = remember(initialDoc) {
        mutableStateListOf<EditableLineItem>().apply {
            val seed = initialDoc.lineItems.ifEmpty {
                listOf(LineItem(description = initialDoc.serviceTitle.ifBlank { "Labor & installation" }, quantity = 1.0, unitPrice = 0.0))
            }
            seed.forEach {
                add(
                    EditableLineItem(
                        description = it.description,
                        quantityText = if (it.quantity % 1.0 == 0.0) it.quantity.toInt().toString() else it.quantity.toString(),
                        priceText = if (it.unitPrice > 0.0) it.unitPrice.toString() else ""
                    )
                )
            }
        }
    }

    val subtotal = items.sumOf { it.total }
    val discount = (discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
    val taxPercent = (taxText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 35.0)
    val taxAmount = ((subtotal - discount) * taxPercent / 100.0).coerceAtLeast(0.0)
    val total = (subtotal - discount + taxAmount).coerceAtLeast(0.0)
    val depositAmount = total * depositPercent / 100.0
    val balanceDue = (total - depositAmount).coerceAtLeast(0.0)
    val cost = (costText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val profit = (subtotal - discount - cost).coerceAtLeast(0.0)
    val marginPct = if (subtotal - discount > 0.0) (profit / (subtotal - discount) * 100.0).coerceIn(0.0, 100.0) else 0.0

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialDoc.id.isBlank()) "New ${docType.label}" else "Edit ${docType.label}",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_editor_button")
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close editor")
                }
            }

            // Type toggle
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DocType.entries.forEach { type ->
                    FilterChip(
                        selected = docType == type,
                        onClick = { docType = type },
                        label = { Text(type.label) },
                        modifier = Modifier.testTag("doc_type_${type.name.lowercase()}")
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = docNumber,
                    onValueChange = { docNumber = it.take(30) },
                    label = { Text("Ref #") },
                    singleLine = true,
                    modifier = Modifier.weight(0.42f)
                )
                OutlinedTextField(
                    value = dueDaysText,
                    onValueChange = { dueDaysText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Net Days") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.58f)
                )
            }

            OutlinedTextField(
                value = clientName,
                onValueChange = { clientName = it.take(100) },
                label = { Text("Client Name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_client_name")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = { clientPhone = it.take(40) },
                    label = { Text("Phone") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = clientEmail,
                    onValueChange = { clientEmail = it.take(120) },
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = serviceTitle,
                onValueChange = { serviceTitle = it.take(120) },
                label = { Text("Job / Service Title *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_service_title")
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Line Items",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        if (items.size < 25) {
                            items.add(EditableLineItem("", "1", ""))
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_line_item_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Item")
                }
            }

            items.forEachIndexed { index, item ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = item.description,
                                onValueChange = { items[index] = item.copy(description = it.take(120)) },
                                label = { Text("Item ${index + 1} Description") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (items.size > 1) {
                                IconButton(onClick = { items.removeAt(index) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove line item",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = item.quantityText,
                                onValueChange = { items[index] = item.copy(quantityText = it) },
                                label = { Text("Qty") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(0.32f)
                            )
                            OutlinedTextField(
                                value = item.priceText,
                                onValueChange = { items[index] = item.copy(priceText = it) },
                                label = { Text("Rate ($)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(0.42f)
                            )
                            Text(
                                text = formatCurrency(item.total),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(0.26f)
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = taxText,
                    onValueChange = { taxText = it },
                    label = { Text("Tax %") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it },
                    label = { Text("Discount ($)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = { Text("Materials ($)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            // Materials Deposit % selector chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Materials Deposit Requested",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.0 to "None", 25.0 to "25%", 30.0 to "30%", 50.0 to "50%").forEach { (pct, label) ->
                        FilterChip(
                            selected = depositPercent == pct,
                            onClick = { depositPercent = pct },
                            label = { Text(label) },
                            modifier = Modifier.testTag("deposit_chip_${pct.toInt()}")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(800) },
                label = { Text("Payment Notes / Terms") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            // Live Profit & Total Summary Card
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Client Total", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(
                            text = formatCurrency(total),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (depositPercent > 0.0) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Deposit Due (${depositPercent.toInt()}%) • Balance on finish",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${formatCurrency(depositAmount)} / ${formatCurrency(balanceDue)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Private Est. Profit (after materials)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${formatCurrency(profit)} (${String.format(Locale.US, "%.0f", marginPct)}% margin)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val mappedItems = items
                        .filter { it.description.isNotBlank() || it.unitPrice > 0.0 }
                        .map {
                            LineItem(
                                description = it.description.ifBlank { serviceTitle.ifBlank { "Labor & materials" } },
                                quantity = it.qty,
                                unitPrice = it.unitPrice
                            )
                        }
                    onSave(
                        initialDoc.copy(
                            docNumber = docNumber.ifBlank { "QB-1001" },
                            docType = docType.name,
                            status = if (initialDoc.id.isBlank()) DocStatus.SENT.name else initialDoc.status,
                            clientName = clientName.trim(),
                            clientEmail = clientEmail.trim(),
                            clientPhone = clientPhone.trim(),
                            serviceTitle = serviceTitle.trim(),
                            lineItems = mappedItems,
                            subtotal = subtotal,
                            taxPercent = taxPercent,
                            taxAmount = taxAmount,
                            discountAmount = discount,
                            total = total,
                            estimatedCost = cost,
                            depositPercent = depositPercent,
                            dueDays = (dueDaysText.toLongOrNull() ?: 7L).coerceIn(0L, 365L),
                            notes = notes.trim()
                        )
                    )
                },
                enabled = !isSaving && clientName.isNotBlank() && serviceTitle.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_document_button")
            ) {
                Text(
                    text = if (isSaving) "Saving…" else "Save ${docType.label}",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
