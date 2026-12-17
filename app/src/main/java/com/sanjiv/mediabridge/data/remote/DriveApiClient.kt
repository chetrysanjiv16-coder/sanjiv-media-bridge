package com.sanjiv.mediabridge.data.remote

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.RandomAccessFile
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Minimal Google Drive REST API v3 client using OkHttp.
 * Supports:
 *  - Finding or creating folders (e.g. "Sanjiv Instagram Media Inbox")
 *  - Resumable uploads with chunked Content-Range progress callbacks
 *  - Small JSON file upload (batch.json)
 */
class DriveApiClient(
    private val accessToken: String
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()

    fun findOrCreateFolder(name: String, parentId: String? = null): String {
        val escapedName = name.replace("'", "\\'")
        val parentClause = if (parentId != null) " and '$parentId' in parents" else " and 'root' in parents"
        val query = "name = '$escapedName' and mimeType = '$FOLDER_MIME' and trashed = false$parentClause"
        val encodedQuery = URLEncoder.encode(query, Charsets.UTF_8.name())

        val searchReq = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?q=$encodedQuery&fields=files(id,name)&pageSize=1")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        client.newCall(searchReq).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw DriveException("Folder lookup failed (HTTP ${resp.code}): $body", resp.code)
            }
            val files = json.parseToJsonElement(body).jsonObject["files"]?.jsonArray
            val existingId = files?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
            if (!existingId.isNullOrBlank()) return existingId
        }

        val metadata = buildJsonObject {
            put("name", name)
            put("mimeType", FOLDER_MIME)
            if (parentId != null) {
                putJsonArray("parents") { add(kotlinx.serialization.json.JsonPrimitive(parentId)) }
            }
        }.toString()

        val createReq = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?fields=id")
            .header("Authorization", "Bearer $accessToken")
            .post(metadata.toRequestBody(JSON_MEDIA))
            .build()

        client.newCall(createReq).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw DriveException("Folder creation failed (HTTP ${resp.code}): $body", resp.code)
            }
            return json.parseToJsonElement(body).jsonObject["id"]?.jsonPrimitive?.content
                ?: throw DriveException("Drive did not return folder ID.", resp.code)
        }
    }

    fun startResumableSession(
        fileName: String,
        mimeType: String,
        parentFolderId: String,
        totalBytes: Long
    ): String {
        val metadata = buildJsonObject {
            put("name", fileName)
            putJsonArray("parents") { add(kotlinx.serialization.json.JsonPrimitive(parentFolderId)) }
        }.toString()

        val req = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id")
            .header("Authorization", "Bearer $accessToken")
            .header("X-Upload-Content-Type", mimeType)
            .header("X-Upload-Content-Length", totalBytes.toString())
            .post(metadata.toRequestBody(JSON_MEDIA))
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val body = resp.body?.string().orEmpty()
                throw DriveException("Could not start resumable upload (HTTP ${resp.code}): $body", resp.code)
            }
            return resp.header("Location")
                ?: throw DriveException("Missing resumable Location header from Drive.", resp.code)
        }
    }

    /**
     * Uploads a file in 1 MB chunks using Drive's resumable upload protocol.
     * Supports resuming from [startOffset] and checking [shouldStop] between chunks.
     */
    suspend fun uploadFileResumable(
        sessionUri: String,
        file: File,
        mimeType: String,
        startOffset: Long,
        onProgress: suspend (uploadedBytes: Long) -> Unit,
        shouldStop: () -> Boolean
    ): String? {
        val totalBytes = file.length()
        val mediaType = mimeType.toMediaType()
        var offset = startOffset.coerceIn(0L, totalBytes)

        RandomAccessFile(file, "r").use { raf ->
            val buffer = ByteArray(CHUNK_SIZE_BYTES)
            while (offset < totalBytes) {
                if (shouldStop()) return null

                raf.seek(offset)
                val read = raf.read(buffer)
                if (read <= 0) break

                val chunk = if (read == buffer.size) buffer else buffer.copyOf(read)
                val endByte = offset + read - 1

                val req = Request.Builder()
                    .url(sessionUri)
                    .header("Content-Range", "bytes $offset-$endByte/$totalBytes")
                    .put(chunk.toRequestBody(mediaType, 0, read))
                    .build()

                client.newCall(req).execute().use { resp ->
                    when (resp.code) {
                        200, 201 -> {
                            val body = resp.body?.string().orEmpty()
                            onProgress(totalBytes)
                            return json.parseToJsonElement(body).jsonObject["id"]?.jsonPrimitive?.content
                        }
                        308 -> {
                            val rangeHeader = resp.header("Range")
                            val serverLastByte = rangeHeader
                                ?.substringAfter("bytes=0-", "")
                                ?.toLongOrNull()
                            offset = if (serverLastByte != null) serverLastByte + 1 else offset + read
                            onProgress(offset)
                        }
                        else -> {
                            val body = resp.body?.string().orEmpty()
                            throw DriveException("Upload chunk failed (HTTP ${resp.code}): $body", resp.code)
                        }
                    }
                }
            }
        }
        return null
    }

    fun uploadJsonFile(fileName: String, parentFolderId: String, jsonContent: String): String {
        val bytes = jsonContent.toByteArray(Charsets.UTF_8)
        val sessionUri = startResumableSession(
            fileName = fileName,
            mimeType = "application/json",
            parentFolderId = parentFolderId,
            totalBytes = bytes.size.toLong()
        )
        val req = Request.Builder()
            .url(sessionUri)
            .header("Content-Range", "bytes 0-${bytes.size - 1}/${bytes.size}")
            .put(bytes.toRequestBody(JSON_MEDIA))
            .build()

        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (resp.code !in listOf(200, 201)) {
                throw DriveException("batch.json upload failed (HTTP ${resp.code}): $body", resp.code)
            }
            return json.parseToJsonElement(body).jsonObject["id"]?.jsonPrimitive?.content.orEmpty()
        }
    }

    class DriveException(message: String, val httpCode: Int) : Exception(message)

    companion object {
        private const val FOLDER_MIME = "application/vnd.google-apps.folder"
        private const val CHUNK_SIZE_BYTES = 1024 * 1024 // 1 MB (multiple of 256 KB required by Drive)
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }
}
