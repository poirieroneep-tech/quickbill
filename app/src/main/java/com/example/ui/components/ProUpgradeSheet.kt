package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.billing.PlayBillingState
import com.example.data.StarterCatalog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProUpgradeSheet(
    proPreviewEnabled: Boolean,
    billingState: PlayBillingState,
    activeDocsCount: Int,
    onDismiss: () -> Unit,
    onSubscribe: (annual: Boolean) -> Unit,
    onRestorePurchases: () -> Unit,
    onToggleProPreview: (Boolean) -> Unit,
    onManageSubscription: () -> Unit,
    onOpenLegal: (LegalDocType) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var annualSelected by remember { mutableStateOf(true) }
    val annualLabel = billingState.annualPriceLabel ?: "$99/yr"
    val monthlyLabel = billingState.monthlyPriceLabel ?: "$12.99/mo"
    val isLivePro = billingState.isProSubscribed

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "QuickBill Pro",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = when {
                            isLivePro -> "Active Google Play subscription"
                            proPreviewEnabled -> "Preview active • All features unlocked"
                            else -> "Free quota: $activeDocsCount/${StarterCatalog.FREE_TIER_ACTIVE_LIMIT} active docs"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close upgrade sheet")
                }
            }

            Text(
                text = "Built specifically for independent handymen and small home remodelers — one extra booked job pays for an entire year of QuickBill Pro.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Pricing Plan Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlanOptionCard(
                    title = "Annual",
                    price = annualLabel,
                    subtext = if (billingState.annualPriceLabel != null) "Billed yearly via Google Play" else "$8.25/mo • Save 36%",
                    badge = "BEST VALUE",
                    selected = annualSelected,
                    onClick = { annualSelected = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("plan_annual_card")
                )
                PlanOptionCard(
                    title = "Monthly",
                    price = monthlyLabel,
                    subtext = "Cancel anytime",
                    badge = null,
                    selected = !annualSelected,
                    onClick = { annualSelected = false },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("plan_monthly_card")
                )
            }

            // Feature Comparison List
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "WHAT PRO UNLOCKS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ProBenefit("Unlimited bids, invoices & custom-logo PDFs (Free: 3 active)")
                    ProBenefit("On-screen homeowner e-signatures embedded onto quote PDFs")
                    ProBenefit("Before & after job photos attached privately on PDF Page 2")
                    ProBenefit("Expense receipts, mileage log & tax-year CSV exports")
                    ProBenefit("Materials deposit schedules & custom reno pricing packs")
                    ProBenefit("Private cloud sync across devices via Google Sign-In")
                }
            }

            val statusNote = billingState.statusMessage ?: if (billingState.productsLoaded) {
                "Google Play Billing is connected. Subscriptions renew automatically unless canceled in Play Store settings."
            } else {
                "Live Google Play Billing is wired in code. Connect SKUs in Play Console to accept live charges, or use Preview Mode below to test all Pro tools now."
            }

            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (billingState.productsLoaded && !isLivePro) {
                Button(
                    onClick = { onSubscribe(annualSelected) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("subscribe_play_billing_button")
                ) {
                    Text(
                        text = if (annualSelected) "Subscribe Annual ($annualLabel)" else "Subscribe Monthly ($monthlyLabel)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (!isLivePro) {
                if (!proPreviewEnabled) {
                    val useOutlined = billingState.productsLoaded
                    if (useOutlined) {
                        OutlinedButton(
                            onClick = {
                                onToggleProPreview(true)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("enable_pro_preview_button")
                        ) {
                            Text("Enable Pro Preview (Free Test)")
                        }
                    } else {
                        Button(
                            onClick = {
                                onToggleProPreview(true)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("enable_pro_preview_button")
                        ) {
                            Text(
                                text = if (annualSelected) "Unlock Pro Preview ($annualLabel)" else "Unlock Pro Preview ($monthlyLabel)",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            onToggleProPreview(false)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("disable_pro_preview_button")
                    ) {
                        Text("Switch Back to Free Tier View")
                    }
                }
            }

            OutlinedButton(
                onClick = onRestorePurchases,
                enabled = !billingState.isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("restore_purchases_button")
            ) {
                Text(if (billingState.isBusy) "Checking Google Play…" else "Restore Google Play Purchases")
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Subscriptions auto-renew unless canceled at least 24 hours before renewal in Google Play Store settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TextButton(
                        onClick = { onOpenLegal(LegalDocType.PRIVACY_POLICY) },
                        modifier = Modifier.testTag("pro_privacy_link")
                    ) {
                        Text("Privacy", style = MaterialTheme.typography.labelMedium)
                    }
                    Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(
                        onClick = { onOpenLegal(LegalDocType.TERMS_OF_SERVICE) },
                        modifier = Modifier.testTag("pro_terms_link")
                    ) {
                        Text("Terms", style = MaterialTheme.typography.labelMedium)
                    }
                    Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(
                        onClick = onManageSubscription,
                        modifier = Modifier.testTag("pro_manage_subscription_link")
                    ) {
                        Text("Manage Plan", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanOptionCard(
    title: String,
    price: String,
    subtext: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (badge != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                price,
                style = MaterialTheme.typography.headlineMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
            Text(
                subtext,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProBenefit(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
