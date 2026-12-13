package com.sameerasw.essentials.update

import android.net.Uri
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.ChannelClient
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService

class UpdateChannelService : WearableListenerService() {
    override fun onChannelOpened(channel: ChannelClient.Channel) {
        if (!channel.path.startsWith(PATH_PREFIX)) return
        UpdateDownloader.cancel()
        UpdateStore.isCancelled = false
        val target = UpdateStore.incomingApk(this)
        UpdateStore.clear(this)
        target.parentFile?.mkdirs()
        UpdateStore.expectedSize =
            channel.path
                .removePrefix(PATH_PREFIX)
                .substringBefore("/")
                .toLongOrNull() ?: 0L
        UpdateStore.set(this, UpdateState.Receiving)
        UpdatePrompt.open(this)
        try {
            Tasks.await(Wearable.getChannelClient(this).receiveFile(channel, Uri.fromFile(target), false))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to receive update", e)
            if (!UpdateStore.isCancelled) UpdateStore.set(this, UpdateState.Failed("transfer"))
        }
    }

    override fun onInputClosed(
        channel: ChannelClient.Channel,
        closeReason: Int,
        appSpecificErrorCode: Int,
    ) {
        if (!channel.path.startsWith(PATH_PREFIX)) return
        Wearable.getChannelClient(this).close(channel)
        if (UpdateStore.isCancelled) return

        val (size, sha256) =
            channel.path.removePrefix(PATH_PREFIX).split("/").let {
                (it.getOrNull(0)?.toLongOrNull() ?: -1L) to it.getOrNull(1).orEmpty()
            }
        if (!ReceivedUpdate.accept(this, size, sha256)) {
            UpdateStore.set(this, UpdateState.Failed("verify"))
        }
    }

    private companion object {
        const val TAG = "UpdateChannelService"
        const val PATH_PREFIX = "/app_update/"
    }
}
