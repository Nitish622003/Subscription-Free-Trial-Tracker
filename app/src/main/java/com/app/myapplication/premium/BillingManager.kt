package com.app.myapplication.premium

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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Connection lifecycle exposed so the paywall can render disconnected / preparing states. */
enum class BillingConnection { DISCONNECTED, CONNECTING, READY }

/** Resource-mappable billing outcomes; UI code resolves these to localized text. */
sealed interface BillingEvent {
    data object PurchaseActivated : BillingEvent
    data object PurchaseCancelled : BillingEvent
    data class PurchaseFailed(val code: Int) : BillingEvent
    data object RestoreSuccess : BillingEvent
    data object RestoreNone : BillingEvent
    data object RestoreFailed : BillingEvent
    data object NotReady : BillingEvent
    data object PlanUnavailable : BillingEvent
    data class LaunchFailed(val code: Int) : BillingEvent
    data object Disconnected : BillingEvent
}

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

    private val _connection = MutableStateFlow(BillingConnection.DISCONNECTED)
    val connection: StateFlow<BillingConnection> = _connection

    private val _event = MutableStateFlow<BillingEvent?>(null)
    val event: StateFlow<BillingEvent?> = _event
    fun clearEvent() { _event.value = null }

    private var onPremiumCache: ((Boolean) -> Unit)? = null
    fun setPremiumCacheListener(listener: (Boolean) -> Unit) { onPremiumCache = listener }

    /** Guards against duplicate connection/listener registration when start() is called repeatedly. */
    private var started = false

    private val purchasesListener = PurchasesUpdatedListener { result, purchases ->
        scope.launch {
            try {
                when (result.responseCode) {
                    BillingClient.BillingResponseCode.OK -> {
                        purchases?.forEach { acknowledgeIfNeeded(it) }
                        refreshPurchasesSafe()
                        if (!purchases.isNullOrEmpty()) _event.value = BillingEvent.PurchaseActivated
                    }
                    BillingClient.BillingResponseCode.USER_CANCELED -> _event.value = BillingEvent.PurchaseCancelled
                    else -> _event.value = BillingEvent.PurchaseFailed(result.responseCode)
                }
            } catch (_: Exception) {
                _event.value = BillingEvent.PurchaseFailed(result.responseCode)
            } finally {
                _busy.value = false
            }
        }
    }

    private val client: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesListener)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    private val stateListener = object : BillingClientStateListener {
        override fun onBillingSetupFinished(result: BillingResult) {
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                _connection.value = BillingConnection.READY
                scope.launch {
                    try {
                        loadProducts()
                        refreshPurchasesSafe()
                    } finally {
                        _busy.value = false
                    }
                }
            } else {
                _connection.value = BillingConnection.DISCONNECTED
                _busy.value = false
            }
        }

        override fun onBillingServiceDisconnected() {
            _connection.value = BillingConnection.DISCONNECTED
            _busy.value = false
            _event.value = BillingEvent.Disconnected
        }
    }

    /** Idempotent: cached premium is applied immediately; connection is started at most once until reconnect(). */
    fun start(cachedPremium: Boolean) {
        _isPremium.value = cachedPremium
        if (started) {
            if (client.isReady) {
                _connection.value = BillingConnection.READY
                scope.launch { try { loadProducts(); refreshPurchasesSafe() } finally { _busy.value = false } }
            }
            return
        }
        started = true
        connect()
    }

    /** Explicit retry after a transient disconnect. */
    fun reconnect() {
        if (client.isReady) {
            _connection.value = BillingConnection.READY
            scope.launch { try { loadProducts(); refreshPurchasesSafe() } finally { _busy.value = false } }
            return
        }
        started = true
        connect()
    }

    private fun connect() {
        if (client.isReady) {
            _connection.value = BillingConnection.READY
            scope.launch { try { loadProducts(); refreshPurchasesSafe() } finally { _busy.value = false } }
            return
        }
        _connection.value = BillingConnection.CONNECTING
        runCatching { client.startConnection(stateListener) }.onFailure {
            _connection.value = BillingConnection.DISCONNECTED
            _busy.value = false
        }
    }

    private suspend fun loadProducts() {
        val wanted = listOf(PRODUCT_MONTHLY, PRODUCT_YEARLY).map { id ->
            QueryProductDetailsParams.Product.newBuilder().setProductId(id).setProductType(BillingClient.ProductType.SUBS).build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(wanted).build()
        val result: List<ProductDetails> = suspendCancellableCoroutine { cont ->
            runCatching {
                client.queryProductDetailsAsync(params) { billingResult, productDetailsResult ->
                    val rawList: List<ProductDetails> = productDetailsResult.productDetailsList
                    val safe: List<ProductDetails> =
                        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) rawList else emptyList()
                    if (cont.isActive) cont.resume(safe)
                }
            }.onFailure { if (cont.isActive) cont.resume(emptyList()) }
        }
        if (result.isNotEmpty()) _products.value = result
    }

    /** Query outcome; false means billing could not be reached (keep cached premium, fail soft). */
    private suspend fun refreshPurchasesSafe(): Boolean {
        if (!client.isReady) return false
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        val result: Pair<Int, List<Purchase>> = suspendCancellableCoroutine { cont ->
            runCatching {
                client.queryPurchasesAsync(params) { billingResult, purchases ->
                    val safeP: List<Purchase> = purchases ?: emptyList()
                    if (cont.isActive) cont.resume(billingResult.responseCode to safeP)
                }
            }.onFailure {
                if (cont.isActive) cont.resume(BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE to emptyList())
            }
        }
        if (result.first != BillingClient.BillingResponseCode.OK) return false
        var premium = false
        for (p in result.second) {
            if (p.purchaseState == Purchase.PurchaseState.PURCHASED && p.products.any { it == PRODUCT_MONTHLY || it == PRODUCT_YEARLY }) {
                premium = true
                acknowledgeIfNeeded(p)
            }
        }
        setPremium(premium)
        return true
    }

    fun restore() {
        if (_busy.value) return
        if (!client.isReady) {
            _event.value = BillingEvent.NotReady
            // Try to repair the connection for the next attempt; cached premium stays intact.
            if (_connection.value != BillingConnection.CONNECTING) reconnect()
            return
        }
        _busy.value = true
        scope.launch {
            try {
                val ok = refreshPurchasesSafe()
                _event.value = when {
                    !ok -> BillingEvent.RestoreFailed
                    _isPremium.value -> BillingEvent.RestoreSuccess
                    else -> BillingEvent.RestoreNone
                }
            } catch (_: Exception) {
                _event.value = BillingEvent.RestoreFailed
            } finally {
                _busy.value = false
            }
        }
    }

    fun launchPurchase(activity: Activity, product: ProductDetails) {
        if (_busy.value) return
        val offer = product.subscriptionOfferDetails?.firstOrNull()
        if (offer == null) {
            _event.value = BillingEvent.PlanUnavailable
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
        val result = runCatching { client.launchBillingFlow(activity, params) }.getOrNull()
        if (result == null || result.responseCode != BillingClient.BillingResponseCode.OK) {
            _busy.value = false
            _event.value = BillingEvent.LaunchFailed(result?.responseCode ?: BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE)
        }
        // On OK, purchasesListener resolves busy and emits the outcome.
    }

    private suspend fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED && !purchase.isAcknowledged) {
            val params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            suspendCancellableCoroutine { cont ->
                runCatching {
                    client.acknowledgePurchase(params) { if (cont.isActive) cont.resume(Unit) }
                }.onFailure { if (cont.isActive) cont.resume(Unit) }
            }
        }
    }

    private fun setPremium(value: Boolean) {
        if (_isPremium.value == value) return
        _isPremium.value = value
        onPremiumCache?.invoke(value)
    }

    companion object {
        const val PRODUCT_MONTHLY = "premium_monthly"
        const val PRODUCT_YEARLY = "premium_yearly"
    }
}
