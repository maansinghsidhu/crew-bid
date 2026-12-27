package com.northfield.crewbid

import android.app.Application
import android.content.Context
import com.northfield.crewbid.data.ai.WalkthroughAiService
import com.northfield.crewbid.data.billing.EntitlementRepository
import com.northfield.crewbid.data.billing.PlayBillingEntitlementRepository
import com.northfield.crewbid.data.export.ProposalPdfGenerator
import com.northfield.crewbid.data.local.BidRepository
import com.northfield.crewbid.data.local.CrewBidDatabase
import com.northfield.crewbid.data.local.UserPreferencesRepository
import com.northfield.crewbid.data.remote.FirebaseTenantSyncRepository

class AppContainer(context: Context) {
    val database: CrewBidDatabase = CrewBidDatabase.getInstance(context)
    val prefsRepository: UserPreferencesRepository = UserPreferencesRepository(context)
    val bidRepository: BidRepository = BidRepository(
        context = context,
        dao = database.crewBidDao(),
        prefsRepo = prefsRepository,
    )
    val entitlementRepository: EntitlementRepository = PlayBillingEntitlementRepository(
        context = context,
        prefsRepo = prefsRepository,
    )
    val aiService: WalkthroughAiService = WalkthroughAiService(context)
    val syncRepository: FirebaseTenantSyncRepository = FirebaseTenantSyncRepository(
        context = context,
        prefsRepo = prefsRepository,
    )
    val pdfGenerator: ProposalPdfGenerator = ProposalPdfGenerator(context)
}

class CrewBidApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
