package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Deck
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DoorFront
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FormatPaint
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Plumbing
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.data.BusinessProfile
import com.example.data.ServiceTemplate
import com.example.data.StarterCatalog
import com.example.data.UiState
import com.example.data.formatCompactCurrency
import com.example.data.formatCurrency
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTerra
import com.example.ui.theme.EmeraldHeroEnd
import com.example.ui.theme.EmeraldHeroStart
import com.example.ui.theme.GoldSecondary
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ToolboxScreen(
    profile: BusinessProfile,
    templatesState: UiState<List<ServiceTemplate>>,
    userEmail: String,
    onCreateQuoteFromCalculator: (ServiceTemplate, Double) -> Unit,
    onUseTemplate: (ServiceTemplate) -> Unit,
    onAddCustomTemplate: () -> Unit,
    onDeleteCustomTemplate: (String) -> Unit,
    onOpenProfileSettings: () -> Unit,
    onExportTaxCsv: () -> Unit,
    onOpenPro: () -> Unit,
    onManageSubscription: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    var hourlyRate by remember(profile.defaultHourlyRate) {
        mutableFloatStateOf(profile.defaultHourlyRate.toFloat().coerceIn(40f, 300f))
    }
    var hours by remember { mutableFloatStateOf(3.0f) }
    var tripFee by remember { mutableFloatStateOf(65f) }
    var materials by remember { mutableFloatStateOf(45f) }
    var markupPct by remember { mutableFloatStateOf(20f) }

    val directCost = materials
    val laborAndTrip = (hourlyRate * hours) + tripFee
    val recommendedPrice = ((laborAndTrip + directCost) * (1f + markupPct / 100f)).roundToInt().toDouble()
    val suggestedDepositPct = if (directCost >= recommendedPrice * 0.3) 50.0 else 30.0
    val suggestedDeposit = recommendedPrice * suggestedDepositPct / 100.0
    val netProfit = (recommendedPrice - directCost).coerceAtLeast(0.0)
    val effectiveHourly = if (hours > 0f) netProfit / hours else netProfit
    val marginPct = if (recommendedPrice > 0.0) netProfit / recommendedPrice * 100.0 else 0.0

    val customTemplates = (templatesState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Smart Bid Calculator Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "HANDYMAN BID CALCULATOR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Dial in profit before you quote",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    // Live Result Banner at top so users see updates effortlessly as they slide
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = EmeraldHeroStart,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(listOf(EmeraldHeroStart, EmeraldHeroEnd)))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "RECOMMENDED BID",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFCFF2E3)
                                        )
                                        Text(
                                            formatCurrency(recommendedPrice),
                                            style = MaterialTheme.typography.displayMedium,
                                            color = Color.White
                                        )
                                    }
                                    Surface(
                                        color = Color(0x28FFFFFF),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0x33FFFFFF))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.End
                                        ) {
                                            Text(
                                                "${suggestedDepositPct.roundToInt()}% Deposit",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFFFEDC4)
                                            )
                                            Text(
                                                formatCompactCurrency(suggestedDeposit),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "Profit ${formatCompactCurrency(netProfit)} • ${formatCompactCurrency(effectiveHourly)}/hr eff. • ${String.format(Locale.US, "%.0f", marginPct)}% margin",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCFF2E3)
                                )
                            }
                        }
                    }

                    // Grouped Sliders
                    Text("LABOR & TRIP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    CalcSlider("Hourly Rate", "$${hourlyRate.roundToInt()}/hr", hourlyRate, 40f..300f) { hourlyRate = it }
                    CalcSlider("On-Site Hours", "${String.format(Locale.US, "%.1f", hours)} hrs", hours, 0.5f..24f) { hours = it }
                    CalcSlider("Trip / Service Call Fee", "$${tripFee.roundToInt()}", tripFee, 0f..175f) { tripFee = it }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text("MATERIALS & CONTINGENCY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    CalcSlider("Materials & Hardware", "$${materials.roundToInt()}", materials, 0f..1000f) { materials = it }
                    CalcSlider("Markup / Buffer", "${markupPct.roundToInt()}%", markupPct, 0f..50f) { markupPct = it }

                    Button(
                        onClick = {
                            onCreateQuoteFromCalculator(
                                ServiceTemplate(
                                    title = "Home Repair / Reno Bid",
                                    category = "Calculated",
                                    description = "${String.format(Locale.US, "%.1f", hours)} hrs labor, $${tripFee.roundToInt()} trip fee & materials",
                                    basePrice = recommendedPrice,
                                    materialCost = directCost.toDouble(),
                                    estimatedHours = hours.toDouble()
                                ),
                                suggestedDepositPct
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("calculator_to_quote_button")
                    ) {
                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Turn Into Homeowner Quote")
                    }
                }
            }
        }

        // Custom Saved Templates Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Your Saved Packs",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onAddCustomTemplate,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("add_template_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Pack")
                }
            }
        }

        if (customTemplates.isNotEmpty()) {
            items(customTemplates, key = { it.id }) { tpl ->
                TemplateCard(
                    template = tpl,
                    isCustom = true,
                    onUse = { onUseTemplate(tpl) },
                    onDelete = { onDeleteCustomTemplate(tpl.id) }
                )
            }
        }

        // Built-In Handyman & Small Reno Packs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Handyman & Small Reno Packs", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Tap any preset to generate a deposit-ready homeowner bid.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(StarterCatalog.builtInTemplates, key = { it.id }) { tpl ->
            TemplateCard(
                template = tpl,
                isCustom = false,
                onUse = { onUseTemplate(tpl) },
                onDelete = null
            )
        }

        // Business Hub Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "BUSINESS & SUBSCRIPTION",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                    SettingsRow(
                        icon = Icons.Outlined.Business,
                        title = "Business Profile & PDF Logo",
                        subtitle = profile.paymentHandle.ifBlank { "Add logo, Venmo/PayPal/Zelle & contact info" },
                        onClick = onOpenProfileSettings,
                        testTag = "settings_profile_row"
                    )
                    SettingsRow(
                        icon = Icons.Outlined.Download,
                        title = "Export Tax-Year CSV",
                        subtitle = "Share quotes, invoices, receipts & mileage as CSV",
                        onClick = onExportTaxCsv,
                        testTag = "settings_export_csv_row"
                    )
                    SettingsRow(
                        icon = Icons.Filled.WorkspacePremium,
                        title = if (profile.proPreviewEnabled) "QuickBill Pro (Active)" else "QuickBill Pro Plan",
                        subtitle = "$12.99/mo or $99/yr • Upgrade or restore purchases",
                        onClick = onOpenPro,
                        testTag = "settings_pro_row"
                    )
                    SettingsRow(
                        icon = Icons.Outlined.OpenInNew,
                        title = "Manage Play Subscription",
                        subtitle = "Review billing or cancel anytime in Google Play",
                        onClick = onManageSubscription,
                        testTag = "settings_manage_subscription_row"
                    )
                    SettingsRow(
                        icon = Icons.Outlined.PrivacyTip,
                        title = "Privacy Policy",
                        subtitle = "How QuickBill protects & stores your data",
                        onClick = onOpenPrivacyPolicy,
                        testTag = "settings_privacy_row"
                    )
                    SettingsRow(
                        icon = Icons.Outlined.Description,
                        title = "Terms of Service",
                        subtitle = "Usage terms & subscription renewal details",
                        onClick = onOpenTerms,
                        testTag = "settings_terms_row"
                    )
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (userEmail.isNotBlank()) "Sign out ($userEmail)" else "Sign out",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onDeleteAccount,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("delete_account_button")
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Delete Account & Data")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(88.dp)) }
    }
}

@Composable
private fun CalcSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                valueText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

private fun templateVisual(category: String): Pair<ImageVector, Color> = when {
    category.contains("Wall", true) -> Icons.Outlined.FormatPaint to AccentIndigo
    category.contains("Bath", true) || category.contains("Plumb", true) -> Icons.Outlined.Plumbing to AccentTeal
    category.contains("Install", true) -> Icons.Outlined.Tv to Color(0xFF334155)
    category.contains("Floor", true) -> Icons.Outlined.GridView to GoldSecondary
    category.contains("Carpentry", true) -> Icons.Outlined.DoorFront to AccentTerra
    category.contains("Kitchen", true) -> Icons.Outlined.Kitchen to EmeraldHeroEnd
    category.contains("Exterior", true) -> Icons.Outlined.Deck to Color(0xFF4D7C0F)
    else -> Icons.Outlined.Handyman to EmeraldHeroEnd
}

@Composable
private fun TemplateCard(
    template: ServiceTemplate,
    isCustom: Boolean,
    onUse: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val (icon, tint) = templateVisual(template.category)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onUse)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tint.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = template.category, tint = tint, modifier = Modifier.size(22.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    template.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Est. profit ${formatCompactCurrency(template.estimatedProfit)} • ~${formatCompactCurrency(template.effectiveHourly)}/hr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (template.description.isNotBlank()) {
                    Text(
                        template.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatCompactCurrency(template.basePrice),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isCustom && onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete template",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Text(
                        "Tap → bid",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
