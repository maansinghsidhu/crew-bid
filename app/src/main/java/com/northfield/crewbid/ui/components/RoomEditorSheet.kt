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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.crewbid.R
import com.northfield.crewbid.domain.FixtureCounts
import com.northfield.crewbid.domain.FloorType
import com.northfield.crewbid.domain.RoomPreset
import com.northfield.crewbid.domain.RoomSpec
import com.northfield.crewbid.ui.theme.TabularCompactStyle
import java.util.UUID

private data class RoomDraft(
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
    fun applyPreset(item: RoomPreset): RoomDraft = copy(
        preset = item,
        name = item.displayName,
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
        fun fromRoom(initialRoom: RoomSpec?): RoomDraft {
            val basePreset = initialRoom?.preset ?: RoomPreset.OFFICE_SUITE
            val fx = initialRoom?.fixtures ?: basePreset.defaultFixtures
            return RoomDraft(
                preset = basePreset,
                name = initialRoom?.name ?: basePreset.displayName,
                zoneName = initialRoom?.zoneName ?: "Floor 1",
                floorType = initialRoom?.floorType ?: basePreset.defaultFloorType,
                sqFtText = (initialRoom?.cleanableSqFt ?: basePreset.defaultSqFt).toString(),
                toilets = fx.toilets,
                urinals = fx.urinals,
                sinks = fx.sinks,
                desks = fx.desks,
                glassDoors = fx.glassDoors,
                frequency = initialRoom?.frequencyPerWeek ?: basePreset.defaultFrequency,
                tasksText = (initialRoom?.tasks ?: basePreset.defaultTasks).joinToString("\n"),
            )
        }
    }
}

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
    var draft by remember { mutableStateOf(RoomDraft.fromRoom(initialRoom)) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        RoomEditorContent(
            isNew = initialRoom == null,
            draft = draft,
            onDraftChange = { draft = it },
            onDelete = initialRoom?.let { room -> onDelete?.let { { it(room.id) } } },
            onDismiss = onDismiss,
            onConfirm = { onSave(draft.toRoomSpec(initialRoom, bidId)) },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun RoomEditorContent(
    isNew: Boolean,
    draft: RoomDraft,
    onDraftChange: (RoomDraft) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .imePadding()
            .semantics { testTagsAsResourceId = true },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoomEditorHeader(isNew = isNew, onDelete = onDelete)
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isNew) {
                RoomPresetChips(selected = draft.preset) { onDraftChange(draft.applyPreset(it)) }
            }
            RoomTextInputs(
                zoneName = draft.zoneName,
                onZoneChange = { onDraftChange(draft.copy(zoneName = it)) },
                name = draft.name,
                onNameChange = { onDraftChange(draft.copy(name = it)) },
                sqFtText = draft.sqFtText,
                onSqFtChange = { input -> onDraftChange(draft.copy(sqFtText = input.filter { it.isDigit() }.take(6))) },
            )
            RoomSurfaceAndFrequency(
                floorType = draft.floorType,
                onFloorSelect = { onDraftChange(draft.copy(floorType = it)) },
                frequency = draft.frequency,
                onFrequencySelect = { onDraftChange(draft.copy(frequency = it)) },
            )
            HorizontalDivider()
            RoomFixtureSection(draft = draft, onDraftChange = onDraftChange)
            OutlinedTextField(
                value = draft.tasksText,
                onValueChange = { onDraftChange(draft.copy(tasksText = it)) },
                label = { Text(stringResource(R.string.editor_tasks_label)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        RoomEditorFooter(onDismiss = onDismiss, onConfirm = onConfirm)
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
    draft: RoomDraft,
    onDraftChange: (RoomDraft) -> Unit,
) {
    Text(stringResource(R.string.editor_fixture_density), style = MaterialTheme.typography.titleSmall)
    FixtureStepperRow(stringResource(R.string.editor_toilet_label), draft.toilets, "toilets") {
        onDraftChange(draft.copy(toilets = it))
    }
    FixtureStepperRow(stringResource(R.string.editor_urinal_label), draft.urinals, "urinals") {
        onDraftChange(draft.copy(urinals = it))
    }
    FixtureStepperRow(stringResource(R.string.editor_sink_label), draft.sinks, "sinks") {
        onDraftChange(draft.copy(sinks = it))
    }
    FixtureStepperRow(stringResource(R.string.editor_desk_label), draft.desks, "desks") {
        onDraftChange(draft.copy(desks = it))
    }
    FixtureStepperRow(stringResource(R.string.editor_glass_label), draft.glassDoors, "glass") {
        onDraftChange(draft.copy(glassDoors = it))
    }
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
