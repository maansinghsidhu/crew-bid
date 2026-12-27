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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.crewbid.R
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
            Text(
                stringResource(
                    if (isNew) R.string.building_new_title else R.string.building_edit_title,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = buildingName,
                    onValueChange = { buildingName = it },
                    label = { Text(stringResource(R.string.building_name_label)) },
                    placeholder = { Text(stringResource(R.string.building_name_placeholder)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("building_name_input"),
                )
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text(stringResource(R.string.building_client_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("building_client_input"),
                )
                OutlinedTextField(
                    value = facilityType,
                    onValueChange = { facilityType = it },
                    label = { Text(stringResource(R.string.building_facility_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!isNew) {
                    Text(
                        stringResource(R.string.building_status_label),
                        style = MaterialTheme.typography.titleSmall,
                    )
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
                    if (confirmDelete) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { confirmDelete = false }) {
                                Text(stringResource(R.string.action_keep))
                            }
                            TextButton(onClick = onDelete) {
                                Text(
                                    stringResource(R.string.action_confirm_delete),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    } else {
                        TextButton(onClick = { confirmDelete = true }) {
                            Text(
                                stringResource(R.string.action_delete_bid),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(buildingName, clientName, facilityType, status) },
                modifier = Modifier.testTag("save_building_button"),
            ) {
                Text(
                    stringResource(
                        if (isNew) R.string.action_create_bid else R.string.action_save_changes,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
