package com.sameerasw.essentials.update

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicInteger

object UpdateDownloader {
    private const val TAG = "UpdateDownloader"
    private const val WIFI_TIMEOUT_MS = 8000L
    private const val SOCKET_TIMEOUT_MS = 15_000
    private const val PROGRESS_STEP = 3

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val generation = AtomicInteger()

    fun cancel() {
        generation.incrementAndGet()
    }

    fun start(
        context: Context,
        payload: ByteArray,
    ) {
        val appContext = context.applicationContext
        val current = generation.incrementAndGet()
        UpdateStore.isCancelled = false
        scope.launch {
            try {
                val request = JSONObject(String(payload, Charsets.UTF_8))
                val url = URL(request.getString("url"))
                require(url.protocol == "https") { "Only https downloads are allowed" }

                UpdateStore.clear(appContext)
                UpdateStore.expectedSize = 0L
                UpdateStore.set(appContext, UpdateState.Receiving)
                UpdateStore.notifyPhone(appContext, "downloading:0")

                if (!download(appContext, url, current)) return@launch
                check(ReceivedUpdate.accept(appContext, UpdateStore.expectedSize, request.optString("sha256", "-"))) {
                    "Downloaded file failed verification"
                }
            } catch (e: Exception) {
                Log.e(TAG, "Direct download failed", e)
                if (generation.get() == current) {
                    UpdateStore.clear(appContext)
                    UpdateStore.notifyPhone(appContext, "download_failed")
                }
            }
        }
    }

    private suspend fun download(
        context: Context,
        url: URL,
        current: Int,
    ): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val wifi = CompletableDeferred<Network>()
        val callback =
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    wifi.complete(network)
                }
            }
        // Without this the watch usually proxies traffic through the phone over Bluetooth
        manager.requestNetwork(
            NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(),
            callback,
        )
        try {
            val network = withTimeoutOrNull(WIFI_TIMEOUT_MS) { wifi.await() }
            Log.i(TAG, "Downloading over ${if (network != null) "Wi-Fi" else "the default network"}")
            val connection = (network?.openConnection(url) ?: url.openConnection()) as HttpURLConnection
            connection.connectTimeout = SOCKET_TIMEOUT_MS
            connection.readTimeout = SOCKET_TIMEOUT_MS
            try {
                check(connection.responseCode == HttpURLConnection.HTTP_OK) { "HTTP ${connection.responseCode}" }
                val total = connection.contentLengthLong
                UpdateStore.expectedSize = total
                var copied = 0L
                var reported = 0
                connection.inputStream.use { input ->
                    UpdateStore.incomingApk(context).outputStream().use { output ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            if (generation.get() != current) return false
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            copied += read
                            val percent = if (total > 0) (copied * 100 / total).toInt() else 0
                            if (percent >= reported + PROGRESS_STEP) {
                                reported = percent
                                UpdateStore.notifyPhone(context, "downloading:$percent")
                            }
                        }
                    }
                }
            } finally {
                connection.disconnect()
            }
        } finally {
            manager.unregisterNetworkCallback(callback)
        }
        return generation.get() == current
    }
}
