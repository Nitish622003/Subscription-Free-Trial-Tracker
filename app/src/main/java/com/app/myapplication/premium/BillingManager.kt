package com.app.myapplication.premium

import android.app.Activity
import android.content.Context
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Play Billing wrapper for the premium subscription.
 * Product ids (create in Play Console -> Monetize -> Subscriptions):
 *  - monthly base plan on product "premium_monthly"
 *  - yearly base plan on product "premium_yearly"
 * Until products exist / app is on Play, calls fail soft and premium comes from cache.
 */
class BillingManager(context: Context) : PremiumManager {

    private val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _isPremium = MutableStateFlow(false)
    override val isPremium: StateFlow<Boolean> = _isPremium

    override fun canAdd(currentActiveCount: Int): Boolean =
        _isPremium.value || currentActiveCount < FreePremiumManager.FREE_ITEM_LIMIT

    private val _products = MutableStateFlow<List<ProductDetails>>(emptyList())
    val products: StateFlow<List<ProductDetails>> = _products

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    fun clearMessage() { _message.value = null }

    private var onPremiumCache: ((Boolean) -> Unit)? = null
    fun setPremiumCacheListener(listener: (Boolean) -> Unit) { onPremiumCache = listener }

    private val purchasesListener = PurchasesUpdatedListener { result, purchases ->
        scope.launch {
            when (result.responseCode) {
                BillingClient.BillingResponseCode.OK -> {
                    purchases?.forEach { acknowledgeIfNeeded(it) }
                    refreshPurchases()
                    if (!purchases.isNullOrEmpty()) _message.value = "Premium activated. Thank you!"
                }
                BillingClient.BillingResponseCode.USER_CANCELED -> _message.value = "Purchase cancelled."
                else -> _message.value = "Purchase failed (" + result.responseCode + "). Please try again."
            }
            _busy.value = false
        }
    }

    private val client: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesListener)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    fun start(cachedPremium: Boolean) {
        _isPremium.value = cachedPremium
        if (client.isReady) {
            scope.launch { loadProducts(); refreshPurchases() }
            return
        }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    scope.launch { loadProducts(); refreshPurchases() }
                }
            }

            override fun onBillingServiceDisconnected() { /* retry next launch/restore */ }
        })
    }

    private suspend fun loadProducts() {
        val wanted = listOf(PRODUCT_MONTHLY, PRODUCT_YEARLY).map { id ->
            QueryProductDetailsParams.Product.newBuilder().setProductId(id).setProductType(BillingClient.ProductType.SUBS).build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(wanted).build()
        val result: List<ProductDetails> = suspendCancellableCoroutine { cont ->
            client.queryProductDetailsAsync(params) { billingResult, list ->
                val rawList: List<ProductDetails> = list.productDetailsList
                val safe: List<ProductDetails> = if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) rawList else emptyList<ProductDetails>()
                cont.resume(safe)
            }
        }
        if (result.isNotEmpty()) _products.value = result
    }

    suspend fun refreshPurchases() {
        if (!client.isReady) return
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        val result: List<Purchase> = suspendCancellableCoroutine { cont ->
            client.queryPurchasesAsync(params) { billingResult, purchases ->
                val safeP: List<Purchase> = if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) (purchases ?: emptyList<Purchase>()) else emptyList<Purchase>()
                cont.resume(safeP)
            }
        }
        var premium = false
        for (p in result) {
            if (p.purchaseState == Purchase.PurchaseState.PURCHASED && p.products.any { it == PRODUCT_MONTHLY || it == PRODUCT_YEARLY }) {
                premium = true
                acknowledgeIfNeeded(p)
            }
        }
        setPremium(premium)
    }

    fun restore() {
        if (!client.isReady) {
            _message.value = "Billing is not ready yet. Check your connection and try again."
            return
        }
        _busy.value = true
        scope.launch {
            refreshPurchases()
            _busy.value = false
            _message.value = if (_isPremium.value) "Premium restored." else "No active premium subscription found for this account."
        }
    }

    fun launchPurchase(activity: Activity, product: ProductDetails) {
        val offer = product.subscriptionOfferDetails?.firstOrNull() ?: run {
            _message.value = "This plan is not available yet."
            return
        }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(product)
                        .setOfferToken(offer.offerToken)
                        .build()
                )
            )
            .build()
        _busy.value = true
        val result = client.launchBillingFlow(activity, params)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _busy.value = false
            _message.value = "Could not start purchase (" + result.responseCode + ")."
        }
    }

    private suspend fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED && !purchase.isAcknowledged) {
            val params = com.android.billingclient.api.AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            suspendCancellableCoroutine { cont ->
                client.acknowledgePurchase(params) { cont.resume(Unit) }
            }
        }
    }

    private fun setPremium(value: Boolean) {
        _isPremium.value = value
        onPremiumCache?.invoke(value)
    }

    companion object {
        const val PRODUCT_MONTHLY = "premium_monthly"
        const val PRODUCT_YEARLY = "premium_yearly"
    }
}
