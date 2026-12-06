package com.dondelodeje.app

import android.app.Activity
import android.content.Context
import android.util.Log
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

/**
 * "Pro" one-time purchase through Google Play Billing.
 *
 * Product to create in Play Console → Monetize → In-app products:
 *   Product ID: pro_lifetime  (one-time, non-consumable)
 *
 * The Pro state is cached on the device so the app keeps working offline,
 * and it is re-checked with Google Play every time the app opens.
 */
class ProManager(
    private val activity: Activity,
    private val onProChanged: (Boolean) -> Unit,
) : PurchasesUpdatedListener {

    private val prefs = activity.getSharedPreferences("pro", Context.MODE_PRIVATE)

    var isPro: Boolean = prefs.getBoolean(KEY_PRO, false)
        private set

    private var details: ProductDetails? = null
    private var ready = false
    private var pendingBuy: ((Boolean, String?) -> Unit)? = null

    private val client: BillingClient = BillingClient.newBuilder(activity)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    fun start() {
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    ready = true
                    queryProduct()
                    refresh(null)
                } else {
                    Log.w(TAG, "Billing setup: ${result.responseCode} ${result.debugMessage}")
                }
            }

            override fun onBillingServiceDisconnected() {
                ready = false
            }
        })
    }

    fun end() {
        client.endConnection()
    }

    /** Localized price such as "$2.99", or "" while unknown. */
    fun price(): String = details?.oneTimePurchaseOfferDetails?.formattedPrice ?: ""

    private fun queryProduct() {
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(PRODUCT_ID)
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val params = QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()
        client.queryProductDetailsAsync(params) { result, productResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                details = productResult.productDetailsList.firstOrNull()
            }
        }
    }

    /** Re-checks purchases with Google Play (also restores Pro after reinstalling). */
    fun refresh(done: ((Boolean) -> Unit)?) {
        if (!ready) {
            done?.invoke(isPro); return
        }
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases, fromQuery = true)
            }
            activity.runOnUiThread { done?.invoke(isPro) }
        }
    }

    /** Opens Google Play's purchase sheet. [done] gets (isPro, reason). */
    fun buy(done: (Boolean, String?) -> Unit) {
        if (isPro) {
            done(true, null); return
        }
        val d = details
        if (!ready || d == null) {
            if (ready) queryProduct()
            done(false, "unavailable"); return
        }
        pendingBuy?.invoke(false, "cancelled")
        pendingBuy = done
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).build())
            )
            .build()
        val result = client.launchBillingFlow(activity, params)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            pendingBuy = null
            done(false, "error")
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        val cb = pendingBuy
        pendingBuy = null
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val pending = purchases.orEmpty().any {
                    it.products.contains(PRODUCT_ID) && it.purchaseState == Purchase.PurchaseState.PENDING
                }
                handlePurchases(purchases.orEmpty(), fromQuery = false)
                activity.runOnUiThread { cb?.invoke(isPro, if (pending) "pending" else null) }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                setPro(true)
                activity.runOnUiThread { cb?.invoke(true, null) }
            }
            BillingClient.BillingResponseCode.USER_CANCELED ->
                activity.runOnUiThread { cb?.invoke(false, "cancelled") }
            else -> {
                Log.w(TAG, "Purchase: ${result.responseCode} ${result.debugMessage}")
                activity.runOnUiThread { cb?.invoke(false, "error") }
            }
        }
    }

    private fun handlePurchases(purchases: List<Purchase>, fromQuery: Boolean) {
        var owned = false
        for (p in purchases) {
            if (!p.products.contains(PRODUCT_ID)) continue
            if (p.purchaseState == Purchase.PurchaseState.PURCHASED) {
                owned = true
                if (!p.isAcknowledged) {
                    val ack = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()
                    client.acknowledgePurchase(ack) { r ->
                        if (r.responseCode != BillingClient.BillingResponseCode.OK) Log.w(TAG, "Acknowledge: ${r.debugMessage}")
                    }
                }
            }
        }
        // A full query is the source of truth (it also removes Pro after a refund);
        // a purchase update only ever adds it.
        if (fromQuery) setPro(owned) else if (owned) setPro(true)
    }

    private fun setPro(value: Boolean) {
        if (value == isPro) return
        isPro = value
        prefs.edit().putBoolean(KEY_PRO, value).apply()
        activity.runOnUiThread { onProChanged(value) }
    }

    companion object {
        const val PRODUCT_ID = "pro_lifetime"
        private const val KEY_PRO = "pro"
        private const val TAG = "DondeLoDejePro"
    }
}
