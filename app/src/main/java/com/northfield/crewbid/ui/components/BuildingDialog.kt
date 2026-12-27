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
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.crewbid.R
import com.northfield.crewbid.domain.BidStatus
import com.northfield.crewbid.domain.BuildingBid

@OptIn(ExperimentalComposeUiApi::class)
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
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = {
            Text(
                stringResource(if (isNew) R.string.building_new_title else R.string.building_edit_title),
            )
        },
        text = {
            BuildingDialogBody(
                buildingName = buildingName,
                onBuildingNameChange = { buildingName = it },
                clientName = clientName,
                onClientNameChange = { clientName = it },
                facilityType = facilityType,
                onFacilityTypeChange = { facilityType = it },
                isNew = isNew,
                status = status,
                onStatusChange = { status = it },
                canDelete = canDelete,
                confirmDelete = confirmDelete,
                onConfirmDeleteToggle = { confirmDelete = it },
                onDelete = onDelete,
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(buildingName, clientName, facilityType, status) },
                modifier = Modifier.testTag("save_building_button"),
            ) {
                Text(
                    stringResource(if (isNew) R.string.action_create_bid else R.string.action_save_changes),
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun BuildingDialogBody(
    buildingName: String,
    onBuildingNameChange: (String) -> Unit,
    clientName: String,
    onClientNameChange: (String) -> Unit,
    facilityType: String,
    onFacilityTypeChange: (String) -> Unit,
    isNew: Boolean,
    status: BidStatus,
    onStatusChange: (BidStatus) -> Unit,
    canDelete: Boolean,
    confirmDelete: Boolean,
    onConfirmDeleteToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = buildingName,
            onValueChange = onBuildingNameChange,
            label = { Text(stringResource(R.string.building_name_label)) },
            placeholder = { Text(stringResource(R.string.building_name_placeholder)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("building_name_input"),
        )
        OutlinedTextField(
            value = clientName,
            onValueChange = onClientNameChange,
            label = { Text(stringResource(R.string.building_client_label)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("building_client_input"),
        )
        OutlinedTextField(
            value = facilityType,
            onValueChange = onFacilityTypeChange,
            label = { Text(stringResource(R.string.building_facility_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!isNew) {
            Text(stringResource(R.string.building_status_label), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BidStatus.entries.forEach { item ->
                    FilterChip(
                        selected = status == item,
                        onClick = { onStatusChange(item) },
                        label = { Text(item.label) },
                    )
                }
            }
        }
        if (!isNew && canDelete) {
            DeleteBidPromptRow(
                confirmDelete = confirmDelete,
                onConfirmDeleteToggle = onConfirmDeleteToggle,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun DeleteBidPromptRow(
    confirmDelete: Boolean,
    onConfirmDeleteToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    if (confirmDelete) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onConfirmDeleteToggle(false) }) {
                Text(stringResource(R.string.action_keep))
            }
            TextButton(onClick = onDelete) {
                Text(stringResource(R.string.action_confirm_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    } else {
        TextButton(onClick = { onConfirmDeleteToggle(true) }) {
            Text(stringResource(R.string.action_delete_bid), color = MaterialTheme.colorScheme.error)
        }
    }
}
