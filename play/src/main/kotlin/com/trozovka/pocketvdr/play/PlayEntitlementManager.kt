package com.trozovka.pocketvdr.play

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.trozovka.pocketvdr.core.entitlement.EntitlementManager
import com.trozovka.pocketvdr.core.entitlement.FreeEntitlementManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Google Play build: "Pro" means a one-time Google Play purchase of [PRODUCT_ID]. Until then the
 * free limits apply (30 days full look-back, then the last 24 h / current voyage);
 * recording itself is never limited.
 */
class PlayEntitlementManager(
    context: Context,
    private val activityProvider: () -> Activity?,
) : EntitlementManager {
    private val appContext = context.applicationContext
    private val fallback = FreeEntitlementManager(appContext)

    @Volatile private var lastMessage: String? = null

    private val purchasesUpdatedListener = PurchasesUpdatedListener { result, _ ->
        lastMessage = when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> "Thank you! Pro is being unlocked."
            BillingClient.BillingResponseCode.USER_CANCELED -> "Purchase cancelled. The app keeps working as before."
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> "You already own Pro. It is unlocked."
            BillingClient.BillingResponseCode.ITEM_UNAVAILABLE -> "Pro is not available for your Google account or country yet."
            else -> "Google Play could not finish the purchase (code ${result.responseCode}). Please try again later."
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    /**
     * Connects to Google Play. Never waits more than [CONNECT_TIMEOUT_MILLIS] and never throws:
     * with an old or missing Play Store, or a phone with no Google account, the service may never
     * answer, and the free limits simply apply.
     */
    private suspend fun ensureConnected() {
        if (billingClient.isReady) return
        try {
            withTimeoutOrNull(CONNECT_TIMEOUT_MILLIS) {
                suspendCancellableCoroutine<Unit> { cont ->
                    val answered = AtomicBoolean(false)
                    billingClient.startConnection(object : BillingClientStateListener {
                        override fun onBillingSetupFinished(result: BillingResult) {
                            if (answered.compareAndSet(false, true) && cont.isActive) cont.resume(Unit)
                        }
                        override fun onBillingServiceDisconnected() {
                            if (answered.compareAndSet(false, true) && cont.isActive) cont.resume(Unit)
                        }
                    })
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Google Play billing not reachable", e)
        }
    }

    /** False on any Google Play problem: the app then behaves like the free version, it never closes. */
    private suspend fun isPurchased(): Boolean = try {
        checkPurchased()
    } catch (e: Exception) {
        Log.w(TAG, "Could not ask Google Play about Pro", e)
        false
    }

    private suspend fun checkPurchased(): Boolean {
        ensureConnected()
        if (!billingClient.isReady) return false
        val result = billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
        )
        val purchase = result.purchasesList.find {
            it.products.contains(PRODUCT_ID) && it.purchaseState == Purchase.PurchaseState.PURCHASED
        } ?: return false
        if (!purchase.isAcknowledged) {
            // Unacknowledged one-time purchases are refunded by Google after 3 days.
            billingClient.acknowledgePurchase(
                AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build(),
            )
        }
        return true
    }

    override val tierName: String = "Pro"

    override suspend fun historicalAccessCutoffMillis(nowMillis: Long): Long? =
        if (isPurchased()) null else fallback.historicalAccessCutoffMillis(nowMillis)

    override suspend fun statusMessage(nowMillis: Long): String =
        if (isPurchased()) "Pro: look back at and export all voyages" else fallback.statusMessage(nowMillis)

    private suspend fun buyPro() = try {
        launchPurchase()
    } catch (e: Exception) {
        Log.w(TAG, "Purchase could not start", e)
        lastMessage = "Google Play could not start the purchase. Please try again later."
    }

    private suspend fun launchPurchase() {
        if (isPurchased()) { lastMessage = "You already own Pro. It is unlocked."; return }
        val activity = activityProvider() ?: run { lastMessage = "Please try again."; return }
        ensureConnected()
        if (!billingClient.isReady) {
            lastMessage = "Could not reach Google Play. Check that the Play Store app is signed in, then try again."
            return
        }
        val details = billingClient.queryProductDetails(
            QueryProductDetailsParams.newBuilder().setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build(),
                ),
            ).build(),
        ).productDetailsList?.firstOrNull() ?: run {
            lastMessage = "Pro is not available to buy right now. Please try again later."
            return
        }
        lastMessage = null
        billingClient.launchBillingFlow(
            activity,
            BillingFlowParams.newBuilder().setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).build()),
            ).build(),
        )
    }

    @Composable
    override fun SettingsExtras() {
        var purchased by remember { mutableStateOf<Boolean?>(null) }
        var message by remember { mutableStateOf<String?>(null) }
        val scope = rememberCoroutineScope()
        LaunchedEffect(Unit) { purchased = isPurchased() }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
        Column(modifier = Modifier.fillMaxWidth()) {
            Text("Pro", style = MaterialTheme.typography.titleMedium)
            when (purchased) {
                true -> Text("Pro unlocked. Thank you for your support!", style = MaterialTheme.typography.bodyMedium)
                else -> {
                    Text(
                        "Pro (one payment): look back at and export ALL your voyages, forever. Recording is free and never limited.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                buyPro()
                                purchased = isPurchased()
                                message = lastMessage?.let { "$it (${SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())})" }
                            }
                        },
                        modifier = Modifier.padding(top = 8.dp),
                    ) { Text("Buy Pro") }
                }
            }
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp)) }
        }
    }

    companion object {
        /** Must match the one-time product created in Play Console for this app. */
        const val PRODUCT_ID = "pro_unlock"
        private const val TAG = "PlayEntitlement"
        private const val CONNECT_TIMEOUT_MILLIS = 10_000L
    }
}
