package com.northfield.crewbid.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.crewbid.domain.BidLedgerResult
import com.northfield.crewbid.domain.RoomSpec
import com.northfield.crewbid.ui.CrewBidUiState
import com.northfield.crewbid.ui.WorkspaceMode
import com.northfield.crewbid.ui.theme.TabularCompactStyle
import com.northfield.crewbid.ui.theme.TabularMetricStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BidWorkspaceScreen(
    state: CrewBidUiState,
    snackbarHostState: SnackbarHostState,
    onSelectBid: (String) -> Unit,
    onNewBuilding: () -> Unit,
    onEditBuilding: () -> Unit,
    onSelectWorkspaceMode: (WorkspaceMode) -> Unit,
    onAddRoom: () -> Unit,
    onEditRoom: (RoomSpec) -> Unit,
    onAdjustRoomFrequency: (String, Int) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onUpdateFinancials: (wage: Double?, burden: Double?, supply: Double?, margin: Double?) -> Unit,
    onAdjustShiftHeadcount: (String, Int) -> Unit,
    onAddShift: (String) -> Unit,
    onGenerateAiScope: (notes: String, bitmap: Bitmap?) -> Unit,
    onApplyAiToCurrentBid: () -> Unit,
    onCreateNewBidFromAi: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val activeBid = state.activeBid
    val ledger = state.activeLedger

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            WorkspaceTopBar(
                state = state,
                onSelectBid = onSelectBid,
                onNewBuilding = onNewBuilding,
                onEditBuilding = onEditBuilding,
                onOpenExport = onOpenExport,
                onOpenSettings = onOpenSettings,
            )
        },
        bottomBar = {
            LiveBidStrip(
                ledger = ledger,
                isPro = state.entitlement.isPro,
                onInspectLedger = { onSelectWorkspaceMode(WorkspaceMode.MARGIN_LEDGER) },
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isExpanded = maxWidth >= 600.dp
            if (isExpanded) {
                ExpandedSplitWorkspace(
                    state = state,
                    ledger = ledger,
                    onSelectWorkspaceMode = onSelectWorkspaceMode,
                    onAddRoom = onAddRoom,
                    onEditRoom = onEditRoom,
                    onAdjustRoomFrequency = onAdjustRoomFrequency,
                    onDeleteRoom = onDeleteRoom,
                    onUpdateFinancials = onUpdateFinancials,
                    onAdjustShiftHeadcount = onAdjustShiftHeadcount,
                    onAddShift = onAddShift,
                    onGenerateAiScope = onGenerateAiScope,
                    onApplyAiToCurrentBid = onApplyAiToCurrentBid,
                    onCreateNewBidFromAi = onCreateNewBidFromAi,
                    onOpenSettings = onOpenSettings,
                )
            } else {
                CompactTabbedWorkspace(
                    state = state,
                    ledger = ledger,
                    onSelectWorkspaceMode = onSelectWorkspaceMode,
                    onAddRoom = onAddRoom,
                    onEditRoom = onEditRoom,
                    onAdjustRoomFrequency = onAdjustRoomFrequency,
                    onDeleteRoom = onDeleteRoom,
                    onUpdateFinancials = onUpdateFinancials,
                    onAdjustShiftHeadcount = onAdjustShiftHeadcount,
                    onAddShift = onAddShift,
                    onGenerateAiScope = onGenerateAiScope,
                    onApplyAiToCurrentBid = onApplyAiToCurrentBid,
                    onCreateNewBidFromAi = onCreateNewBidFromAi,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkspaceTopBar(
    state: CrewBidUiState,
    onSelectBid: (String) -> Unit,
    onNewBuilding: () -> Unit,
    onEditBuilding: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val activeBid = state.activeBid

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        title = {
            WorkspaceBuildingSelector(
                bids = state.bids,
                activeBidName = activeBid?.buildingName,
                hasActiveBid = activeBid != null,
                isPro = state.entitlement.isPro,
                menuExpanded = menuExpanded,
                onExpandChange = { menuExpanded = it },
                onSelectBid = onSelectBid,
                onNewBuilding = onNewBuilding,
                onEditBuilding = onEditBuilding,
            )
        },
        actions = {
            IconButton(
                onClick = onOpenExport,
                modifier = Modifier.testTag("open_export_button"),
            ) {
                Icon(Icons.Default.IosShare, contentDescription = "Export scope or CSV")
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("open_settings_button"),
            ) {
                Icon(
                    imageVector = if (state.entitlement.isPro) {
                        Icons.Default.WorkspacePremium
                    } else {
                        Icons.Default.Settings
                    },
                    contentDescription = "Settings and CrewBid Pro",
                    tint = if (state.entitlement.isPro) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        },
    )
}

@Composable
private fun WorkspaceBuildingSelector(
    bids: List<com.northfield.crewbid.domain.BuildingBid>,
    activeBidName: String?,
    hasActiveBid: Boolean,
    isPro: Boolean,
    menuExpanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onSelectBid: (String) -> Unit,
    onNewBuilding: () -> Unit,
    onEditBuilding: () -> Unit,
) {
    Box {
        Row(
            modifier = Modifier
                .clickable { onExpandChange(true) }
                .padding(vertical = 6.dp)
                .testTag("building_selector"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = if (isPro) "CREWBID PRO" else "CREWBID",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = activeBidName ?: "Select Facility",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = "Switch building")
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { onExpandChange(false) },
        ) {
            bids.forEach { bid ->
                DropdownMenuItem(
                    text = { Text("${bid.buildingName} (${bid.rooms.size} rooms)") },
                    onClick = {
                        onSelectBid(bid.id)
                        onExpandChange(false)
                    },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Default.AddBusiness, contentDescription = null) },
                text = { Text("New Building Bid") },
                onClick = {
                    onExpandChange(false)
                    onNewBuilding()
                },
            )
            if (hasActiveBid) {
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    text = { Text("Edit Building Profile") },
                    onClick = {
                        onExpandChange(false)
                        onEditBuilding()
                    },
                )
            }
        }
    }
}

@Composable
private fun CompactTabbedWorkspace(
    state: CrewBidUiState,
    ledger: BidLedgerResult,
    onSelectWorkspaceMode: (WorkspaceMode) -> Unit,
    onAddRoom: () -> Unit,
    onEditRoom: (RoomSpec) -> Unit,
    onAdjustRoomFrequency: (String, Int) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onUpdateFinancials: (wage: Double?, burden: Double?, supply: Double?, margin: Double?) -> Unit,
    onAdjustShiftHeadcount: (String, Int) -> Unit,
    onAddShift: (String) -> Unit,
    onGenerateAiScope: (notes: String, bitmap: Bitmap?) -> Unit,
    onApplyAiToCurrentBid: () -> Unit,
    onCreateNewBidFromAi: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            WorkspaceMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = state.workspaceMode == mode,
                    onClick = { onSelectWorkspaceMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = WorkspaceMode.entries.size,
                    ),
                    modifier = Modifier.testTag("mode_tab_${mode.name.lowercase()}"),
                ) {
                    Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when (state.workspaceMode) {
            WorkspaceMode.ROOM_TREE -> RoomTreePane(
                bid = state.activeBid,
                ledger = ledger,
                rates = state.effectiveRates,
                showCompactWaterfall = true,
                onAddRoom = onAddRoom,
                onEditRoom = onEditRoom,
                onAdjustFrequency = onAdjustRoomFrequency,
                onDeleteRoom = onDeleteRoom,
            )
            WorkspaceMode.MARGIN_LEDGER -> MarginLedgerPane(
                bid = state.activeBid,
                ledger = ledger,
                isPro = state.entitlement.isPro,
                onUpdateFinancials = onUpdateFinancials,
                onAdjustShiftHeadcount = onAdjustShiftHeadcount,
                onAddShift = onAddShift,
                onOpenProUpgrade = onOpenSettings,
            )
            WorkspaceMode.AI_SCOPE -> AiWalkthroughPane(
                isPro = state.entitlement.isPro,
                isGenerating = state.isGeneratingAi,
                draftResult = state.aiDraftResult,
                onGenerateScope = onGenerateAiScope,
                onApplyToCurrentBid = onApplyAiToCurrentBid,
                onCreateNewBidFromAi = onCreateNewBidFromAi,
                onOpenProUpgrade = onOpenSettings,
            )
        }
    }
}

@Composable
private fun ExpandedSplitWorkspace(
    state: CrewBidUiState,
    ledger: BidLedgerResult,
    onSelectWorkspaceMode: (WorkspaceMode) -> Unit,
    onAddRoom: () -> Unit,
    onEditRoom: (RoomSpec) -> Unit,
    onAdjustRoomFrequency: (String, Int) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onUpdateFinancials: (wage: Double?, burden: Double?, supply: Double?, margin: Double?) -> Unit,
    onAdjustShiftHeadcount: (String, Int) -> Unit,
    onAddShift: (String) -> Unit,
    onGenerateAiScope: (notes: String, bitmap: Bitmap?) -> Unit,
    onApplyAiToCurrentBid: () -> Unit,
    onCreateNewBidFromAi: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(0.44f)
                .fillMaxHeight(),
        ) {
            RoomTreePane(
                bid = state.activeBid,
                ledger = ledger,
                rates = state.effectiveRates,
                showCompactWaterfall = false,
                onAddRoom = onAddRoom,
                onEditRoom = onEditRoom,
                onAdjustFrequency = onAdjustRoomFrequency,
                onDeleteRoom = onDeleteRoom,
            )
        }
        VerticalDivider(color = MaterialTheme.colorScheme.outline)
        Column(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val rightModes = listOf(WorkspaceMode.MARGIN_LEDGER, WorkspaceMode.AI_SCOPE)
                    rightModes.forEachIndexed { idx, mode ->
                        val active = state.workspaceMode == mode ||
                            (state.workspaceMode == WorkspaceMode.ROOM_TREE && mode == WorkspaceMode.MARGIN_LEDGER)
                        SegmentedButton(
                            selected = active,
                            onClick = { onSelectWorkspaceMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = rightModes.size),
                        ) {
                            Text(mode.label)
                        }
                    }
                }
            }
            if (state.workspaceMode == WorkspaceMode.AI_SCOPE) {
                AiWalkthroughPane(
                    isPro = state.entitlement.isPro,
                    isGenerating = state.isGeneratingAi,
                    draftResult = state.aiDraftResult,
                    onGenerateScope = onGenerateAiScope,
                    onApplyToCurrentBid = onApplyAiToCurrentBid,
                    onCreateNewBidFromAi = onCreateNewBidFromAi,
                    onOpenProUpgrade = onOpenSettings,
                )
            } else {
                MarginLedgerPane(
                    bid = state.activeBid,
                    ledger = ledger,
                    isPro = state.entitlement.isPro,
                    onUpdateFinancials = onUpdateFinancials,
                    onAdjustShiftHeadcount = onAdjustShiftHeadcount,
                    onAddShift = onAddShift,
                    onOpenProUpgrade = onOpenSettings,
                )
            }
        }
    }
}

@Composable
private fun LiveBidStrip(
    ledger: BidLedgerResult,
    isPro: Boolean,
    onInspectLedger: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .clickable(onClick = onInspectLedger)
            .testTag("live_bid_strip"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = if (isPro) "PRO BID LEDGER" else "MONTHLY BID",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = String.format(Locale.US, "$%,.2f/mo", ledger.monthlyContractPrice),
                    style = TabularMetricStyle,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("strip_monthly_price"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("CREW/NIGHT", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = String.format(Locale.US, "%.2f hrs", ledger.crewHoursPerVisitNight),
                        style = TabularCompactStyle,
                        modifier = Modifier.testTag("strip_crew_hours"),
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text("MARGIN", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = String.format(Locale.US, "%.1f%%", ledger.actualMarginPercent),
                        style = TabularCompactStyle,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.testTag("strip_margin_pct"),
                    )
                }
            }
        }
    }
}
