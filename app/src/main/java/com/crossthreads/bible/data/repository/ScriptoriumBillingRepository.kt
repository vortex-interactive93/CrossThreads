package com.crossthreads.bible.data.repository

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ScriptoriumPlanSku(
    val productId: String,
    val isSubscription: Boolean,
    val title: String,
    val fallbackPrice: String,
    val subtitle: String,
    val badge: String?
) {
    YEARLY(
        productId = "scriptorium_plus_yearly",
        isSubscription = true,
        title = "Scriptorium+ Yearly",
        fallbackPrice = "$29.99 / year",
        subtitle = "About $2.50/month · Billed annually",
        badge = "BEST VALUE · SAVE 50%"
    ),
    MONTHLY(
        productId = "scriptorium_plus_monthly",
        isSubscription = true,
        title = "Scriptorium+ Monthly",
        fallbackPrice = "$4.99 / month",
        subtitle = "Flexible monthly support · Cancel anytime",
        badge = null
    ),
    FOUNDING_PATRON(
        productId = "scriptorium_founding_patron",
        isSubscription = false,
        title = "Founding Patron (Lifetime)",
        fallbackPrice = "$49.99 once",
        subtitle = "One-time support · No recurring bill",
        badge = "LIMITED LAUNCH WINDOW"
    )
}

enum class EntitlementTier(val displayLabel: String) {
    FREE("Free Reader"),
    SCRIPTORIUM_PLUS("Scriptorium+"),
    FOUNDING_PATRON("Founding Patron")
}

/**
 * Manages optional Scriptorium+ subscriptions and the one-time Founding Patron unlock
 * through official Google Play Billing v7, keeping all core Scripture reading, Cross-Threads,
 * Dictionary, Guides, Trivia, and Barry Hays streaming audio 100% free forever.
 */
class ScriptoriumBillingRepository(context: Context) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "crossthreads_billing_prefs"
        private const val KEY_TIER = "entitlement_tier"
        private const val KEY_FOUNDING_READER_2026 = "founding_reader_2026"

        /**
         * Launch-safe switch: while `false`, early adopters and closed testers enjoy
         * every feature unlocked until Play Console billing SKUs are created & activated.
         * Flip to `true` when you are ready to enforce Scriptorium+ gates.
         */
        const val ENFORCE_PLUS_GATES = false
    }

    private val _entitlementTier = MutableStateFlow(loadTier())
    val entitlementTier: StateFlow<EntitlementTier> = _entitlementTier.asStateFlow()

    private val _formattedPrices = MutableStateFlow<Map<ScriptoriumPlanSku, String>>(emptyMap())
    val formattedPrices: StateFlow<Map<ScriptoriumPlanSku, String>> = _formattedPrices.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val isFoundingReader2026: Boolean
        get() = prefs.getBoolean(KEY_FOUNDING_READER_2026, false)

    val hasActivePlusAccess: Boolean
        get() = !ENFORCE_PLUS_GATES || _entitlementTier.value != EntitlementTier.FREE

    private val productDetailsMap = HashMap<ScriptoriumPlanSku, ProductDetails>()
    private var billingClient: BillingClient? = null
    private var isConnecting = false

    init {
        // Grant the purely cosmetic archival Founding Reader · 2026 seal to early launchers.
        if (!prefs.contains(KEY_FOUNDING_READER_2026)) {
            prefs.edit().putBoolean(KEY_FOUNDING_READER_2026, true).apply()
        }
        ensureConnected()
    }

    private fun loadTier(): EntitlementTier {
        val raw = prefs.getString(KEY_TIER, EntitlementTier.FREE.name) ?: EntitlementTier.FREE.name
        return try {
            EntitlementTier.valueOf(raw)
        } catch (_: Exception) {
            EntitlementTier.FREE
        }
    }

    private fun saveTier(tier: EntitlementTier) {
        prefs.edit().putString(KEY_TIER, tier.name).apply()
        _entitlementTier.value = tier
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun priceLabelFor(sku: ScriptoriumPlanSku): String =
        _formattedPrices.value[sku] ?: sku.fallbackPrice

    private fun ensureConnected(onReady: (() -> Unit)? = null) {
        val existing = billingClient
        if (existing != null && existing.isReady) {
            onReady?.invoke()
            return
        }
        if (isConnecting) return
        isConnecting = true

        try {
            val client = billingClient ?: BillingClient.newBuilder(appContext)
                .setListener(this)
                .enablePendingPurchases(
                    PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
                )
                .build()
                .also { billingClient = it }

            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    isConnecting = false
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        queryAllProducts()
                        queryExistingPurchases(showFeedback = false)
                        onReady?.invoke()
                    }
                }

                override fun onBillingServiceDisconnected() {
                    isConnecting = false
                }
            })
        } catch (_: Throwable) {
            isConnecting = false
        }
    }

    private fun queryAllProducts() {
        val client = billingClient ?: return
        if (!client.isReady) return

        val subProducts = ScriptoriumPlanSku.entries
            .filter { it.isSubscription }
            .map {
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(it.productId)
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build()
            }

        if (subProducts.isNotEmpty()) {
            client.queryProductDetailsAsync(
                QueryProductDetailsParams.newBuilder().setProductList(subProducts).build()
            ) { result, list ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    updateProductDetails(list)
                }
            }
        }

        val inAppProducts = ScriptoriumPlanSku.entries
            .filter { !it.isSubscription }
            .map {
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(it.productId)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            }

        if (inAppProducts.isNotEmpty()) {
            client.queryProductDetailsAsync(
                QueryProductDetailsParams.newBuilder().setProductList(inAppProducts).build()
            ) { result, list ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    updateProductDetails(list)
                }
            }
        }
    }

    private fun updateProductDetails(list: List<ProductDetails>) {
        val updated = _formattedPrices.value.toMutableMap()
        for (details in list) {
            val sku = ScriptoriumPlanSku.entries.firstOrNull { it.productId == details.productId } ?: continue
            productDetailsMap[sku] = details
            val price = if (sku.isSubscription) {
                details.subscriptionOfferDetails
                    ?.firstOrNull()
                    ?.pricingPhases
                    ?.pricingPhaseList
                    ?.firstOrNull()
                    ?.formattedPrice
            } else {
                details.oneTimePurchaseOfferDetails?.formattedPrice
            }
            if (!price.isNullOrBlank()) {
                updated[sku] = if (sku == ScriptoriumPlanSku.YEARLY) "$price / yr"
                else if (sku == ScriptoriumPlanSku.MONTHLY) "$price / mo"
                else "$price once"
            }
        }
        _formattedPrices.value = updated
    }

    fun launchPurchase(activity: Activity, sku: ScriptoriumPlanSku) {
        _statusMessage.value = null
        val client = billingClient
        if (client == null || !client.isReady) {
            _statusMessage.value = if (!ENFORCE_PLUS_GATES) {
                "Early Access is active — all Scriptorium+ perks are already unlocked for you! Optional store plans go live automatically after Google Play launch."
            } else {
                "Connecting to Google Play Store. Please try again in a moment."
            }
            ensureConnected()
            return
        }

        val details = productDetailsMap[sku]
        if (details == null) {
            _statusMessage.value = if (!ENFORCE_PLUS_GATES) {
                "Early Access is active — all Scriptorium+ perks are already unlocked for you! Optional store plans go live automatically once activated in Google Play."
            } else {
                "This plan is not yet available on Google Play. Please try again shortly."
            }
            queryAllProducts()
            return
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (sku.isSubscription) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken.isNullOrBlank()) {
                _statusMessage.value = "Subscription offer not yet active in Google Play Console."
                return
            }
            productParamsBuilder.setOfferToken(offerToken)
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        val result = client.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _statusMessage.value = result.debugMessage.ifBlank { "Unable to start Google Play checkout right now." }
        }
    }

    fun restorePurchases() {
        _isBusy.value = true
        _statusMessage.value = null
        val client = billingClient
        if (client == null || !client.isReady) {
            _isBusy.value = false
            _statusMessage.value = "Store connection unavailable. Please try again on Google Play."
            ensureConnected()
            return
        }
        queryExistingPurchases(showFeedback = true)
    }

    private fun queryExistingPurchases(showFeedback: Boolean) {
        val client = billingClient ?: return
        var foundTier = EntitlementTier.FREE
        var completedCalls = 0

        fun finishOne() {
            completedCalls++
            if (completedCalls >= 2) {
                if (foundTier != EntitlementTier.FREE || _entitlementTier.value != EntitlementTier.FREE) {
                    saveTier(foundTier)
                }
                _isBusy.value = false
                if (showFeedback) {
                    _statusMessage.value = if (foundTier == EntitlementTier.FREE) {
                        "No active Scriptorium+ or Founding Patron purchases found for this Google account."
                    } else {
                        "Restored: ${foundTier.displayLabel}. Thank you for supporting CrossThreads!"
                    }
                }
            }
        }

        client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        ) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                for (p in purchases) {
                    if (p.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        acknowledgeIfNeeded(p)
                        if (p.products.contains(ScriptoriumPlanSku.FOUNDING_PATRON.productId)) {
                            foundTier = EntitlementTier.FOUNDING_PATRON
                        }
                    }
                }
            }
            finishOne()
        }

        client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        ) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                for (p in purchases) {
                    if (p.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        acknowledgeIfNeeded(p)
                        if (foundTier != EntitlementTier.FOUNDING_PATRON &&
                            (p.products.contains(ScriptoriumPlanSku.YEARLY.productId) ||
                                p.products.contains(ScriptoriumPlanSku.MONTHLY.productId))
                        ) {
                            foundTier = EntitlementTier.SCRIPTORIUM_PLUS
                        }
                    }
                }
            }
            finishOne()
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        acknowledgeIfNeeded(purchase)
                        when {
                            purchase.products.contains(ScriptoriumPlanSku.FOUNDING_PATRON.productId) -> {
                                saveTier(EntitlementTier.FOUNDING_PATRON)
                                _statusMessage.value = "Welcome, Founding Patron! Thank you for keeping CrossThreads alive and ad-free."
                            }
                            purchase.products.contains(ScriptoriumPlanSku.YEARLY.productId) ||
                                purchase.products.contains(ScriptoriumPlanSku.MONTHLY.productId) -> {
                                saveTier(EntitlementTier.SCRIPTORIUM_PLUS)
                                _statusMessage.value = "Scriptorium+ is active! Thank you for supporting CrossThreads."
                            }
                        }
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                // Silent return — never nag when user cancels.
            }
            else -> {
                _statusMessage.value = result.debugMessage.ifBlank { "Purchase could not be completed." }
            }
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val client = billingClient ?: return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        client.acknowledgePurchase(params) { /* Logged silently; Play retries on next query if offline. */ }
    }
}
