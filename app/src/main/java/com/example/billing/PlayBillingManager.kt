package com.example.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlayBillingState(
    val isConnected: Boolean = false,
    val isProSubscribed: Boolean = false,
    val annualPriceLabel: String? = null,
    val monthlyPriceLabel: String? = null,
    val productsLoaded: Boolean = false,
    val statusMessage: String? = null,
    val isBusy: Boolean = false
)

class PlayBillingManager(
    context: Context,
    private val onProEntitlementChanged: (Boolean) -> Unit = {}
) : PurchasesUpdatedListener {

    private val _state = MutableStateFlow(PlayBillingState())
    val state: StateFlow<PlayBillingState> = _state.asStateFlow()

    private var annualProduct: ProductDetails? = null
    private var monthlyProduct: ProductDetails? = null

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            querySubscriptionProducts()
            restorePurchases(silent = true)
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingResponseCode.OK) {
                    _state.value = _state.value.copy(
                        isConnected = true,
                        statusMessage = null
                    )
                    querySubscriptionProducts()
                    restorePurchases(silent = true)
                } else {
                    _state.value = _state.value.copy(
                        isConnected = false,
                        productsLoaded = false,
                        statusMessage = "Google Play Billing unavailable here — Preview Mode is active for testing."
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                _state.value = _state.value.copy(isConnected = false)
            }
        })
    }

    private fun querySubscriptionProducts() {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_ANNUAL)
                .setProductType(ProductType.SUBS)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_MONTHLY)
                .setProductType(ProductType.SUBS)
                .build()
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode == BillingResponseCode.OK) {
                val list = queryProductDetailsResult.productDetailsList
                annualProduct = list.firstOrNull { it.productId == PRODUCT_ANNUAL }
                monthlyProduct = list.firstOrNull { it.productId == PRODUCT_MONTHLY }
                val annualPrice = annualProduct?.firstRecurringPrice()
                val monthlyPrice = monthlyProduct?.firstRecurringPrice()
                val loaded = annualProduct != null || monthlyProduct != null
                _state.value = _state.value.copy(
                    annualPriceLabel = annualPrice,
                    monthlyPriceLabel = monthlyPrice,
                    productsLoaded = loaded,
                    statusMessage = if (loaded) {
                        null
                    } else {
                        "Connect SKUs '$PRODUCT_ANNUAL' & '$PRODUCT_MONTHLY' in Play Console to enable live checkout."
                    }
                )
            } else {
                _state.value = _state.value.copy(
                    productsLoaded = false,
                    statusMessage = "Play Store catalog not ready yet (${billingResult.debugMessage.ifBlank { "error ${billingResult.responseCode}" }})."
                )
            }
        }
    }

    fun launchPurchase(activity: Activity, annual: Boolean): Boolean {
        val product = if (annual) annualProduct else monthlyProduct
        val offerToken = product?.subscriptionOfferDetails?.firstOrNull()?.offerToken
        if (!billingClient.isReady || product == null || offerToken.isNullOrBlank()) {
            _state.value = _state.value.copy(
                statusMessage = "Live Play subscription isn't configured in Play Console yet. Use Preview Mode below to test Pro features."
            )
            return false
        }

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(product)
            .setOfferToken(offerToken)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingResponseCode.OK) {
            _state.value = _state.value.copy(
                statusMessage = "Couldn't launch Google Play checkout (${result.debugMessage.ifBlank { "code ${result.responseCode}" }})."
            )
            return false
        }
        return true
    }

    fun restorePurchases(silent: Boolean = false) {
        if (!billingClient.isReady) {
            if (!silent) {
                _state.value = _state.value.copy(
                    statusMessage = "Google Play Billing is not connected on this device."
                )
            }
            return
        }
        _state.value = _state.value.copy(isBusy = !silent)
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(ProductType.SUBS)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            _state.value = _state.value.copy(isBusy = false)
            if (billingResult.responseCode == BillingResponseCode.OK) {
                val activeSubs = purchases.filter { p ->
                    p.purchaseState == Purchase.PurchaseState.PURCHASED &&
                        p.products.any { it == PRODUCT_ANNUAL || it == PRODUCT_MONTHLY }
                }
                activeSubs.forEach { acknowledgeIfNeeded(it) }
                val hasActive = activeSubs.isNotEmpty()
                _state.value = _state.value.copy(
                    isProSubscribed = hasActive,
                    statusMessage = when {
                        hasActive -> "Active QuickBill Pro subscription restored from Google Play."
                        !silent -> "No active Google Play subscription found for this account."
                        else -> _state.value.statusMessage
                    }
                )
                onProEntitlementChanged(hasActive)
            } else if (!silent) {
                _state.value = _state.value.copy(
                    statusMessage = "Restore failed (${billingResult.debugMessage.ifBlank { "code ${billingResult.responseCode}" }})."
                )
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        when (billingResult.responseCode) {
            BillingResponseCode.OK -> {
                val active = purchases.orEmpty().filter {
                    it.purchaseState == Purchase.PurchaseState.PURCHASED &&
                        it.products.any { id -> id == PRODUCT_ANNUAL || id == PRODUCT_MONTHLY }
                }
                active.forEach { acknowledgeIfNeeded(it) }
                if (active.isNotEmpty()) {
                    _state.value = _state.value.copy(
                        isProSubscribed = true,
                        statusMessage = "Welcome to QuickBill Pro!"
                    )
                    onProEntitlementChanged(true)
                } else {
                    val hasPending = purchases.orEmpty().any { it.purchaseState == Purchase.PurchaseState.PENDING }
                    if (hasPending) {
                        _state.value = _state.value.copy(
                            statusMessage = "Payment pending in Google Play — Pro unlocks automatically once cleared."
                        )
                    }
                }
            }
            BillingResponseCode.USER_CANCELED -> {
                _state.value = _state.value.copy(statusMessage = "Checkout canceled.")
            }
            else -> {
                _state.value = _state.value.copy(
                    statusMessage = "Google Play Billing message: ${billingResult.debugMessage.ifBlank { "code ${billingResult.responseCode}" }}"
                )
            }
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params) { }
    }

    fun endConnection() {
        runCatching { billingClient.endConnection() }
    }

    private fun ProductDetails.firstRecurringPrice(): String? {
        return subscriptionOfferDetails
            ?.firstOrNull()
            ?.pricingPhases
            ?.pricingPhaseList
            ?.lastOrNull()
            ?.formattedPrice
    }

    companion object {
        const val PRODUCT_ANNUAL = "quickbill_pro_annual"
        const val PRODUCT_MONTHLY = "quickbill_pro_monthly"
    }
}
