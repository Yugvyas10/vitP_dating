package com.example.vit_dating.core.billing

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
import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.core.config.AppConfig
import com.example.vit_dating.core.security.SafeLogger
import com.example.vit_dating.domain.model.SubscriptionPlan
import com.example.vit_dating.domain.repository.BillingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class BillingClientState(
    val isAvailable: Boolean = false,
    val isLoadingPlans: Boolean = false,
    val plans: List<SubscriptionPlan> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * Google Play Billing v9 wrapper.
 * Security invariant: purchases are acknowledged ONLY after the server-side
 * `verify-play-purchase` Edge Function verifies the token and persists `entitlements`.
 */
class PlayBillingManager(
    context: Context,
    private val appConfig: AppConfig,
    private val billingRepository: BillingRepository,
    private val scope: CoroutineScope
) : PurchasesUpdatedListener {

    private val _state = MutableStateFlow(BillingClientState())
    val state: StateFlow<BillingClientState> = _state.asStateFlow()

    private val cachedProductDetails = mutableMapOf<String, ProductDetails>()

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .enableAutoServiceReconnection()
        .build()

    private val configuredProductIds: List<String>
        get() = listOf(appConfig.playMonthlyProductId, appConfig.playSemesterProductId)
            .filter { it.isNotBlank() }

    fun connectAndLoadPlans() {
        if (!appConfig.isBillingConfigured || configuredProductIds.isEmpty()) {
            _state.value = BillingClientState(
                isAvailable = false,
                statusMessage = "Play Store subscription product IDs are not configured in this build."
            )
            return
        }
        if (billingClient.isReady) {
            scope.launch { queryPlans() }
            return
        }

        _state.value = _state.value.copy(isLoadingPlans = true, errorMessage = null)
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _state.value = _state.value.copy(isAvailable = true)
                    scope.launch {
                        queryPlans()
                        restorePurchases()
                    }
                } else {
                    _state.value = _state.value.copy(
                        isAvailable = false,
                        isLoadingPlans = false,
                        errorMessage = "Google Play Billing is unavailable right now."
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                SafeLogger.d(TAG, "Billing service disconnected; auto-reconnection enabled.")
            }
        })
    }

    private suspend fun queryPlans() {
        val products = configuredProductIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        val details = suspendCancellableCoroutine<List<ProductDetails>> { cont ->
            billingClient.queryProductDetailsAsync(params) { result, queryResult ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    cont.resume(queryResult.productDetailsList)
                } else {
                    cont.resume(emptyList())
                }
            }
        }

        cachedProductDetails.clear()
        val mapped = details.mapNotNull { product ->
            cachedProductDetails[product.productId] = product
            val offer = product.subscriptionOfferDetails?.firstOrNull() ?: return@mapNotNull null
            val pricing = offer.pricingPhases.pricingPhaseList.lastOrNull() ?: return@mapNotNull null
            val isSemester = product.productId == appConfig.playSemesterProductId
            SubscriptionPlan(
                productId = product.productId,
                offerToken = offer.offerToken,
                title = product.name,
                periodLabel = if (isSemester) "Per semester" else "Per month",
                formattedPrice = pricing.formattedPrice,
                badge = if (isSemester) "Best value" else null
            )
        }
        _state.value = _state.value.copy(
            isLoadingPlans = false,
            plans = mapped,
            statusMessage = if (mapped.isEmpty()) "No active subscription offers returned by Play Store." else null
        )
    }

    fun launchPurchase(activity: Activity, plan: SubscriptionPlan): AppResult<Unit> {
        val details = cachedProductDetails[plan.productId]
            ?: return AppResult.Failure(UiError.Validation("Selected plan is no longer available."))

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(plan.offerToken)
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        return if (result.responseCode == BillingClient.BillingResponseCode.OK) {
            AppResult.Success(Unit)
        } else {
            AppResult.Failure(UiError.Server("Could not open Google Play checkout."))
        }
    }

    suspend fun restorePurchases() {
        if (!billingClient.isReady) {
            _state.value = _state.value.copy(
                errorMessage = "Google Play Billing is not connected."
            )
            return
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        val purchases = suspendCancellableCoroutine<List<Purchase>> { cont ->
            billingClient.queryPurchasesAsync(params) { result, list ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    cont.resume(list)
                } else {
                    cont.resume(emptyList())
                }
            }
        }
        if (purchases.isEmpty()) {
            _state.value = _state.value.copy(statusMessage = "No active Play Store subscriptions found.")
            return
        }
        purchases.forEach(::handlePurchase)
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach(::handlePurchase)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.value = _state.value.copy(statusMessage = "Purchase cancelled.")
            }
            else -> {
                _state.value = _state.value.copy(errorMessage = "Google Play purchase failed. Please try again.")
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) {
            _state.value = _state.value.copy(statusMessage = "Purchase is pending confirmation.")
            return
        }
        val productId = purchase.products.firstOrNull() ?: return
        val token = purchase.purchaseToken

        scope.launch {
            when (val verification = billingRepository.verifyAndPersistPurchase(productId, token)) {
                is AppResult.Success -> {
                    if (verification.data.shouldAcknowledge && !purchase.isAcknowledged) {
                        acknowledgePurchase(token)
                    }
                    _state.value = _state.value.copy(
                        statusMessage = if (verification.data.entitlement.isVitPlusActive) {
                            "VIT+ activated and verified."
                        } else {
                            "Subscription checked."
                        },
                        errorMessage = null
                    )
                }
                is AppResult.Failure -> {
                    _state.value = _state.value.copy(errorMessage = verification.error.message)
                }
            }
        }
    }

    private fun acknowledgePurchase(purchaseToken: String) {
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params) { result ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                SafeLogger.w(TAG, "Failed to acknowledge purchase: code=${result.responseCode}")
            }
        }
    }

    fun endConnection() {
        runCatching { billingClient.endConnection() }
    }

    private companion object {
        const val TAG = "PlayBillingManager"
    }
}
