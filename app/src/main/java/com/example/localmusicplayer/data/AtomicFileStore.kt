package com.example.localmusicplayer.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicLong

object AtomicFileStore {
    private val mutexes = HashMap<String, Mutex>()
    private val tempCounter = AtomicLong(0L)

    fun mutexFor(name: String): Mutex = synchronized(mutexes) {
        mutexes.getOrPut(name) { Mutex() }
    }

    suspend fun <T> withLocks(names: Collection<String>, block: suspend () -> T): T {
        val ordered = names.distinct().sorted()
        return acquireRecursively(ordered, 0, block)
    }

    private suspend fun <T> acquireRecursively(
        ordered: List<String>,
        index: Int,
        block: suspend () -> T,
    ): T {
        if (index >= ordered.size) return block()
        return mutexFor(ordered[index]).withLock {
            acquireRecursively(ordered, index + 1, block)
        }
    }

    fun writeTextAtomic(target: File, text: String) {
        writeBytesAtomic(target, text.toByteArray(Charsets.UTF_8))
    }

    fun writeBytesAtomic(target: File, bytes: ByteArray) {
        val parent = target.parentFile ?: throw IOException("Invalid target path")
        if (!parent.isDirectory && !parent.mkdirs()) {
            throw IOException("Unable to create directory: ${parent.name}")
        }
        val tmp = File(parent, "${target.name}.${tempCounter.incrementAndGet()}.tmp")
        try {
            FileOutputStream(tmp).use { out ->
                out.write(bytes)
                out.flush()
                out.fd.sync()
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                if (!tmp.delete()) {
                    throw IOException("Unable to clean temporary file: ${tmp.name}")
                }
            }
        } catch (e: Exception) {
            runCatching { tmp.delete() }
            throw e
        }
    }

    fun moveFileAtomic(source: File, target: File) {
        val parent = target.parentFile ?: throw IOException("Invalid target path")
        if (!parent.isDirectory && !parent.mkdirs()) {
            throw IOException("Unable to create directory: ${parent.name}")
        }
        if (source.renameTo(target)) return

        val tmp = File(parent, "${target.name}.${tempCounter.incrementAndGet()}.tmp")
        try {
            FileInputStream(source).use { input ->
                FileOutputStream(tmp).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                    output.fd.sync()
                }
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                if (!tmp.delete()) {
                    throw IOException("Unable to clean temporary file: ${tmp.name}")
                }
            }
            runCatching { source.delete() }
        } catch (e: Exception) {
            runCatching { tmp.delete() }
            throw e
        }
    }

    fun readBoundedUtf8(input: InputStream, maxBytes: Long): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IOException("File exceeds size limit")
            }
            out.write(buffer, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    fun backupCorruptFile(file: File) {
        if (!file.isFile) return
        val backup = File(file.parentFile, "${file.name}.corrupt")
        runCatching {
            file.copyTo(backup, overwrite = true)
        }
    }

    fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (byte in digest) {
                val v = byte.toInt() and 0xFF
                append("0123456789abcdef"[v ushr 4])
                append("0123456789abcdef"[v and 0x0F])
            }
        }
    }
}