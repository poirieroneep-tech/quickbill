package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BusinessProfile
import com.example.data.DocStatus
import com.example.data.DocType
import com.example.data.InvoiceDoc
import com.example.data.StarterCatalog
import com.example.data.UiState
import com.example.data.formatCompactCurrency
import com.example.data.formatCurrency
import com.example.ui.components.DocStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineErrorBanner
import com.example.ui.components.InlineLoadingState
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PendingAmber
import com.example.viewmodel.DashboardMetrics
import java.util.Locale

@Composable
fun DashboardScreen(
    profile: BusinessProfile,
    metrics: DashboardMetrics,
    documentsState: UiState<List<InvoiceDoc>>,
    activeLeadsCount: Int,
    onNewQuote: () -> Unit,
    onOpenCalculator: () -> Unit,
    onNewLead: () -> Unit,
    onOpenCosts: () -> Unit,
    onOpenPro: () -> Unit,
    onOpenDocument: (InvoiceDoc) -> Unit,
    onSeeAllDocuments: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Flagship Glass Emerald Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 2.dp,
                color = EmeraldDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_dashboard_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xE0052B20), Color(0x990C7654))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.businessName.ifBlank { "My Handyman & Reno Co." },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFCFF2E3),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "COLLECTED REVENUE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFEDC4)
                                )
                            }
                            Surface(
                                color = if (profile.proPreviewEnabled) Color(0xFFF7C660) else Color(0x2EFFFFFF),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (profile.proPreviewEnabled) Color(0xFFFFE5A3) else Color(0x44FFFFFF)
                                ),
                                modifier = Modifier
                                    .clickable(onClick = onOpenPro)
                                    .testTag("hero_pro_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.WorkspacePremium,
                                        contentDescription = "Pro plan status",
                                        tint = if (profile.proPreviewEnabled) Color(0xFF3A2400) else Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (profile.proPreviewEnabled) "PRO" else "UPGRADE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (profile.proPreviewEnabled) Color(0xFF3A2400) else Color.White
                                    )
                                }
                            }
                        }

                        Text(
                            text = formatCurrency(metrics.collectedTotal),
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroMetricTile(
                                label = "Pending",
                                value = formatCompactCurrency(metrics.pendingTotal),
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricTile(
                                label = if (metrics.totalExpenses > 0.0) "Real Profit" else "Est. Profit",
                                value = formatCompactCurrency(metrics.estimatedProfit),
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricTile(
                                label = "Margin",
                                value = "${String.format(Locale.US, "%.0f", metrics.avgMarginPercent)}%",
                                modifier = Modifier.weight(0.78f)
                            )
                        }
                    }
                }
            }
        }

        // Sleek Free Plan Usage Strip
        if (!profile.proPreviewEnabled) {
            item {
                val limit = StarterCatalog.FREE_TIER_ACTIVE_LIMIT
                val ratio = (metrics.activeDocsCount.toFloat() / limit).coerceIn(0f, 1f)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenPro)
                        .testTag("free_quota_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Free Plan • ${metrics.activeDocsCount}/$limit active bids & invoices",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Upgrade",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Icon(
                                    Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    }
                }
            }
        }

        // Quick Actions Strip (High-contrast, thumb-friendly)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Filled.Add,
                    label = "New Bid",
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    iconBg = Color(0x33FFFFFF),
                    onClick = onNewQuote,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_new_quote")
                )
                QuickActionTile(
                    icon = Icons.Outlined.Calculate,
                    label = "Bid Calc",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenCalculator,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_rate_calc")
                )
                QuickActionTile(
                    icon = Icons.Outlined.PersonAdd,
                    label = "Add Lead",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    iconBg = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = GoldSecondary,
                    onClick = onNewLead,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_lead")
                )
                QuickActionTile(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    label = "Log Cost",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                    iconTint = AccentTeal,
                    onClick = onOpenCosts,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_costs")
                )
            }
        }

        // Compact Business Pulse Strip
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PulseStat("Paid", metrics.paidCount.toString(), Modifier.weight(1f))
                    VerticalHairline()
                    PulseStat("Open Bids", metrics.openQuotesCount.toString(), Modifier.weight(1f))
                    VerticalHairline()
                    PulseStat("Leads", activeLeadsCount.toString(), Modifier.weight(1f))
                    VerticalHairline()
                    PulseStat("Miles", String.format(Locale.US, "%.0f", metrics.totalMiles), Modifier.weight(1f))
                }
            }
        }

        // Recent Documents Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Activity",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onSeeAllDocuments,
                    modifier = Modifier.testTag("dashboard_see_all_docs")
                ) {
                    Text("See All")
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        when (documentsState) {
            UiState.Loading -> item { InlineLoadingState() }
            is UiState.Error -> item { InlineErrorBanner(documentsState.message) }
            is UiState.Success -> {
                val recent = documentsState.data.take(4)
                if (recent.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.ReceiptLong,
                            title = "Bid your first repair or reno",
                            subtitle = "Pick a drywall, bath, flooring, or handyman pack to build a deposit-ready PDF quote in seconds.",
                            actionLabel = "Create First Bid",
                            onAction = onNewQuote
                        )
                    }
                } else {
                    items(recent, key = { it.id }) { doc ->
                        DocumentSummaryCard(
                            doc = doc,
                            onClick = { onOpenDocument(doc) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
private fun HeroMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color(0x22FFFFFF),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFCFF2E3),
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    iconBg: Color,
    iconTint: Color = contentColor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAccent = containerColor != MaterialTheme.colorScheme.surface
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(18.dp),
        border = if (isAccent) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .height(82.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PulseStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun VerticalHairline() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(28.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
fun DocumentSummaryCard(
    doc: InvoiceDoc,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPaid = doc.parsedStatus == DocStatus.PAID
    val isInvoice = doc.parsedType == DocType.INVOICE
    val (badgeBg, badgeTint, badgeIcon) = when {
        isPaid -> Triple(PaidGreen.copy(alpha = 0.13f), PaidGreen, Icons.Outlined.CheckCircle)
        isInvoice -> Triple(PendingAmber.copy(alpha = 0.14f), PendingAmber, Icons.Outlined.ReceiptLong)
        else -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, Icons.Outlined.Description)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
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
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = doc.parsedType.label,
                    tint = badgeTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = doc.serviceTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${doc.clientName} • #${doc.docNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = formatCurrency(doc.total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                DocStatusPill(doc.parsedStatus)
            }
        }
    }
}
