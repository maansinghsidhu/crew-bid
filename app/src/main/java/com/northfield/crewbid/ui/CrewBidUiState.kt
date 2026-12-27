package com.northfield.crewbid.ui

import com.northfield.crewbid.data.ai.WalkthroughScopeResult
import com.northfield.crewbid.data.billing.EntitlementState
import com.northfield.crewbid.data.remote.CloudSyncState
import com.northfield.crewbid.domain.BidLedgerResult
import com.northfield.crewbid.domain.BuildingBid
import com.northfield.crewbid.domain.IssaBidCalculator
import com.northfield.crewbid.domain.IssaProductionRates
import com.northfield.crewbid.domain.PipelineAnalytics

enum class WorkspaceMode(val label: String) {
    ROOM_TREE("Room Tree"),
    MARGIN_LEDGER("Margin Ledger"),
    AI_SCOPE("AI Scope"),
}

enum class AppScreen {
    WORKSPACE,
    SETTINGS_PRO,
}

data class CrewBidUiState(
    val isLoading: Boolean = true,
    val currentScreen: AppScreen = AppScreen.WORKSPACE,
    val workspaceMode: WorkspaceMode = WorkspaceMode.ROOM_TREE,
    val bids: List<BuildingBid> = emptyList(),
    val activeBidId: String? = null,
    val customRates: IssaProductionRates = IssaProductionRates(),
    val useDynamicColor: Boolean = false,
    val entitlement: EntitlementState = EntitlementState(),
    val cloudSync: CloudSyncState = CloudSyncState(),
    val aiDraftResult: WalkthroughScopeResult? = null,
    val isGeneratingAi: Boolean = false,
    val snackbarMessage: String? = null,
) {
    val activeBid: BuildingBid?
        get() = bids.firstOrNull { it.id == activeBidId } ?: bids.firstOrNull()

    val effectiveRates: IssaProductionRates
        get() = if (entitlement.isPro) customRates else IssaProductionRates()

    val activeLedger: BidLedgerResult
        get() = activeBid?.let { IssaBidCalculator.computeBidLedger(it, effectiveRates) }
            ?: IssaBidCalculator.computeBidLedger(
                BuildingBid(id = "empty", buildingName = "No Active Bid"),
                effectiveRates,
            )

    val pipelineAnalytics: PipelineAnalytics
        get() = IssaBidCalculator.computePipelineAnalytics(bids, effectiveRates)
}
