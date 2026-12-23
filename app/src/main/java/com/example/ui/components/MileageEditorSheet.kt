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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.MileageTrip
import com.example.data.TripPurpose
import com.example.data.formatCurrency

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MileageEditorSheet(
    initialTrip: MileageTrip,
    recentJobRefs: List<String>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (MileageTrip) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var description by remember(initialTrip) { mutableStateOf(initialTrip.description) }
    var purpose by remember(initialTrip) { mutableStateOf(initialTrip.parsedPurpose) }
    var milesText by remember(initialTrip) {
        mutableStateOf(
            if (initialTrip.miles > 0.0) {
                if (initialTrip.miles % 1.0 == 0.0) initialTrip.miles.toInt().toString()
                else initialTrip.miles.toString()
            } else ""
        )
    }
    var rateText by remember(initialTrip) {
        mutableStateOf(String.format(java.util.Locale.US, "%.2f", initialTrip.ratePerMile))
    }
    var jobRef by remember(initialTrip) { mutableStateOf(initialTrip.jobRef) }
    var notes by remember(initialTrip) { mutableStateOf(initialTrip.notes) }

    val parsedMiles = milesText.toDoubleOrNull() ?: 0.0
    val parsedRate = (rateText.toDoubleOrNull() ?: MileageTrip.DEFAULT_IRS_MILEAGE_RATE).coerceIn(0.0, 5.0)
    val estDeduction = (parsedMiles * parsedRate).coerceAtLeast(0.0)
    val canSave = !isSaving && description.isNotBlank() && parsedMiles > 0.0 && parsedMiles <= 10_000.0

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
                    text = if (initialTrip.id.isBlank()) "Log Mileage Trip" else "Edit Mileage Trip",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close mileage editor")
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(120) },
                label = { Text("Route / Destination *") },
                placeholder = { Text("e.g., Shop → Home Depot → Oak St Job") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mileage_desc_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Trip Purpose", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TripPurpose.entries.forEach { item ->
                        FilterChip(
                            selected = purpose == item,
                            onClick = { purpose = item },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag("mileage_purpose_${item.name.lowercase()}")
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = milesText,
                    onValueChange = { milesText = it },
                    label = { Text("Round-Trip Miles *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mileage_miles_input")
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text("Rate ($/mile)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mileage_rate_input")
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Estimated Tax Deduction",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "Included automatically in Tax CSV export",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Text(
                        formatCurrency(estDeduction),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            OutlinedTextField(
                value = jobRef,
                onValueChange = { jobRef = it.take(30) },
                label = { Text("Link to Job Ref # (Optional)") },
                placeholder = { Text("e.g., QB-1002") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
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

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Odometer / Notes (Optional)") },
                placeholder = { Text("e.g., Start 48,210 → End 48,232") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onSave(
                        initialTrip.copy(
                            description = description.trim(),
                            purpose = purpose.name,
                            miles = parsedMiles.coerceIn(0.1, 10_000.0),
                            ratePerMile = parsedRate,
                            jobRef = jobRef.trim(),
                            notes = notes.trim()
                        )
                    )
                },
                enabled = canSave,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_mileage_button")
            ) {
                Text(if (isSaving) "Saving…" else if (initialTrip.id.isBlank()) "Save Mileage Trip" else "Update Trip")
            }
        }
    }
}
