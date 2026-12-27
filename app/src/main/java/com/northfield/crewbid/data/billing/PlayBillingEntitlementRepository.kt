package com.northfield.crewbid.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.northfield.crewbid.BuildConfig
import com.northfield.crewbid.data.local.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// BillingClient requires listener + connection + query + purchase + acknowledge lifecycle methods.
@Suppress("TooManyFunctions")
class PlayBillingEntitlementRepository(
    context: Context,
    private val prefsRepo: UserPreferencesRepository,
) : EntitlementRepository,
    PurchasesUpdatedListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(EntitlementState())
    override val state: StateFlow<EntitlementState> = _state.asStateFlow()

    private val cachedProductDetails = mutableMapOf<String, ProductDetails>()
    private var liveStoreProductId: String? = null
    private var isPendingFromStore: Boolean = false
    private var isDebugPreview: Boolean = false

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enableAutoServiceReconnection()
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build(),
        )
        .build()

    init {
        scope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                val allowPreview = BuildConfig.DEBUG && prefs.debugProPreview
                isDebugPreview = allowPreview
                recomputeTier(statusMessage = _state.value.statusMessage)
            }
        }
    }

    override fun startConnection() {
        if (billingClient.isReady) {
            queryCatalogAndPurchases()
            return
        }
        runCatching {
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        val connected = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                        _state.update { it.copy(isBillingConnected = connected) }
                        if (connected) {
                            queryCatalogAndPurchases()
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        _state.update { it.copy(isBillingConnected = false) }
                    }
                },
            )
        }
    }

    override fun refreshPurchases() {
        if (!billingClient.isReady) {
            startConnection()
            return
        }
        queryActivePurchases(showFeedback = false)
    }

    override fun restorePurchases() {
        if (!billingClient.isReady) {
            _state.update {
                it.copy(statusMessage = "Play Store billing unavailable offline. Trying connection...")
            }
            startConnection()
            return
        }
        queryActivePurchases(showFeedback = true)
    }

    override fun launchPurchase(
        activity: Activity,
        productId: String,
    ) {
        val details = cachedProductDetails[productId]
        if (!billingClient.isReady || details == null) {
            _state.update {
                it.copy(
                    statusMessage = "Google Play product catalog is still loading or unavailable on this device.",
                )
            }
            startConnection()
            return
        }
        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (details.productType == BillingClient.ProductType.SUBS) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken != null) {
                productParamsBuilder.setOfferToken(offerToken)
            }
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()
        billingClient.launchBillingFlow(activity, flowParams)
    }

    override suspend fun setDebugProPreview(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        isDebugPreview = enabled
        recomputeTier(
            statusMessage = if (enabled) {
                "Debug Pro Preview active (local QA mode)."
            } else {
                "Switched to Free Tier."
            },
        )
        runCatching { prefsRepo.setDebugProPreview(enabled) }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?,
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                handlePurchaseList(purchases.orEmpty(), showFeedback = true)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update { it.copy(statusMessage = "Purchase canceled.") }
            }
            else -> {
                _state.update {
                    it.copy(statusMessage = "Billing notice: ${billingResult.debugMessage.ifBlank { "Try again" }}")
                }
            }
        }
    }

    private fun queryCatalogAndPurchases() {
        queryProducts(
            ids = listOf(EntitlementState.PRODUCT_MONTHLY, EntitlementState.PRODUCT_YEARLY),
            productType = BillingClient.ProductType.SUBS,
        )
        queryProducts(
            ids = listOf(EntitlementState.PRODUCT_LIFETIME),
            productType = BillingClient.ProductType.INAPP,
        )
        queryActivePurchases(showFeedback = false)
    }

    private fun queryProducts(
        ids: List<String>,
        productType: String,
    ) {
        val products = ids.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(productType)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        billingClient.queryProductDetailsAsync(params) { billingResult, result ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                result.productDetailsList.forEach { details ->
                    cachedProductDetails[details.productId] = details
                }
                syncUiCatalogFromCache()
            }
        }
    }

    private fun queryActivePurchases(showFeedback: Boolean) {
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val inAppParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        val collected = mutableListOf<Purchase>()
        billingClient.queryPurchasesAsync(subsParams) { subsResult, subsPurchases ->
            if (subsResult.responseCode == BillingClient.BillingResponseCode.OK) {
                collected += subsPurchases
            }
            billingClient.queryPurchasesAsync(inAppParams) { inAppResult, inAppPurchases ->
                if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    collected += inAppPurchases
                }
                handlePurchaseList(collected, showFeedback)
            }
        }
    }

    private fun handlePurchaseList(
        purchases: List<Purchase>,
        showFeedback: Boolean,
    ) {
        val validIds = setOf(
            EntitlementState.PRODUCT_MONTHLY,
            EntitlementState.PRODUCT_YEARLY,
            EntitlementState.PRODUCT_LIFETIME,
        )
        var purchasedId: String? = null
        var pendingFound = false

        for (purchase in purchases) {
            val matchingProduct = purchase.products.firstOrNull { it in validIds } ?: continue
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    purchasedId = matchingProduct
                    if (!purchase.isAcknowledged) {
                        val ackParams = AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()
                        billingClient.acknowledgePurchase(ackParams) { }
                    }
                }
                Purchase.PurchaseState.PENDING -> {
                    pendingFound = true
                }
                else -> Unit
            }
        }

        liveStoreProductId = purchasedId
        isPendingFromStore = pendingFound && purchasedId == null

        val message = when {
            purchasedId != null && showFeedback -> "CrewBid Pro active via Google Play."
            isPendingFromStore -> "Purchase is pending payment confirmation. Pro unlocks once settled."
            showFeedback -> "No active Play purchases found for this account."
            else -> null
        }
        recomputeTier(statusMessage = message)
    }

    private fun syncUiCatalogFromCache() {
        val updated = EntitlementState.defaultProducts().map { fallback ->
            val live = cachedProductDetails[fallback.productId] ?: return@map fallback
            val price = when (live.productType) {
                BillingClient.ProductType.SUBS ->
                    live.subscriptionOfferDetails?.firstOrNull()
                        ?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
                else -> live.oneTimePurchaseOfferDetails?.formattedPrice
            }
            if (price.isNullOrBlank()) fallback else fallback.copy(formattedPrice = price)
        }
        _state.update { it.copy(products = updated) }
    }

    private fun recomputeTier(statusMessage: String?) {
        val effectivePro = liveStoreProductId != null || isDebugPreview
        _state.update {
            it.copy(
                tier = if (effectivePro) AppTier.PRO else AppTier.FREE,
                activeProductId = liveStoreProductId ?: if (isDebugPreview) "debug_preview" else null,
                isPurchasePending = isPendingFromStore,
                isDebugPreviewEnabled = isDebugPreview,
                statusMessage = statusMessage ?: it.statusMessage,
            )
        }
    }
}
