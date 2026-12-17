package com.sanjiv.mediabridge.util

import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object FormatUtils {
    private val dubaiZone: ZoneId = ZoneId.of("Asia/Dubai")

    fun nowDubaiIso(): String =
        ZonedDateTime.now(dubaiZone).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

    fun nowDubaiReadable(): String =
        ZonedDateTime.now(dubaiZone).format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH))

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.ENGLISH, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.ENGLISH, "%.1f MB", mb)
    }

    fun formatDuration(durationMs: Long?): String {
        if (durationMs == null || durationMs <= 0L) return ""
        val totalSec = durationMs / 1000
        val mins = totalSec / 60
        val secs = totalSec % 60
        return String.format(Locale.ENGLISH, "%d:%02d", mins, secs)
    }
}
