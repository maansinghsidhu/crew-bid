package com.northfield.crewbid.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.crewbid.domain.FixtureCounts
import com.northfield.crewbid.domain.FloorType
import com.northfield.crewbid.domain.RoomPreset
import com.northfield.crewbid.domain.RoomSpec
import com.northfield.crewbid.ui.theme.TabularCompactStyle
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun RoomEditorSheet(
    initialRoom: RoomSpec?,
    bidId: String,
    onDismiss: () -> Unit,
    onSave: (RoomSpec) -> Unit,
    onDelete: ((String) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        RoomEditorSheetBody(
            initialRoom = initialRoom,
            bidId = bidId,
            onDismiss = onDismiss,
            onSave = onSave,
            onDelete = onDelete,
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun RoomEditorSheetBody(
    initialRoom: RoomSpec?,
    bidId: String,
    onDismiss: () -> Unit,
    onSave: (RoomSpec) -> Unit,
    onDelete: ((String) -> Unit)?,
) {
    var form by remember(initialRoom?.id) {
        mutableStateOf(RoomFormState.from(initialRoom))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .imePadding()
            .semantics { testTagsAsResourceId = true },
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoomSheetHeader(
                isNew = initialRoom == null,
                onDelete = if (initialRoom != null && onDelete != null) {
                    { onDelete(initialRoom.id) }
                } else {
                    null
                },
            )
            if (initialRoom == null) {
                RoomPresetChips(
                    selectedPreset = form.preset,
                    onSelectPreset = { item -> form = RoomFormState.fromPreset(item) },
                )
            }
            RoomIdentityFields(
                zoneName = form.zoneName,
                name = form.name,
                sqFtText = form.sqFtText,
                onZoneChange = { form = form.copy(zoneName = it) },
                onNameChange = { form = form.copy(name = it) },
                onSqFtChange = { input -> form = form.copy(sqFtText = input.filter { it.isDigit() }.take(6)) },
            )
            FloorAndFrequencySection(
                floorType = form.floorType,
                frequency = form.frequency,
                onSelectFloor = { form = form.copy(floorType = it) },
                onSelectFrequency = { form = form.copy(frequency = it) },
            )
            HorizontalDivider()
            RoomFixturesAndTasksSection(
                form = form,
                onFormChange = { form = it },
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        RoomSheetActions(
            onDismiss = onDismiss,
            onSaveClick = { onSave(form.toRoomSpec(initialRoom, bidId)) },
        )
    }
}

private data class RoomFormState(
    val preset: RoomPreset,
    val name: String,
    val zoneName: String,
    val floorType: FloorType,
    val sqFtText: String,
    val toilets: Int,
    val urinals: Int,
    val sinks: Int,
    val desks: Int,
    val glassDoors: Int,
    val frequency: Int,
    val tasksText: String,
) {
    fun toRoomSpec(
        initialRoom: RoomSpec?,
        bidId: String,
    ): RoomSpec {
        val parsedSqFt = (sqFtText.toIntOrNull() ?: preset.defaultSqFt).coerceIn(20, 500_000)
        return RoomSpec(
            id = initialRoom?.id ?: "room-${UUID.randomUUID().toString().take(8)}",
            bidId = bidId,
            zoneName = zoneName.trim().ifBlank { "Floor 1" },
            name = name.trim().ifBlank { preset.displayName },
            preset = preset,
            floorType = floorType,
            cleanableSqFt = parsedSqFt,
            fixtures = FixtureCounts(toilets, urinals, sinks, desks, glassDoors),
            frequencyPerWeek = frequency.coerceIn(1, 7),
            tasks = tasksText.lines().map { it.trim() }.filter { it.isNotBlank() },
            sortOrder = initialRoom?.sortOrder ?: 0,
        )
    }

    companion object {
        fun from(initialRoom: RoomSpec?): RoomFormState {
            val preset = initialRoom?.preset ?: RoomPreset.OFFICE_SUITE
            return RoomFormState(
                preset = preset,
                name = initialRoom?.name ?: preset.displayName,
                zoneName = initialRoom?.zoneName ?: "Floor 1",
                floorType = initialRoom?.floorType ?: preset.defaultFloorType,
                sqFtText = (initialRoom?.cleanableSqFt ?: preset.defaultSqFt).toString(),
                toilets = initialRoom?.fixtures?.toilets ?: preset.defaultFixtures.toilets,
                urinals = initialRoom?.fixtures?.urinals ?: preset.defaultFixtures.urinals,
                sinks = initialRoom?.fixtures?.sinks ?: preset.defaultFixtures.sinks,
                desks = initialRoom?.fixtures?.desks ?: preset.defaultFixtures.desks,
                glassDoors = initialRoom?.fixtures?.glassDoors ?: preset.defaultFixtures.glassDoors,
                frequency = initialRoom?.frequencyPerWeek ?: preset.defaultFrequency,
                tasksText = (initialRoom?.tasks ?: preset.defaultTasks).joinToString("\n"),
            )
        }

        fun fromPreset(item: RoomPreset): RoomFormState = RoomFormState(
            preset = item,
            name = item.displayName,
            zoneName = "Floor 1",
            floorType = item.defaultFloorType,
            sqFtText = item.defaultSqFt.toString(),
            toilets = item.defaultFixtures.toilets,
            urinals = item.defaultFixtures.urinals,
            sinks = item.defaultFixtures.sinks,
            desks = item.defaultFixtures.desks,
            glassDoors = item.defaultFixtures.glassDoors,
            frequency = item.defaultFrequency,
            tasksText = item.defaultTasks.joinToString("\n"),
        )
    }
}

@Composable
private fun RoomFixturesAndTasksSection(
    form: RoomFormState,
    onFormChange: (RoomFormState) -> Unit,
) {
    Text("Fixture Density (ISSA 612 Multipliers)", style = MaterialTheme.typography.titleSmall)
    FixtureStepperRow("Toilets", form.toilets, "toilets") { onFormChange(form.copy(toilets = it)) }
    FixtureStepperRow("Urinals", form.urinals, "urinals") { onFormChange(form.copy(urinals = it)) }
    FixtureStepperRow("Sinks", form.sinks, "sinks") { onFormChange(form.copy(sinks = it)) }
    FixtureStepperRow("Desks / Workstations", form.desks, "desks") { onFormChange(form.copy(desks = it)) }
    FixtureStepperRow("Glass Doors / Partitions", form.glassDoors, "glass") { onFormChange(form.copy(glassDoors = it)) }

    OutlinedTextField(
        value = form.tasksText,
        onValueChange = { onFormChange(form.copy(tasksText = it)) },
        label = { Text("Nightly / Weekly Tasks (1 per line)") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun RoomSheetHeader(
    isNew: Boolean,
    onDelete: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (isNew) "Add Room to Walkthrough" else "Edit Room Specs",
            style = MaterialTheme.typography.titleLarge,
        )
        if (onDelete != null) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_room_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete room",
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomPresetChips(
    selectedPreset: RoomPreset,
    onSelectPreset: (RoomPreset) -> Unit,
) {
    Text("Room Preset", style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RoomPreset.entries.forEach { item ->
            FilterChip(
                selected = selectedPreset == item,
                onClick = { onSelectPreset(item) },
                label = { Text(item.displayName) },
                modifier = Modifier.testTag("preset_${item.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun RoomIdentityFields(
    zoneName: String,
    name: String,
    sqFtText: String,
    onZoneChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onSqFtChange: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = zoneName,
            onValueChange = onZoneChange,
            label = { Text("Zone / Floor") },
            singleLine = true,
            modifier = Modifier
                .weight(0.4f)
                .testTag("room_zone_input"),
        )
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Room Name") },
            singleLine = true,
            modifier = Modifier
                .weight(0.6f)
                .testTag("room_name_input"),
        )
    }

    OutlinedTextField(
        value = sqFtText,
        onValueChange = onSqFtChange,
        label = { Text("Cleanable Area (sq ft)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("room_sqft_input"),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FloorAndFrequencySection(
    floorType: FloorType,
    frequency: Int,
    onSelectFloor: (FloorType) -> Unit,
    onSelectFrequency: (Int) -> Unit,
) {
    Text("Floor Surface", style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FloorType.entries.forEach { floor ->
            FilterChip(
                selected = floorType == floor,
                onClick = { onSelectFloor(floor) },
                label = { Text(floor.shortCode) },
                modifier = Modifier.testTag("floor_${floor.name.lowercase()}"),
            )
        }
    }

    Text("Service Frequency (Days / Week)", style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (day in 1..7) {
            FilterChip(
                selected = frequency == day,
                onClick = { onSelectFrequency(day) },
                label = { Text("${day}x") },
                modifier = Modifier.testTag("freq_${day}x"),
            )
        }
    }
}

@Composable
private fun RoomSheetActions(
    onDismiss: () -> Unit,
    onSaveClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f),
        ) {
            Text("Cancel")
        }
        Button(
            onClick = onSaveClick,
            modifier = Modifier
                .weight(1f)
                .testTag("save_room_button"),
        ) {
            Text("Save Room")
        }
    }
}

@Composable
private fun FixtureStepperRow(
    label: String,
    value: Int,
    tagKey: String,
    onValueChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onValueChange((value - 1).coerceAtLeast(0)) },
                modifier = Modifier.testTag("fixture_dec_$tagKey"),
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease $label")
            }
            Text(
                text = value.toString(),
                style = TabularCompactStyle,
                modifier = Modifier
                    .widthIn(min = 28.dp)
                    .testTag("fixture_val_$tagKey"),
            )
            IconButton(
                onClick = { onValueChange((value + 1).coerceAtMost(200)) },
                modifier = Modifier.testTag("fixture_inc_$tagKey"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Increase $label")
            }
        }
    }
}
