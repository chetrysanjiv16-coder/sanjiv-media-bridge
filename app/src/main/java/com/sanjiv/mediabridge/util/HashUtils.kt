package com.sanjiv.mediabridge.util

import android.content.ContentResolver
import android.net.Uri
import java.io.InputStream
import java.security.MessageDigest

object HashUtils {
    fun sha256(contentResolver: ContentResolver, uri: Uri): String {
        val input = contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Cannot open selected media stream for hashing.")
        return input.use { sha256(it) }
    }

    fun sha256(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
