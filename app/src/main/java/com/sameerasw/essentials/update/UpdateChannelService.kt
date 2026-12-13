package com.sameerasw.essentials.update

import android.net.Uri
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.ChannelClient
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import java.io.File
import java.security.MessageDigest

class UpdateChannelService : WearableListenerService() {
    override fun onChannelOpened(channel: ChannelClient.Channel) {
        if (!channel.path.startsWith(PATH_PREFIX)) return
        val target = UpdateStore.incomingApk(this)
        UpdateStore.clear(this)
        target.parentFile?.mkdirs()
        UpdateStore.set(this, UpdateState.Receiving)
        try {
            Tasks.await(Wearable.getChannelClient(this).receiveFile(channel, Uri.fromFile(target), false))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to receive update", e)
            UpdateStore.set(this, UpdateState.Failed("transfer"))
        }
    }

    override fun onInputClosed(
        channel: ChannelClient.Channel,
        closeReason: Int,
        appSpecificErrorCode: Int,
    ) {
        if (!channel.path.startsWith(PATH_PREFIX)) return
        Wearable.getChannelClient(this).close(channel)

        val (size, sha256) =
            channel.path.removePrefix(PATH_PREFIX).split("/").let {
                (it.getOrNull(0)?.toLongOrNull() ?: -1L) to it.getOrNull(1).orEmpty()
            }
        val received = UpdateStore.incomingApk(this)
        val isComplete = received.length() == size && (sha256 == "-" || sha256.equals(hash(received), ignoreCase = true))
        val isOurs = packageManager.getPackageArchiveInfo(received.path, 0)?.packageName == packageName

        if (isComplete && isOurs && received.renameTo(UpdateStore.readyApk(this))) {
            UpdateStore.autoInstall = true
            UpdateStore.set(this, UpdateState.Ready)
            if (!UpdateStore.isScreenVisible) UpdateNotification.show(this)
        } else {
            received.delete()
            UpdateStore.set(this, UpdateState.Failed("verify"))
        }
    }

    private fun hash(file: File): String {
        if (!file.exists()) return ""
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val TAG = "UpdateChannelService"
        const val PATH_PREFIX = "/app_update/"
    }
}
