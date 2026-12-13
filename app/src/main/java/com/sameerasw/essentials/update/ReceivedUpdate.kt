package com.sameerasw.essentials.update

import android.content.Context
import java.io.File
import java.security.MessageDigest

object ReceivedUpdate {
    fun accept(
        context: Context,
        size: Long,
        sha256: String,
    ): Boolean {
        val received = UpdateStore.incomingApk(context)
        val isComplete =
            received.length() > 0 &&
                (size <= 0 || received.length() == size) &&
                (sha256 == "-" || sha256.equals(hash(received), ignoreCase = true))
        val isOurs =
            isComplete &&
                context.packageManager.getPackageArchiveInfo(received.path, 0)?.packageName == context.packageName

        if (!isOurs || !received.renameTo(UpdateStore.readyApk(context))) {
            received.delete()
            return false
        }
        UpdateStore.autoInstall = true
        UpdateStore.set(context, UpdateState.Ready)
        if (!UpdateStore.isScreenVisible) UpdateNotification.show(context, fullScreen = true)
        return true
    }

    private fun hash(file: File): String {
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
}
