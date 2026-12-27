package com.northfield.crewbid.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.northfield.crewbid.domain.BidStatus
import com.northfield.crewbid.domain.BuildingBid

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuildingDialog(
    existingBid: BuildingBid?,
    isNew: Boolean,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (buildingName: String, clientName: String, facilityType: String, status: BidStatus) -> Unit,
    onDelete: () -> Unit,
) {
    var buildingName by remember { mutableStateOf(if (isNew) "" else existingBid?.buildingName.orEmpty()) }
    var clientName by remember { mutableStateOf(if (isNew) "" else existingBid?.clientName.orEmpty()) }
    var facilityType by remember {
        mutableStateOf(if (isNew) "Commercial Office" else existingBid?.facilityType ?: "Commercial Office")
    }
    var status by remember { mutableStateOf(if (isNew) BidStatus.DRAFT else existingBid?.status ?: BidStatus.DRAFT) }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isNew) "New Building Walkthrough" else "Edit Building Profile")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = buildingName,
                    onValueChange = { buildingName = it },
                    label = { Text("Building Name") },
                    placeholder = { Text("e.g. Harborview Clinic") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("building_name_input"),
                )
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Client / Property Manager") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("building_client_input"),
                )
                OutlinedTextField(
                    value = facilityType,
                    onValueChange = { facilityType = it },
                    label = { Text("Facility Type") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!isNew) {
                    Text("Bid Status", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BidStatus.entries.forEach { item ->
                            FilterChip(
                                selected = status == item,
                                onClick = { status = item },
                                label = { Text(item.label) },
                            )
                        }
                    }
                }
                if (!isNew && canDelete) {
                    BuildingDeleteSection(
                        confirmDelete = confirmDelete,
                        onRequestConfirm = { confirmDelete = true },
                        onCancelConfirm = { confirmDelete = false },
                        onDelete = onDelete,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(buildingName, clientName, facilityType, status) },
                modifier = Modifier.testTag("save_building_button"),
            ) {
                Text(if (isNew) "Create Bid" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun BuildingDeleteSection(
    confirmDelete: Boolean,
    onRequestConfirm: () -> Unit,
    onCancelConfirm: () -> Unit,
    onDelete: () -> Unit,
) {
    if (confirmDelete) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onCancelConfirm) { Text("Keep") }
            TextButton(onClick = onDelete) {
                Text("Confirm Delete", color = MaterialTheme.colorScheme.error)
            }
        }
    } else {
        TextButton(onClick = onRequestConfirm) {
            Text("Delete Building Bid", color = MaterialTheme.colorScheme.error)
        }
    }
}
