package com.northfield.crewbid.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.crewbid.domain.BidLedgerResult
import com.northfield.crewbid.domain.BuildingBid
import com.northfield.crewbid.domain.IssaBidCalculator
import com.northfield.crewbid.domain.IssaProductionRates
import com.northfield.crewbid.domain.RoomCalculation
import com.northfield.crewbid.domain.RoomSpec
import com.northfield.crewbid.ui.components.MarginWaterfallCanvas
import com.northfield.crewbid.ui.theme.TabularCompactStyle
import com.northfield.crewbid.ui.theme.TabularMetricStyle
import java.util.Locale

@Composable
fun RoomTreePane(
    bid: BuildingBid?,
    ledger: BidLedgerResult,
    rates: IssaProductionRates,
    showCompactWaterfall: Boolean,
    onAddRoom: () -> Unit,
    onEditRoom: (RoomSpec) -> Unit,
    onAdjustFrequency: (String, Int) -> Unit,
    onDeleteRoom: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (bid == null) {
        EmptyBuildingPrompt(onAddRoom = onAddRoom, modifier = modifier)
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("room_tree_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "summary_header") {
            WalkthroughSummaryCard(
                bid = bid,
                ledger = ledger,
                showCompactWaterfall = showCompactWaterfall,
                onAddRoom = onAddRoom,
            )
        }

        if (bid.rooms.isEmpty()) {
            item(key = "empty_rooms") {
                EmptyRoomsCard(onAddRoom = onAddRoom)
            }
        } else {
            itemsIndexed(
                items = bid.rooms,
                key = { _, room -> room.id },
            ) { index, room ->
                val calc = ledger.roomCalculations[room.id]
                    ?: IssaBidCalculator.computeRoomCalculation(room, rates, bid.weeksPerMonth)
                RoomTreeCard(
                    index = index,
                    room = room,
                    calc = calc,
                    onClick = { onEditRoom(room) },
                    onAdjustFrequency = { delta -> onAdjustFrequency(room.id, delta) },
                    onDelete = { onDeleteRoom(room.id) },
                )
            }
        }
        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(72.dp))
        }
    }
}

@Composable
private fun WalkthroughSummaryCard(
    bid: BuildingBid,
    ledger: BidLedgerResult,
    showCompactWaterfall: Boolean,
    onAddRoom: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bid.facilityType.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "%,d sq ft · %d rooms · %d fixtures",
                            ledger.totalCleanableSqFt,
                            bid.rooms.size,
                            ledger.totalFixtures,
                        ),
                        style = TabularCompactStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = onAddRoom,
                    modifier = Modifier.testTag("add_room_button"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Room", modifier = Modifier.padding(start = 4.dp))
                }
            }

            if (showCompactWaterfall) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MarginWaterfallCanvas(
                    ledger = ledger,
                    compact = true,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomTreeCard(
    index: Int,
    room: RoomSpec,
    calc: RoomCalculation,
    onClick: () -> Unit,
    onAdjustFrequency: (Int) -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("room_card_$index")
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.zoneName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = room.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClick) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit ${room.name}",
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove ${room.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SpecTag("${room.cleanableSqFt} sq ft")
                SpecTag(room.floorType.shortCode)
                SpecTag(String.format(Locale.US, "%.1f min/visit", calc.totalMinutesPerVisit))
                if (room.fixtures.totalFixtures > 0) {
                    SpecTag("${room.fixtures.totalFixtures} fixtures")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            RoomCardFrequencyBar(
                index = index,
                monthlyHours = calc.monthlyHours,
                frequencyPerWeek = room.frequencyPerWeek,
                onAdjustFrequency = onAdjustFrequency,
            )
        }
    }
}

@Composable
private fun RoomCardFrequencyBar(
    index: Int,
    monthlyHours: Double,
    frequencyPerWeek: Int,
    onAdjustFrequency: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = String.format(Locale.US, "%.1f hrs/mo", monthlyHours),
            style = TabularMetricStyle.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onAdjustFrequency(-1) },
                enabled = frequencyPerWeek > 1,
                modifier = Modifier.testTag("room_freq_dec_$index"),
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease weekly frequency")
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = "${frequencyPerWeek}x/wk",
                    style = TabularCompactStyle,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .widthIn(min = 48.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("room_freq_val_$index"),
                )
            }
            IconButton(
                onClick = { onAdjustFrequency(1) },
                enabled = frequencyPerWeek < 7,
                modifier = Modifier.testTag("room_freq_inc_$index"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Increase weekly frequency")
            }
        }
    }
}

@Composable
private fun SpecTag(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.extraSmall,
    ) {
        Text(
            text = text,
            style = TabularCompactStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun EmptyRoomsCard(onAddRoom: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Apartment,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
            Text("No rooms in this building yet", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Add offices, restrooms, or lobbies with fixture counts to calculate ISSA 612 hours.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onAddRoom,
                modifier = Modifier.testTag("empty_add_room_button"),
            ) {
                Text("Add First Room")
            }
        }
    }
}

@Composable
private fun EmptyBuildingPrompt(
    onAddRoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("No active building selected", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(onClick = onAddRoom) {
            Text("Start Walkthrough")
        }
    }
}
