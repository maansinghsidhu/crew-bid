package com.northfield.crewbid.ui

import android.app.Activity
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.northfield.crewbid.data.ai.WalkthroughAiService
import com.northfield.crewbid.data.ai.WalkthroughScopeResult
import com.northfield.crewbid.data.billing.EntitlementRepository
import com.northfield.crewbid.data.export.ProposalPdfGenerator
import com.northfield.crewbid.data.local.BidRepository
import com.northfield.crewbid.data.local.UserPreferencesRepository
import com.northfield.crewbid.data.remote.FirebaseTenantSyncRepository
import com.northfield.crewbid.domain.BidStatus
import com.northfield.crewbid.domain.BuildingBid
import com.northfield.crewbid.domain.IssaProductionRates
import com.northfield.crewbid.domain.RoomSpec
import com.northfield.crewbid.domain.ScopeExportCodec
import com.northfield.crewbid.domain.ShiftAssignment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

// Unified workspace ViewModel coordinating bid CRUD, financials, AI walkthroughs, and billing.
@Suppress("TooManyFunctions")
class CrewBidViewModel(
    private val bidRepository: BidRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val aiService: WalkthroughAiService,
    private val syncRepository: FirebaseTenantSyncRepository,
    private val pdfGenerator: ProposalPdfGenerator,
) : ViewModel() {
    private val localNavState = MutableStateFlow(LocalUiControls())

    val uiState: StateFlow<CrewBidUiState> = combine(
        bidRepository.bidsFlow,
        prefsRepository.preferencesFlow,
        entitlementRepository.state,
        syncRepository.state,
        localNavState,
    ) { bids, prefs, entitlement, sync, controls ->
        CrewBidUiState(
            isLoading = false,
            currentScreen = controls.currentScreen,
            workspaceMode = controls.workspaceMode,
            bids = bids,
            activeBidId = prefs.activeBidId ?: bids.firstOrNull()?.id,
            customRates = prefs.customRates,
            useDynamicColor = prefs.useDynamicColor,
            entitlement = entitlement,
            cloudSync = sync,
            aiDraftResult = controls.aiDraftResult,
            isGeneratingAi = controls.isGeneratingAi,
            snackbarMessage = controls.snackbarMessage ?: entitlement.statusMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CrewBidUiState(),
    )

    init {
        viewModelScope.launch {
            bidRepository.ensureSeededIfEmpty()
            entitlementRepository.startConnection()
            syncRepository.refreshAvailability()
        }
    }

    fun navigate(
        screen: AppScreen? = null,
        workspaceMode: WorkspaceMode? = null,
    ) {
        localNavState.update { cur ->
            cur.copy(
                currentScreen = screen ?: cur.currentScreen,
                workspaceMode = workspaceMode ?: cur.workspaceMode,
            )
        }
    }

    fun selectBid(bidId: String) {
        viewModelScope.launch {
            prefsRepository.setActiveBidId(bidId)
        }
    }

    fun saveBuildingBid(
        buildingName: String,
        clientName: String,
        facilityType: String,
        status: BidStatus,
        isNewBid: Boolean,
    ) {
        viewModelScope.launch {
            val cleanName = buildingName.trim().ifBlank { "Commercial Facility" }
            val current = uiState.value.activeBid
            val target = if (isNewBid || current == null) {
                BuildingBid(
                    id = "bid-${UUID.randomUUID().toString().take(8)}",
                    buildingName = cleanName,
                    clientName = clientName.trim(),
                    facilityType = facilityType.trim().ifBlank { "Commercial Office" },
                    status = status,
                )
            } else {
                current.copy(
                    buildingName = cleanName,
                    clientName = clientName.trim(),
                    facilityType = facilityType.trim().ifBlank { "Commercial Office" },
                    status = status,
                )
            }
            bidRepository.saveBid(target)
            prefsRepository.setActiveBidId(target.id)
            showMessage(if (isNewBid) "Created $cleanName" else "Updated $cleanName")
        }
    }

    fun deleteActiveBid() {
        val current = uiState.value.activeBid ?: return
        viewModelScope.launch {
            bidRepository.deleteBid(current.id)
            val remaining = uiState.value.bids.firstOrNull { it.id != current.id }
            prefsRepository.setActiveBidId(remaining?.id)
            showMessage("Removed ${current.buildingName}")
        }
    }

    fun updateFinancials(
        hourlyWage: Double? = null,
        payrollBurdenPercent: Double? = null,
        supplyPercent: Double? = null,
        targetGrossMarginPercent: Double? = null,
    ) {
        val current = uiState.value.activeBid ?: return
        val updated = current.copy(
            hourlyWage = (hourlyWage ?: current.hourlyWage).coerceIn(8.0, 95.0),
            payrollBurdenPercent = (payrollBurdenPercent ?: current.payrollBurdenPercent).coerceIn(0.0, 60.0),
            supplyPercent = (supplyPercent ?: current.supplyPercent).coerceIn(0.0, 35.0),
            targetGrossMarginPercent = (targetGrossMarginPercent ?: current.targetGrossMarginPercent)
                .coerceIn(5.0, 75.0),
        )
        viewModelScope.launch {
            bidRepository.saveBid(updated)
        }
    }

    fun saveRoom(room: RoomSpec) {
        val current = uiState.value.activeBid ?: return
        val existingIdx = current.rooms.indexOfFirst { it.id == room.id }
        val updatedRooms = if (existingIdx >= 0) {
            current.rooms.toMutableList().apply { set(existingIdx, room) }
        } else {
            current.rooms + room.copy(bidId = current.id, sortOrder = current.rooms.size)
        }
        viewModelScope.launch {
            bidRepository.saveBid(current.copy(rooms = updatedRooms))
            showMessage("Saved ${room.name}")
        }
    }

    fun adjustRoomFrequency(
        roomId: String,
        delta: Int,
    ) {
        val current = uiState.value.activeBid ?: return
        val updatedRooms = current.rooms.map { room ->
            if (room.id == roomId) {
                room.copy(frequencyPerWeek = (room.frequencyPerWeek + delta).coerceIn(1, 7))
            } else {
                room
            }
        }
        viewModelScope.launch {
            bidRepository.saveBid(current.copy(rooms = updatedRooms))
        }
    }

    fun deleteRoom(roomId: String) {
        val current = uiState.value.activeBid ?: return
        val updatedRooms = current.rooms.filterNot { it.id == roomId }
        viewModelScope.launch {
            bidRepository.saveBid(current.copy(rooms = updatedRooms))
            showMessage("Deleted room")
        }
    }

    fun adjustShiftHeadcount(
        shiftId: String,
        delta: Int,
    ) {
        val current = uiState.value.activeBid ?: return
        val updatedShifts = current.shifts.map { shift ->
            if (shift.id == shiftId) {
                shift.copy(headcount = (shift.headcount + delta).coerceIn(1, 40))
            } else {
                shift
            }
        }
        viewModelScope.launch {
            bidRepository.saveBid(current.copy(shifts = updatedShifts))
        }
    }

    fun addShift(label: String) {
        val current = uiState.value.activeBid ?: return
        val newShift = ShiftAssignment(
            id = "shift-${UUID.randomUUID().toString().take(6)}",
            label = label.trim().ifBlank { "Day Porter" },
            headcount = 1,
        )
        viewModelScope.launch {
            bidRepository.saveBid(current.copy(shifts = current.shifts + newShift))
        }
    }

    fun generateAiScope(
        notes: String,
        photoBitmap: Bitmap?,
    ) {
        val bidId = uiState.value.activeBid?.id ?: "bid-walkthrough"
        localNavState.update { it.copy(isGeneratingAi = true) }
        viewModelScope.launch {
            val result = aiService.generateRoomScope(notes, photoBitmap, bidId)
            localNavState.update {
                it.copy(
                    isGeneratingAi = false,
                    aiDraftResult = result,
                    snackbarMessage = "Generated ${result.rooms.size} room scopes.",
                )
            }
        }
    }

    fun applyAiRoomsToActiveBid(createNewBuilding: Boolean) {
        val draft = uiState.value.aiDraftResult ?: return
        viewModelScope.launch {
            if (createNewBuilding || uiState.value.activeBid == null) {
                val newId = "bid-${UUID.randomUUID().toString().take(8)}"
                val newBid = BuildingBid(
                    id = newId,
                    buildingName = draft.buildingName,
                    facilityType = draft.facilityType,
                    rooms = draft.rooms.map { it.copy(bidId = newId) },
                    notes = draft.summary,
                )
                bidRepository.saveBid(newBid)
                prefsRepository.setActiveBidId(newId)
            } else {
                val current = uiState.value.activeBid ?: return@launch
                val merged = current.rooms + draft.rooms.mapIndexed { idx, room ->
                    room.copy(bidId = current.id, sortOrder = current.rooms.size + idx)
                }
                bidRepository.saveBid(current.copy(rooms = merged))
            }
            localNavState.update {
                it.copy(
                    workspaceMode = WorkspaceMode.ROOM_TREE,
                    snackbarMessage = "Imported ${draft.rooms.size} rooms into walkthrough.",
                )
            }
        }
    }

    fun saveCustomRates(rates: IssaProductionRates) {
        viewModelScope.launch {
            prefsRepository.saveCustomRates(rates)
            bidRepository.refreshWidgetMetrics(rates)
            showMessage("Saved custom ISSA 612 production rates")
        }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setUseDynamicColor(enabled)
        }
    }

    fun setDebugProPreview(enabled: Boolean) {
        viewModelScope.launch {
            entitlementRepository.setDebugProPreview(enabled)
        }
    }

    fun triggerBilling(
        activity: Activity,
        productId: String?,
    ) {
        if (productId == null) {
            entitlementRepository.restorePurchases()
        } else {
            entitlementRepository.launchPurchase(activity, productId)
        }
    }

    fun handleCloudSyncAction(
        activity: Activity?,
        signOut: Boolean = false,
        syncNow: Boolean = false,
    ) {
        viewModelScope.launch {
            when {
                signOut -> syncRepository.signOut()
                syncNow -> {
                    val result = syncRepository.syncBidsAndRates(
                        uiState.value.bids,
                        uiState.value.effectiveRates,
                    )
                    result.onSuccess { merged ->
                        bidRepository.importBids(merged)
                        showMessage("Cloud sync completed (${merged.size} bids)")
                    }.onFailure { err ->
                        showMessage(err.localizedMessage ?: "Cloud sync unavailable")
                    }
                }
                activity != null -> syncRepository.signInWithGoogle(activity)
            }
        }
    }

    fun buildCsvOrTextExport(asCsv: Boolean): String {
        val state = uiState.value
        val bid = state.activeBid ?: return ""
        return if (asCsv) {
            ScopeExportCodec.exportBidToCsv(bid, state.activeLedger, state.effectiveRates)
        } else {
            ScopeExportCodec.exportBidToPlainText(bid, state.activeLedger, state.effectiveRates)
        }
    }

    fun exportBackupJson(): String = ScopeExportCodec.exportBidsToJson(uiState.value.bids)

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            ScopeExportCodec.importBidsFromJson(rawJson)
                .onSuccess { imported ->
                    bidRepository.importBids(imported)
                    imported.firstOrNull()?.let { prefsRepository.setActiveBidId(it.id) }
                    showMessage("Imported ${imported.size} building bids")
                }
                .onFailure { err ->
                    showMessage("Import rejected: ${err.localizedMessage ?: "Invalid JSON"}")
                }
        }
    }

    suspend fun generateProposalPdf(): File? {
        val state = uiState.value
        val bid = state.activeBid ?: return null
        return pdfGenerator.generateProposalPdf(bid, state.activeLedger, state.effectiveRates)
    }

    fun showMessage(message: String?) {
        localNavState.update { it.copy(snackbarMessage = message) }
    }

    private data class LocalUiControls(
        val currentScreen: AppScreen = AppScreen.WORKSPACE,
        val workspaceMode: WorkspaceMode = WorkspaceMode.ROOM_TREE,
        val aiDraftResult: WalkthroughScopeResult? = null,
        val isGeneratingAi: Boolean = false,
        val snackbarMessage: String? = null,
    )
}
