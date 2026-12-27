package com.northfield.crewbid.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.crewbid.R
import com.northfield.crewbid.domain.FixtureCounts
import com.northfield.crewbid.domain.FloorType
import com.northfield.crewbid.domain.RoomPreset
import com.northfield.crewbid.domain.RoomSpec
import com.northfield.crewbid.ui.theme.TabularCompactStyle
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomEditorSheet(
    initialRoom: RoomSpec?,
    bidId: String,
    onDismiss: () -> Unit,
    onSave: (RoomSpec) -> Unit,
    onDelete: ((String) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var preset by remember { mutableStateOf(initialRoom?.preset ?: RoomPreset.OFFICE_SUITE) }
    var name by remember { mutableStateOf(initialRoom?.name ?: preset.displayName) }
    var zoneName by remember { mutableStateOf(initialRoom?.zoneName ?: "Floor 1") }
    var floorType by remember { mutableStateOf(initialRoom?.floorType ?: preset.defaultFloorType) }
    var sqFtText by remember { mutableStateOf((initialRoom?.cleanableSqFt ?: preset.defaultSqFt).toString()) }
    var toilets by remember { mutableIntStateOf(initialRoom?.fixtures?.toilets ?: preset.defaultFixtures.toilets) }
    var urinals by remember { mutableIntStateOf(initialRoom?.fixtures?.urinals ?: preset.defaultFixtures.urinals) }
    var sinks by remember { mutableIntStateOf(initialRoom?.fixtures?.sinks ?: preset.defaultFixtures.sinks) }
    var desks by remember { mutableIntStateOf(initialRoom?.fixtures?.desks ?: preset.defaultFixtures.desks) }
    var glassDoors by remember {
        mutableIntStateOf(initialRoom?.fixtures?.glassDoors ?: preset.defaultFixtures.glassDoors)
    }
    var frequency by remember { mutableIntStateOf(initialRoom?.frequencyPerWeek ?: preset.defaultFrequency) }
    var tasksText by remember { mutableStateOf((initialRoom?.tasks ?: preset.defaultTasks).joinToString("\n")) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoomEditorHeader(
                isNew = initialRoom == null,
                onDelete = initialRoom?.let { room -> onDelete?.let { { it(room.id) } } },
            )
            if (initialRoom == null) {
                RoomPresetChips(selected = preset) { item ->
                    preset = item
                    name = item.displayName
                    floorType = item.defaultFloorType
                    sqFtText = item.defaultSqFt.toString()
                    toilets = item.defaultFixtures.toilets
                    urinals = item.defaultFixtures.urinals
                    sinks = item.defaultFixtures.sinks
                    desks = item.defaultFixtures.desks
                    glassDoors = item.defaultFixtures.glassDoors
                    frequency = item.defaultFrequency
                    tasksText = item.defaultTasks.joinToString("\n")
                }
            }
            RoomTextInputs(
                zoneName = zoneName,
                onZoneChange = { zoneName = it },
                name = name,
                onNameChange = { name = it },
                sqFtText = sqFtText,
                onSqFtChange = { input -> sqFtText = input.filter { it.isDigit() }.take(6) },
            )
            RoomSurfaceAndFrequency(
                floorType = floorType,
                onFloorSelect = { floorType = it },
                frequency = frequency,
                onFrequencySelect = { frequency = it },
            )
            HorizontalDivider()
            RoomFixtureSection(
                toilets = toilets,
                onToilets = { toilets = it },
                urinals = urinals,
                onUrinals = { urinals = it },
                sinks = sinks,
                onSinks = { sinks = it },
                desks = desks,
                onDesks = { desks = it },
                glassDoors = glassDoors,
                onGlassDoors = { glassDoors = it },
            )
            OutlinedTextField(
                value = tasksText,
                onValueChange = { tasksText = it },
                label = { Text(stringResource(R.string.editor_tasks_label)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            RoomEditorFooter(
                onDismiss = onDismiss,
                onConfirm = {
                    val parsedSqFt = (sqFtText.toIntOrNull() ?: preset.defaultSqFt).coerceIn(20, 500_000)
                    onSave(
                        RoomSpec(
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
                        ),
                    )
                },
            )
        }
    }
}

@Composable
private fun RoomEditorHeader(
    isNew: Boolean,
    onDelete: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(if (isNew) R.string.editor_add_room_title else R.string.editor_edit_room_title),
            style = MaterialTheme.typography.titleLarge,
        )
        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_room_button")) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = stringResource(R.string.editor_delete_room_cd),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomPresetChips(
    selected: RoomPreset,
    onSelect: (RoomPreset) -> Unit,
) {
    Text(stringResource(R.string.editor_room_preset), style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RoomPreset.entries.forEach { item ->
            FilterChip(
                selected = selected == item,
                onClick = { onSelect(item) },
                label = { Text(item.displayName) },
                modifier = Modifier.testTag("preset_${item.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun RoomTextInputs(
    zoneName: String,
    onZoneChange: (String) -> Unit,
    name: String,
    onNameChange: (String) -> Unit,
    sqFtText: String,
    onSqFtChange: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = zoneName,
            onValueChange = onZoneChange,
            label = { Text(stringResource(R.string.editor_zone_label)) },
            singleLine = true,
            modifier = Modifier
                .weight(0.4f)
                .testTag("room_zone_input"),
        )
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.editor_room_name_label)) },
            singleLine = true,
            modifier = Modifier
                .weight(0.6f)
                .testTag("room_name_input"),
        )
    }
    OutlinedTextField(
        value = sqFtText,
        onValueChange = onSqFtChange,
        label = { Text(stringResource(R.string.editor_sqft_label)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("room_sqft_input"),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomSurfaceAndFrequency(
    floorType: FloorType,
    onFloorSelect: (FloorType) -> Unit,
    frequency: Int,
    onFrequencySelect: (Int) -> Unit,
) {
    Text(stringResource(R.string.editor_floor_surface), style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FloorType.entries.forEach { floor ->
            FilterChip(
                selected = floorType == floor,
                onClick = { onFloorSelect(floor) },
                label = { Text(floor.shortCode) },
                modifier = Modifier.testTag("floor_${floor.name.lowercase()}"),
            )
        }
    }
    Text(stringResource(R.string.editor_frequency_label), style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (day in 1..7) {
            FilterChip(
                selected = frequency == day,
                onClick = { onFrequencySelect(day) },
                label = { Text(stringResource(R.string.editor_freq_chip_fmt, day)) },
                modifier = Modifier.testTag("freq_${day}x"),
            )
        }
    }
}

@Composable
private fun RoomFixtureSection(
    toilets: Int,
    onToilets: (Int) -> Unit,
    urinals: Int,
    onUrinals: (Int) -> Unit,
    sinks: Int,
    onSinks: (Int) -> Unit,
    desks: Int,
    onDesks: (Int) -> Unit,
    glassDoors: Int,
    onGlassDoors: (Int) -> Unit,
) {
    Text(stringResource(R.string.editor_fixture_density), style = MaterialTheme.typography.titleSmall)
    FixtureStepperRow(stringResource(R.string.editor_toilet_label), toilets, "toilets", onToilets)
    FixtureStepperRow(stringResource(R.string.editor_urinal_label), urinals, "urinals", onUrinals)
    FixtureStepperRow(stringResource(R.string.editor_sink_label), sinks, "sinks", onSinks)
    FixtureStepperRow(stringResource(R.string.editor_desk_label), desks, "desks", onDesks)
    FixtureStepperRow(stringResource(R.string.editor_glass_label), glassDoors, "glass", onGlassDoors)
}

@Composable
private fun RoomEditorFooter(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.action_cancel))
        }
        Button(
            onClick = onConfirm,
            modifier = Modifier
                .weight(1f)
                .testTag("save_room_button"),
        ) {
            Text(stringResource(R.string.action_save_room))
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
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onValueChange((value - 1).coerceAtLeast(0)) },
                modifier = Modifier.testTag("fixture_dec_$tagKey"),
            ) {
                Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.decrease_cd_fmt, label))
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
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.increase_cd_fmt, label))
            }
        }
    }
}
