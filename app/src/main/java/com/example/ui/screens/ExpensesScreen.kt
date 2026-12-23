package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FormatPaint
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Hardware
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Plumbing
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseCategory
import com.example.data.JobExpense
import com.example.data.MileageTrip
import com.example.data.UiState
import com.example.data.formatCompactCurrency
import com.example.data.formatCurrency
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineErrorBanner
import com.example.ui.components.InlineLoadingState
import com.example.ui.components.QuickBillSegmentedControl
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTerra
import com.example.ui.theme.EmeraldHeroEnd
import com.example.ui.theme.EmeraldHeroStart
import com.example.ui.theme.GoldSecondary
import com.example.viewmodel.DashboardMetrics
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class CostsViewMode {
    RECEIPTS,
    MILEAGE
}

@Composable
fun ExpensesScreen(
    mode: CostsViewMode,
    onModeChange: (CostsViewMode) -> Unit,
    metrics: DashboardMetrics,
    expensesState: UiState<List<JobExpense>>,
    mileageState: UiState<List<MileageTrip>>,
    onAddExpense: () -> Unit,
    onEditExpense: (JobExpense) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onAddTrip: () -> Unit,
    onEditTrip: (MileageTrip) -> Unit,
    onDeleteTrip: (String) -> Unit,
    onExportCsv: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Sleek Emerald Profit & Tax Summary Hero
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = EmeraldHeroStart,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(EmeraldHeroStart, EmeraldHeroEnd)))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column {
                            Text(
                                text = "TOTAL TAX DEDUCTIONS (RECEIPTS + MILEAGE)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCFF2E3)
                            )
                            Text(
                                text = formatCurrency(metrics.deductibleExpenses),
                                style = MaterialTheme.typography.displayMedium,
                                color = Color.White
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassStat("Receipts", formatCompactCurrency(metrics.totalExpenses), Modifier.weight(1f))
                            GlassStat(
                                "Mileage",
                                "${String.format(Locale.US, "%.0f", metrics.totalMiles)} mi",
                                Modifier.weight(1f)
                            )
                            GlassStat("Real Profit", formatCompactCurrency(metrics.estimatedProfit), Modifier.weight(1f))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onExportCsv(currentYear) }
                                    .testTag("export_current_year_csv_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Download,
                                        contentDescription = null,
                                        tint = EmeraldHeroStart,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "$currentYear Tax CSV",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EmeraldHeroStart,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                color = Color(0x28FFFFFF),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                                modifier = Modifier
                                    .weight(0.85f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onExportCsv(null) }
                                    .testTag("export_all_years_csv_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.ReceiptLong,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "All Years",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Animated Segmented Pill Switcher (Receipts | Mileage)
        item {
            QuickBillSegmentedControl(
                options = listOf(
                    Triple("Receipts", Icons.Outlined.AccountBalanceWallet, "costs_mode_receipts"),
                    Triple("Mileage", Icons.Outlined.DirectionsCar, "costs_mode_mileage")
                ),
                selectedIndex = if (mode == CostsViewMode.RECEIPTS) 0 else 1,
                onSelected = { idx ->
                    onModeChange(if (idx == 0) CostsViewMode.RECEIPTS else CostsViewMode.MILEAGE)
                }
            )
        }

        item {
            AnimatedContent(
                targetState = mode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "costs_mode_body"
            ) { currentMode ->
                if (currentMode == CostsViewMode.RECEIPTS) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("All") },
                                modifier = Modifier.testTag("filter_exp_all")
                            )
                            ExpenseCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                    label = { Text(cat.label) },
                                    modifier = Modifier.testTag("filter_exp_${cat.name.lowercase()}")
                                )
                            }
                        }

                        when (expensesState) {
                            UiState.Loading -> InlineLoadingState()
                            is UiState.Error -> InlineErrorBanner(expensesState.message)
                            is UiState.Success -> {
                                val filtered = if (selectedCategory == null) {
                                    expensesState.data
                                } else {
                                    expensesState.data.filter { it.parsedCategory == selectedCategory }
                                }
                                if (filtered.isEmpty()) {
                                    EmptyStateCard(
                                        icon = Icons.Outlined.AccountBalanceWallet,
                                        title = if (selectedCategory == null) "No job receipts logged yet" else "No ${selectedCategory!!.label} expenses",
                                        subtitle = "Track hardware runs, drywall, paint, fuel, and tools for real net profit and tax-ready CSV reports.",
                                        actionLabel = "Log First Expense",
                                        onAction = onAddExpense
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        filtered.forEach { expense ->
                                            ExpenseCard(
                                                expense = expense,
                                                onEdit = { onEditExpense(expense) },
                                                onDelete = { onDeleteExpense(expense.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    when (mileageState) {
                        UiState.Loading -> InlineLoadingState()
                        is UiState.Error -> InlineErrorBanner(mileageState.message)
                        is UiState.Success -> {
                            val trips = mileageState.data
                            if (trips.isEmpty()) {
                                EmptyStateCard(
                                    icon = Icons.Outlined.DirectionsCar,
                                    title = "No mileage trips logged yet",
                                    subtitle = "Log supply runs, estimate walkthroughs, and jobsite drives at the standard IRS mileage rate for automatic tax deductions.",
                                    actionLabel = "Log First Trip",
                                    onAction = onAddTrip
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    trips.forEach { trip ->
                                        MileageTripCard(
                                            trip = trip,
                                            onEdit = { onEditTrip(trip) },
                                            onDelete = { onDeleteTrip(trip.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(88.dp)) }
    }
}

@Composable
private fun GlassStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color(0x22FFFFFF),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFCFF2E3),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun expenseVisual(cat: ExpenseCategory): Pair<ImageVector, Color> = when (cat) {
    ExpenseCategory.MATERIALS -> Icons.Outlined.Handyman to EmeraldHeroEnd
    ExpenseCategory.HARDWARE -> Icons.Outlined.Hardware to GoldSecondary
    ExpenseCategory.PAINT -> Icons.Outlined.FormatPaint to AccentIndigo
    ExpenseCategory.PLUMBING -> Icons.Outlined.Plumbing to AccentTeal
    ExpenseCategory.FUEL -> Icons.Outlined.LocalGasStation to AccentTerra
    ExpenseCategory.TOOLS -> Icons.Outlined.Build to Color(0xFF334155)
    ExpenseCategory.DISPOSAL -> Icons.Outlined.DeleteOutline to Color(0xFF9A3412)
    ExpenseCategory.SUBCONTRACTOR -> Icons.Outlined.ReceiptLong to AccentIndigo
    ExpenseCategory.OTHER -> Icons.Outlined.AccountBalanceWallet to Color(0xFF475569)
}

@Composable
private fun ExpenseCard(
    expense: JobExpense,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.US) }
    val dateLabel = expense.createdAt?.toDate()?.let(dateFmt::format) ?: "Today"
    val (icon, tint) = expenseVisual(expense.parsedCategory)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onEdit)
            .testTag("expense_card_${expense.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tint.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = expense.parsedCategory.label, tint = tint, modifier = Modifier.size(21.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val subtitle = buildList {
                        add(expense.parsedCategory.label)
                        if (expense.vendor.isNotBlank()) add(expense.vendor)
                        add(dateLabel)
                    }.joinToString(" • ")
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (expense.deductible) {
                        Icon(
                            imageVector = Icons.Outlined.Verified,
                            contentDescription = "Tax-deductible",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatCurrency(expense.amount),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (expense.jobRef.isNotBlank()) {
                        Text(
                            text = "#${expense.jobRef}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_expense_${expense.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete expense",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MileageTripCard(
    trip: MileageTrip,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.US) }
    val dateLabel = trip.createdAt?.toDate()?.let(dateFmt::format) ?: "Today"

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onEdit)
            .testTag("mileage_card_${trip.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AccentTeal.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.DirectionsCar,
                    contentDescription = trip.parsedPurpose.label,
                    tint = AccentTeal,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = trip.description,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${String.format(Locale.US, "%.1f", trip.miles)} mi • ${trip.parsedPurpose.label} • $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatCurrency(trip.deductionAmount),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (trip.jobRef.isNotBlank()) {
                        Text(
                            text = "#${trip.jobRef}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_trip_${trip.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete mileage trip",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
