package com.northfield.crewbid.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.northfield.crewbid.data.billing.AppTier
import com.northfield.crewbid.data.billing.PlayBillingEntitlementRepository
import com.northfield.crewbid.data.local.UserPreferencesRepository
import com.northfield.crewbid.data.remote.CloudSyncAvailability
import com.northfield.crewbid.data.remote.FirebaseTenantSyncRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BillingAndSyncResilienceTest {
    @Test
    fun entitlementRepository_defaultsFreeAndSupportsDebugPreviewSwitch() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val prefs = UserPreferencesRepository(context)
            val repo = PlayBillingEntitlementRepository(context, prefs)

            assertEquals(AppTier.FREE, repo.state.value.tier)
            assertFalse(repo.state.value.isPro)

            repo.setDebugProPreview(true)
            assertEquals(AppTier.PRO, repo.state.value.tier)
            assertTrue(repo.state.value.isPro)

            repo.setDebugProPreview(false)
            assertEquals(AppTier.FREE, repo.state.value.tier)
        }

    @Test
    fun firebaseSyncRepository_degradesGracefullyWhenUnprovisioned() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val prefs = UserPreferencesRepository(context)
            val syncRepo = FirebaseTenantSyncRepository(context, prefs)
            syncRepo.refreshAvailability()

            assertEquals(CloudSyncAvailability.UNPROVISIONED_OFFLINE, syncRepo.state.value.availability)
            val result = syncRepo.syncBidsAndRates(emptyList(), com.northfield.crewbid.domain.IssaProductionRates())
            assertTrue(result.isFailure)
        }
}
