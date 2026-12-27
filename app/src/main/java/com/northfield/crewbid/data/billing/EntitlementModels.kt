package com.northfield.crewbid.data.billing

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class AppTier {
    FREE,
    PRO,
}

enum class ProPlanType {
    MONTHLY,
    YEARLY,
    LIFETIME,
}

data class BillingProductUi(
    val productId: String,
    val title: String,
    val subtitle: String,
    val formattedPrice: String,
    val planType: ProPlanType,
    val badgeText: String? = null,
)

data class EntitlementState(
    val tier: AppTier = AppTier.FREE,
    val activeProductId: String? = null,
    val isBillingConnected: Boolean = false,
    val isPurchasePending: Boolean = false,
    val isDebugPreviewEnabled: Boolean = false,
    val products: List<BillingProductUi> = defaultProducts(),
    val statusMessage: String? = null,
) {
    val isPro: Boolean get() = tier == AppTier.PRO

    companion object {
        const val PRODUCT_MONTHLY = "crewbid_pro_monthly"
        const val PRODUCT_YEARLY = "crewbid_pro_yearly"
        const val PRODUCT_LIFETIME = "crewbid_pro_lifetime"

        fun defaultProducts(): List<BillingProductUi> =
            listOf(
                BillingProductUi(
                    productId = PRODUCT_YEARLY,
                    title = "CrewBid Pro Annual",
                    subtitle = "AI Walkthroughs, Branded PDF Proposals & Team Sync",
                    formattedPrice = "$39.99 / yr",
                    planType = ProPlanType.YEARLY,
                    badgeText = "BEST VALUE",
                ),
                BillingProductUi(
                    productId = PRODUCT_MONTHLY,
                    title = "CrewBid Pro Monthly",
                    subtitle = "Flexible monthly estimator unlock",
                    formattedPrice = "$5.99 / mo",
                    planType = ProPlanType.MONTHLY,
                ),
                BillingProductUi(
                    productId = PRODUCT_LIFETIME,
                    title = "CrewBid Pro Lifetime",
                    subtitle = "One-time purchase — own Pro forever",
                    formattedPrice = "$69.99 once",
                    planType = ProPlanType.LIFETIME,
                ),
            )
    }
}

interface EntitlementRepository {
    val state: StateFlow<EntitlementState>

    fun startConnection()

    fun refreshPurchases()

    fun restorePurchases()

    fun launchPurchase(
        activity: Activity,
        productId: String,
    )

    suspend fun setDebugProPreview(enabled: Boolean)
}
