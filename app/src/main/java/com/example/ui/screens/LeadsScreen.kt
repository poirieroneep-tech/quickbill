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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClientLead
import com.example.data.LeadStage
import com.example.data.UiState
import com.example.data.formatCompactCurrency
import com.example.data.formatCurrency
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineErrorBanner
import com.example.ui.components.InlineLoadingState
import com.example.ui.components.LeadStagePill
import com.example.ui.theme.EmeraldHeroEnd
import com.example.ui.theme.EmeraldHeroStart

@Composable
fun LeadsScreen(
    leadsState: UiState<List<ClientLead>>,
    onAddLead: () -> Unit,
    onEditLead: (ClientLead) -> Unit,
    onOpenScripts: (ClientLead) -> Unit,
    onConvertToQuote: (ClientLead) -> Unit,
    onAdvanceStage: (String, LeadStage) -> Unit,
    onDeleteLead: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (leadsState) {
            UiState.Loading -> item { InlineLoadingState() }
            is UiState.Error -> item { InlineErrorBanner(leadsState.message) }
            is UiState.Success -> {
                val leads = leadsState.data
                val openPipeline = leads.filter { it.parsedStage != LeadStage.LOST }.sumOf { it.estimatedValue }
                val newCount = leads.count { it.parsedStage == LeadStage.NEW }
                val quotedCount = leads.count { it.parsedStage == LeadStage.QUOTED }
                val wonCount = leads.count { it.parsedStage == LeadStage.WON }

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
                                        "OPEN PIPELINE VALUE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFCFF2E3)
                                    )
                                    Text(
                                        formatCurrency(openPipeline),
                                        style = MaterialTheme.typography.displayMedium,
                                        color = Color.White
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PipelineGlassChip("New", newCount.toString(), Modifier.weight(1f))
                                    PipelineGlassChip("Quoted", quotedCount.toString(), Modifier.weight(1f))
                                    PipelineGlassChip("Won", wonCount.toString(), Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (leads.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.PersonSearch,
                            title = "Never lose a warm lead",
                            subtitle = "Save prospects, send proven follow-up scripts via text or email, and convert them to a PDF quote in one tap.",
                            actionLabel = "Add First Lead",
                            onAction = onAddLead
                        )
                    }
                } else {
                    items(leads, key = { it.id }) { lead ->
                        LeadCard(
                            lead = lead,
                            onEdit = { onEditLead(lead) },
                            onScripts = { onOpenScripts(lead) },
                            onConvert = { onConvertToQuote(lead) },
                            onAdvance = { next -> onAdvanceStage(lead.id, next) },
                            onDelete = { onDeleteLead(lead.id) }
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(88.dp)) }
    }
}

@Composable
private fun PipelineGlassChip(label: String, count: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color(0x22FFFFFF),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(count, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
            Text(label, style = MaterialTheme.typography.bodySmall, color = Color(0xFFCFF2E3))
        }
    }
}

@Composable
private fun LeadCard(
    lead: ClientLead,
    onEdit: () -> Unit,
    onScripts: () -> Unit,
    onConvert: () -> Unit,
    onAdvance: (LeadStage) -> Unit,
    onDelete: () -> Unit
) {
    val initials = lead.clientName
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "?" }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onEdit)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lead.clientName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (lead.contactInfo.isNotBlank()) {
                        Text(
                            text = lead.contactInfo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = formatCompactCurrency(lead.estimatedValue),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = lead.jobSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LeadStagePill(lead.parsedStage)
                val nextStage = when (lead.parsedStage) {
                    LeadStage.NEW -> LeadStage.QUOTED
                    LeadStage.QUOTED -> LeadStage.WON
                    LeadStage.WON -> null
                    LeadStage.LOST -> LeadStage.NEW
                }
                if (nextStage != null) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onAdvance(nextStage) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Move → ${nextStage.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete lead",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onScripts,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("lead_script_button")
                ) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Follow Up")
                }
                Button(
                    onClick = onConvert,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("lead_convert_button")
                ) {
                    Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Make Quote")
                }
            }
        }
    }
}
