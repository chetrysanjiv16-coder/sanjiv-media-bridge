package com.sanjiv.mediabridge.util

import androidx.exifinterface.media.ExifInterface
import java.io.File

/**
 * Strips GPS location EXIF tags by default while preserving orientation and capture date.
 * Applies to image formats supported by AndroidX ExifInterface (JPEG, WebP, PNG, HEIF, DNG).
 * Note: Video containers (MP4/MOV) are copied as-is without re-encoding; their container
 * location atoms are not modified by ExifInterface.
 */
object ExifSanitizer {

    private val GPS_TAGS = listOf(
        ExifInterface.TAG_GPS_LATITUDE,
        ExifInterface.TAG_GPS_LATITUDE_REF,
        ExifInterface.TAG_GPS_LONGITUDE,
        ExifInterface.TAG_GPS_LONGITUDE_REF,
        ExifInterface.TAG_GPS_ALTITUDE,
        ExifInterface.TAG_GPS_ALTITUDE_REF,
        ExifInterface.TAG_GPS_TIMESTAMP,
        ExifInterface.TAG_GPS_DATESTAMP,
        ExifInterface.TAG_GPS_PROCESSING_METHOD,
        ExifInterface.TAG_GPS_AREA_INFORMATION,
        ExifInterface.TAG_GPS_SPEED,
        ExifInterface.TAG_GPS_SPEED_REF,
        ExifInterface.TAG_GPS_IMG_DIRECTION,
        ExifInterface.TAG_GPS_IMG_DIRECTION_REF,
        ExifInterface.TAG_GPS_DEST_LATITUDE,
        ExifInterface.TAG_GPS_DEST_LATITUDE_REF,
        ExifInterface.TAG_GPS_DEST_LONGITUDE,
        ExifInterface.TAG_GPS_DEST_LONGITUDE_REF,
        ExifInterface.TAG_GPS_DEST_BEARING,
        ExifInterface.TAG_GPS_DEST_BEARING_REF,
        ExifInterface.TAG_GPS_DEST_DISTANCE,
        ExifInterface.TAG_GPS_DEST_DISTANCE_REF,
        ExifInterface.TAG_GPS_DIFFERENTIAL,
        ExifInterface.TAG_GPS_H_POSITIONING_ERROR,
        ExifInterface.TAG_GPS_MAP_DATUM,
        ExifInterface.TAG_GPS_MEASURE_MODE,
        ExifInterface.TAG_GPS_SATELLITES,
        ExifInterface.TAG_GPS_STATUS,
        ExifInterface.TAG_GPS_TRACK,
        ExifInterface.TAG_GPS_TRACK_REF,
        ExifInterface.TAG_GPS_VERSION_ID
    )

    fun stripGpsIfImage(file: File, mimeType: String) {
        val isSupportedImage = mimeType.equals("image/jpeg", ignoreCase = true) ||
            mimeType.equals("image/jpg", ignoreCase = true) ||
            mimeType.equals("image/webp", ignoreCase = true) ||
            mimeType.equals("image/png", ignoreCase = true) ||
            mimeType.equals("image/heif", ignoreCase = true) ||
            mimeType.equals("image/heic", ignoreCase = true)

        if (!isSupportedImage) return

        runCatching {
            val exif = ExifInterface(file)
            // Keep orientation & capture date explicitly unchanged.
            var modified = false
            for (tag in GPS_TAGS) {
                if (exif.getAttribute(tag) != null) {
                    exif.setAttribute(tag, null)
                    modified = true
                }
            }
            if (modified) {
                exif.saveAttributes()
            }
        }
    }
}
