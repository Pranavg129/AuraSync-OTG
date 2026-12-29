package com.pranavgoyal.aurasyncotg.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

object FormatUtils {
    private val units = arrayOf("B", "KB", "MB", "GB", "TB")

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        return if (digitGroups == 0) {
            "$bytes B"
        } else {
            String.format(Locale.US, "%.1f %s", value, units[digitGroups])
        }
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "0.0 MB/s"
        val mbps = bytesPerSec / (1024.0 * 1024.0)
        return if (mbps >= 1.0) {
            String.format(Locale.US, "%.1f MB/s", mbps)
        } else {
            val kbps = bytesPerSec / 1024.0
            String.format(Locale.US, "%.0f KB/s", kbps)
        }
    }

    fun formatEta(seconds: Long): String {
        if (seconds < 0L) return "Calculating..."
        if (seconds == 0L) return "Almost done"
        val mins = seconds / 60
        val secs = seconds % 60
        return when {
            mins >= 60 -> "${mins / 60}h ${mins % 60}m left"
            mins > 0 -> "${mins}m ${secs}s left"
            else -> "${secs}s left"
        }
    }

    fun formatTimestamp(ms: Long): String {
        val sdf = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
        return sdf.format(Date(ms))
    }

    fun formatDuration(startMs: Long, endMs: Long?): String {
        if (endMs == null || endMs <= startMs) return "Running"
        val totalSec = (endMs - startMs) / 1000L
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return if (mins > 0L) "${mins}m ${secs}s" else "${secs}s"
    }
}
