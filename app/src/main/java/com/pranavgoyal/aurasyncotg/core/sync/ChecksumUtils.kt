package com.pranavgoyal.aurasyncotg.core.sync

import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.zip.CRC32

data class DualChecksum(
    val sha256: String,
    val crc32: String,
    val totalBytes: Long
)

object ChecksumUtils {
    private const val BUFFER_SIZE = 64 * 1024 // 64 KB buffer

    /**
     * Copies [input] to [output] while computing SHA-256 and CRC32 in a single streaming pass.
     * Invokes [onBytesCopied] after each chunk so UI/notification speed stays smooth.
     */
    fun copyWithDualChecksum(
        input: InputStream,
        output: OutputStream,
        onBytesCopied: (bytesJustCopied: Long) -> Unit = {},
        isCancelled: () -> Boolean = { false }
    ): DualChecksum {
        val sha = MessageDigest.getInstance("SHA-256")
        val crc = CRC32()
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0L

        while (true) {
            if (isCancelled()) {
                throw TransferCancelledException("Backup cancelled by user")
            }
            val read = input.read(buffer)
            if (read == -1) break
            if (read > 0) {
                output.write(buffer, 0, read)
                sha.update(buffer, 0, read)
                crc.update(buffer, 0, read)
                total += read
                onBytesCopied(read.toLong())
            }
        }
        output.flush()
        return DualChecksum(
            sha256 = sha.digest().toHexString(),
            crc32 = "%08x".format(crc.value),
            totalBytes = total
        )
    }

    /**
     * Computes SHA-256 and CRC32 directly from an [InputStream] (used for destination verification).
     */
    fun computeDualChecksum(
        input: InputStream,
        onBytesRead: (Long) -> Unit = {},
        isCancelled: () -> Boolean = { false }
    ): DualChecksum {
        val sha = MessageDigest.getInstance("SHA-256")
        val crc = CRC32()
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0L

        while (true) {
            if (isCancelled()) {
                throw TransferCancelledException("Verification cancelled by user")
            }
            val read = input.read(buffer)
            if (read == -1) break
            if (read > 0) {
                sha.update(buffer, 0, read)
                crc.update(buffer, 0, read)
                total += read
                onBytesRead(read.toLong())
            }
        }
        return DualChecksum(
            sha256 = sha.digest().toHexString(),
            crc32 = "%08x".format(crc.value),
            totalBytes = total
        )
    }

    private fun ByteArray.toHexString(): String {
        val chars = "0123456789abcdef"
        val result = CharArray(size * 2)
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            result[i * 2] = chars[v ushr 4]
            result[i * 2 + 1] = chars[v and 0x0F]
        }
        return String(result)
    }
}

class TransferCancelledException(message: String) : Exception(message)
