package com.sameerasw.essentials.update

import android.content.Context
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

sealed interface UpdateState {
    data object Idle : UpdateState

    data object Receiving : UpdateState

    data object Ready : UpdateState

    data object Installing : UpdateState

    data class Failed(val reason: String) : UpdateState
}

object UpdateStore {
    private const val STATE_PATH = "/watch_update_state"

    val state = MutableStateFlow<UpdateState>(UpdateState.Idle)

    @Volatile
    var isScreenVisible = false

    @Volatile
    var autoInstall = false

    @Volatile
    var isCancelled = false

    val dismissals = MutableStateFlow(0)

    @Volatile
    var expectedSize = 0L

    fun receivedFraction(context: Context): Float {
        val total = expectedSize
        if (total <= 0) return 0f
        return (incomingApk(context).length().toFloat() / total).coerceIn(0f, 1f)
    }

    fun incomingApk(context: Context) = File(updateDir(context), "incoming.apk")

    fun readyApk(context: Context) = File(updateDir(context), "ready.apk")

    private fun updateDir(context: Context) = File(context.cacheDir, "update").apply { mkdirs() }

    fun restore(context: Context) {
        if (state.value == UpdateState.Idle && readyApk(context).exists()) {
            state.value = UpdateState.Ready
        }
    }

    fun clear(context: Context) {
        updateDir(context).deleteRecursively()
        state.value = UpdateState.Idle
    }

    fun cancel(context: Context) {
        isCancelled = true
        autoInstall = false
        UpdateDownloader.cancel()
        val installer = context.packageManager.packageInstaller
        installer.mySessions.forEach { runCatching { installer.abandonSession(it.sessionId) } }
        clear(context)
        UpdateNotification.dismiss(context)
        dismissals.value++
    }

    fun set(
        context: Context,
        newState: UpdateState,
    ) {
        state.value = newState
        val message =
            when (newState) {
                UpdateState.Idle -> "idle"
                UpdateState.Receiving -> "receiving"
                UpdateState.Ready -> "ready"
                UpdateState.Installing -> "installing"
                is UpdateState.Failed -> "failed:${newState.reason}"
            }
        notifyPhone(context, message)
    }

    fun notifyPhone(
        context: Context,
        message: String,
    ) {
        val appContext = context.applicationContext
        Wearable.getNodeClient(appContext).connectedNodes.addOnSuccessListener { nodes ->
            val client = Wearable.getMessageClient(appContext)
            nodes.forEach { client.sendMessage(it.id, STATE_PATH, message.toByteArray()) }
        }
    }
}
