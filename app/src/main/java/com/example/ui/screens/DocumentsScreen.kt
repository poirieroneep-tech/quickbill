package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DocStatus
import com.example.data.DocType
import com.example.data.InvoiceDoc
import com.example.data.UiState
import com.example.data.formatCompactCurrency
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineErrorBanner
import com.example.ui.components.InlineLoadingState
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PendingAmber

private enum class DocFilter(val label: String) {
    ALL("All"),
    QUOTES("Quotes"),
    INVOICES("Invoices"),
    UNPAID("Unpaid"),
    PAID("Paid")
}

@Composable
fun DocumentsScreen(
    documentsState: UiState<List<InvoiceDoc>>,
    onOpenDocument: (InvoiceDoc) -> Unit,
    onCreateNew: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(DocFilter.ALL) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))

        // Live Bids Summary Strip
        if (documentsState is UiState.Success && documentsState.data.isNotEmpty()) {
            val docs = documentsState.data
            val quoteTotal = docs.filter { it.parsedType == DocType.QUOTE && it.parsedStatus != DocStatus.PAID }.sumOf { it.total }
            val unpaidTotal = docs.filter { it.parsedType == DocType.INVOICE && it.parsedStatus != DocStatus.PAID }.sumOf { it.total }
            val paidTotal = docs.filter { it.parsedStatus == DocStatus.PAID }.sumOf { it.total }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniTotal("OPEN BIDS", formatCompactCurrency(quoteTotal), MaterialTheme.colorScheme.primary)
                    MiniTotal("UNPAID", formatCompactCurrency(unpaidTotal), PendingAmber)
                    MiniTotal("PAID", formatCompactCurrency(paidTotal), PaidGreen)
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Sleek Pill Search Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search client, job, or QB-#") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("documents_search_field")
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DocFilter.entries.forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter.label) },
                    modifier = Modifier.testTag("doc_filter_${filter.name.lowercase()}")
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        when (documentsState) {
            UiState.Loading -> InlineLoadingState()
            is UiState.Error -> InlineErrorBanner(documentsState.message)
            is UiState.Success -> {
                val filtered = remember(documentsState.data, searchQuery, selectedFilter) {
                    val q = searchQuery.trim().lowercase()
                    documentsState.data.filter { doc ->
                        val matchesFilter = when (selectedFilter) {
                            DocFilter.ALL -> true
                            DocFilter.QUOTES -> doc.parsedType == DocType.QUOTE
                            DocFilter.INVOICES -> doc.parsedType == DocType.INVOICE
                            DocFilter.UNPAID -> doc.parsedStatus != DocStatus.PAID
                            DocFilter.PAID -> doc.parsedStatus == DocStatus.PAID
                        }
                        val matchesQuery = q.isEmpty() ||
                            doc.clientName.lowercase().contains(q) ||
                            doc.serviceTitle.lowercase().contains(q) ||
                            doc.docNumber.lowercase().contains(q)
                        matchesFilter && matchesQuery
                    }
                }
                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.Description,
                        title = if (documentsState.data.isEmpty()) "No quotes or invoices yet" else "No matching documents",
                        subtitle = if (documentsState.data.isEmpty()) {
                            "Create your first itemized quote and share a clean PDF right from your phone."
                        } else {
                            "Try another search term or switch filter chips."
                        },
                        actionLabel = if (documentsState.data.isEmpty()) "New Quote" else null,
                        onAction = if (documentsState.data.isEmpty()) onCreateNew else null
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { doc ->
                            DocumentSummaryCard(
                                doc = doc,
                                onClick = { onOpenDocument(doc) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniTotal(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
