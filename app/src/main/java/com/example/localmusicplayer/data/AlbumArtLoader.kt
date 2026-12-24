package com.example.localmusicplayer.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Collections
import java.util.concurrent.atomic.AtomicLong

object AlbumArtLoader {
    private const val TARGET_PX = 256
    private const val FULL_SIZE_PX = 720
    private const val THUMB_QUALITY = 82
    private const val FULL_QUALITY = 88
    private const val MAX_MEMORY_BYTES = 16 * 1024 * 1024
    private const val MAX_CUSTOM_COVER_BYTES = 32L * 1024L * 1024L

    private val decodeSemaphore = Semaphore(permits = 2)
    private val tempCounter = AtomicLong(0L)
    private val memoryCache = object : LruCache<String, Bitmap>(MAX_MEMORY_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val noArtIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    fun getCached(trackId: String): Bitmap? = memoryCache.get(trackId)
    fun hasNoArt(trackId: String): Boolean = trackId in noArtIds
    fun clearNegativeCache() = noArtIds.clear()

    fun clearAllCaches(context: Context) {
        memoryCache.evictAll()
        noArtIds.clear()
        runCatching {
            File(context.applicationContext.cacheDir, "art_thumbs").deleteRecursively()
        }
    }

    fun extractAccentColor(bitmap: Bitmap, darkTheme: Boolean): Color? {
        if (bitmap.isRecycled || bitmap.width == 0 || bitmap.height == 0) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
            return null
        }

        val stepX = (bitmap.width / 24).coerceAtLeast(1)
        val stepY = (bitmap.height / 24).coerceAtLeast(1)
        val hsv = FloatArray(3)
        val weights = FloatArray(12)
        val satSums = FloatArray(12)
        val valSums = FloatArray(12)
        val hueSums = FloatArray(12)

        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val px = bitmap.getPixel(x, y)
                android.graphics.Color.RGBToHSV(
                    android.graphics.Color.red(px),
                    android.graphics.Color.green(px),
                    android.graphics.Color.blue(px),
                    hsv,
                )
                if (hsv[1] > 0.22f && hsv[2] > 0.16f && hsv[2] < 0.95f) {
                    val bucket = (hsv[0] / 30f).toInt().coerceIn(0, 11)
                    val weight = hsv[1] * hsv[2]
                    weights[bucket] += weight
                    hueSums[bucket] += hsv[0] * weight
                    satSums[bucket] += hsv[1] * weight
                    valSums[bucket] += hsv[2] * weight
                }
                x += stepX
            }
            y += stepY
        }

        val best = weights.indices.maxByOrNull { weights[it] } ?: return null
        if (weights[best] <= 0.01f) return null

        val weight = weights[best]
        hsv[0] = (hueSums[best] / weight).coerceIn(0f, 360f)
        if (darkTheme) {
            hsv[1] = (satSums[best] / weight).coerceIn(0.45f, 0.85f)
            hsv[2] = (valSums[best] / weight).coerceIn(0.55f, 0.90f)
        } else {
            hsv[1] = (satSums[best] / weight).coerceIn(0.35f, 0.70f)
            hsv[2] = (valSums[best] / weight).coerceIn(0.50f, 0.80f)
        }
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    suspend fun load(context: Context, trackId: String, uri: Uri, isFromSaf: Boolean): Bitmap? {
        memoryCache.get(trackId)?.let { return it }
        if (trackId in noArtIds) return null

        val appContext = context.applicationContext
        return withContext(Dispatchers.IO) {
            decodeSemaphore.withPermit {
                memoryCache.get(trackId)?.let { return@withPermit it }
                if (trackId in noArtIds) return@withPermit null

                existingCustomCoverFile(appContext, trackId)?.let { custom ->
                    decodeAndNormalize(custom, TARGET_PX)?.let { square ->
                        memoryCache.put(trackId, square)
                        return@withPermit square
                    }
                }

                existingThumbFile(appContext, trackId)?.let { diskFile ->
                    decodeFileScaled(diskFile, TARGET_PX)?.let { bmp ->
                        val normalized = if (
                            bmp.width == TARGET_PX &&
                            bmp.height == TARGET_PX &&
                            bmp.config == Bitmap.Config.RGB_565
                        ) {
                            bmp
                        } else {
                            centerCropSquare(bmp, TARGET_PX).also { square ->
                                if (bmp !== square && !bmp.isRecycled) bmp.recycle()
                                writeJpegAtomic(thumbFile(appContext, trackId), square, THUMB_QUALITY)
                            }
                        }
                        memoryCache.put(trackId, normalized)
                        return@withPermit normalized
                    }
                }

                val extracted = try {
                    extractBitmap(appContext, uri, isFromSaf)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }

                if (extracted == null) {
                    noArtIds.add(trackId)
                    null
                } else {
                    writeJpegAtomic(thumbFile(appContext, trackId), extracted, THUMB_QUALITY)
                    memoryCache.put(trackId, extracted)
                    extracted
                }
            }
        }
    }

    suspend fun loadFull(context: Context, trackId: String, uri: Uri, isFromSaf: Boolean): Bitmap? =
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext

            existingCustomCoverFile(appContext, trackId)?.let { custom ->
                decodeAndNormalize(custom, FULL_SIZE_PX)?.let { return@withContext it }
            }

            val thumbnail = try {
                if (!isFromSaf && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    appContext.contentResolver.loadThumbnail(
                        uri,
                        Size(FULL_SIZE_PX, FULL_SIZE_PX),
                        null,
                    )
                } else {
                    null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

            if (thumbnail != null) {
                val square = centerCropSquare(thumbnail, FULL_SIZE_PX)
                if (thumbnail !== square && !thumbnail.isRecycled) thumbnail.recycle()
                return@withContext square
            }

            val embedded = try {
                loadEmbeddedFull(appContext, uri)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

            if (embedded != null) {
                val square = centerCropSquare(embedded, FULL_SIZE_PX)
                if (embedded !== square && !embedded.isRecycled) embedded.recycle()
                return@withContext square
            }

            getCached(trackId)
        }

    suspend fun saveCustomCover(context: Context, trackId: String, sourceUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            decodeSemaphore.withPermit {
                val tempFile = File(
                    appContext.cacheDir,
                    "cover_import_${tempCounter.incrementAndGet()}.tmp",
                )
                try {
                    if (!copyUriToTempFile(appContext, sourceUri, tempFile)) {
                        return@withPermit false
                    }
                    val decoded = decodeFileScaled(tempFile, FULL_SIZE_PX)
                        ?: return@withPermit false
                    val oriented = applyExifOrientation(decoded, tempFile)
                    val fullSquare = centerCropSquare(oriented, FULL_SIZE_PX)
                    if (oriented !== fullSquare && !oriented.isRecycled) oriented.recycle()
                    val thumbSquare = centerCropSquare(fullSquare, TARGET_PX)

                    val savedFull = writeJpegAtomic(
                        customCoverFile(appContext, trackId),
                        fullSquare,
                        FULL_QUALITY,
                    )
                    val savedThumb = if (savedFull) {
                        writeJpegAtomic(
                            thumbFile(appContext, trackId),
                            thumbSquare,
                            THUMB_QUALITY,
                        )
                    } else {
                        false
                    }

                    if (fullSquare !== thumbSquare && !fullSquare.isRecycled) fullSquare.recycle()

                    if (!savedFull) {
                        if (!thumbSquare.isRecycled) thumbSquare.recycle()
                        return@withPermit false
                    }

                    deleteLegacyFilesIfDistinct(appContext, trackId)
                    if (!savedThumb) {
                        runCatching { thumbFile(appContext, trackId).delete() }
                    }
                    noArtIds.remove(trackId)
                    memoryCache.put(trackId, thumbSquare)
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    false
                } finally {
                    runCatching { tempFile.delete() }
                }
            }
        }

    suspend fun removeCustomCover(context: Context, trackId: String) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        decodeSemaphore.withPermit {
            runCatching { customCoverFile(appContext, trackId).delete() }
            runCatching { thumbFile(appContext, trackId).delete() }
            deleteLegacyFilesIfDistinct(appContext, trackId)
            memoryCache.remove(trackId)
            noArtIds.remove(trackId)
        }
    }

    private fun loadEmbeddedFull(context: Context, uri: Uri): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val bytes = retriever.embeddedPicture ?: return null
            decodeBytesScaled(bytes, FULL_SIZE_PX)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractBitmap(context: Context, uri: Uri, isFromSaf: Boolean): Bitmap? {
        if (!isFromSaf && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val fastThumb = runCatching {
                context.contentResolver.loadThumbnail(uri, Size(TARGET_PX, TARGET_PX), null)
            }.getOrNull()
            if (fastThumb != null) {
                val square = centerCropSquare(fastThumb, TARGET_PX)
                if (fastThumb !== square && !fastThumb.isRecycled) fastThumb.recycle()
                return square
            }
        }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val bytes = retriever.embeddedPicture ?: return null
            val decoded = decodeBytesScaled(bytes, TARGET_PX) ?: return null
            val square = centerCropSquare(decoded, TARGET_PX)
            if (decoded !== square && !decoded.isRecycled) decoded.recycle()
            square
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun decodeAndNormalize(file: File, targetPx: Int): Bitmap? {
        val decoded = decodeFileScaled(file, targetPx) ?: return null
        val square = centerCropSquare(decoded, targetPx)
        if (decoded !== square && !decoded.isRecycled) decoded.recycle()
        return square
    }

    private fun decodeBytesScaled(bytes: ByteArray, targetPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun decodeFileScaled(file: File, targetPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }

    private fun applyExifOrientation(bitmap: Bitmap, file: File): Bitmap {
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }

        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed !== bitmap && !bitmap.isRecycled) bitmap.recycle()
        return transformed
    }

    private fun centerCropSquare(src: Bitmap, targetPx: Int = FULL_SIZE_PX): Bitmap {
        val work = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            src.config == Bitmap.Config.HARDWARE
        ) {
            src.copy(Bitmap.Config.ARGB_8888, false) ?: return src
        } else {
            src
        }

        val size = minOf(work.width, work.height).coerceAtLeast(1)
        val x = (work.width - size) / 2
        val y = (work.height - size) / 2
        val cropped = if (work.width == work.height && x == 0 && y == 0) {
            work
        } else {
            Bitmap.createBitmap(work, x, y, size, size)
        }
        val scaled = if (cropped.width != targetPx || cropped.height != targetPx) {
            Bitmap.createScaledBitmap(cropped, targetPx, targetPx, true)
        } else {
            cropped
        }
        val result = if (scaled.config == Bitmap.Config.RGB_565) {
            scaled
        } else {
            scaled.copy(Bitmap.Config.RGB_565, false) ?: scaled
        }

        if (work !== src && work !== result && !work.isRecycled) work.recycle()
        if (cropped !== src && cropped !== work && cropped !== result && !cropped.isRecycled) {
            cropped.recycle()
        }
        if (scaled !== src && scaled !== work && scaled !== cropped && scaled !== result && !scaled.isRecycled) {
            scaled.recycle()
        }
        return result
    }

    private fun computeInSampleSize(width: Int, height: Int, target: Int): Int {
        if (width <= 0 || height <= 0 || target <= 0) return 1
        var sample = 1
        val maxDim = maxOf(width, height)
        while (maxDim / (sample * 2) >= target) sample *= 2
        return sample
    }

    private fun copyUriToTempFile(context: Context, sourceUri: Uri, target: File): Boolean {
        return try {
            val input = context.contentResolver.openInputStream(sourceUri) ?: return false
            input.use { stream ->
                FileOutputStream(target).use { out ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_CUSTOM_COVER_BYTES) return false
                        out.write(buffer, 0, read)
                    }
                    out.flush()
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun writeJpegAtomic(target: File, bitmap: Bitmap, quality: Int): Boolean {
        val parent = target.parentFile ?: return false
        if (!parent.isDirectory && !parent.mkdirs()) return false
        val tmp = File(parent, "${target.name}.${tempCounter.incrementAndGet()}.tmp")
        return try {
            FileOutputStream(tmp).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)) {
                    return false
                }
                out.flush()
                out.fd.sync()
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            true
        } catch (_: Exception) {
            runCatching { tmp.delete() }
            false
        }
    }

    private fun thumbFile(context: Context, trackId: String): File =
        File(File(context.cacheDir, "art_thumbs"), "${hashedIdName(trackId)}.jpg")

    private fun legacyThumbFile(context: Context, trackId: String): File =
        File(File(context.cacheDir, "art_thumbs"), "${legacySafeIdName(trackId)}.jpg")

    private fun existingThumbFile(context: Context, trackId: String): File? {
        val primary = thumbFile(context, trackId)
        if (primary.isFile) return primary
        val legacy = legacyThumbFile(context, trackId)
        return legacy.takeIf { it.isFile }
    }

    private fun customCoverFile(context: Context, trackId: String): File =
        File(File(context.filesDir, "custom_covers"), "${hashedIdName(trackId)}.jpg")

    private fun legacyCustomCoverFile(context: Context, trackId: String): File =
        File(File(context.filesDir, "custom_covers"), "${legacySafeIdName(trackId)}.jpg")

    private fun existingCustomCoverFile(context: Context, trackId: String): File? {
        val primary = customCoverFile(context, trackId)
        if (primary.isFile) return primary
        val legacy = legacyCustomCoverFile(context, trackId)
        return legacy.takeIf { it.isFile }
    }

    private fun deleteLegacyFilesIfDistinct(context: Context, trackId: String) {
        val legacyCustom = legacyCustomCoverFile(context, trackId)
        if (legacyCustom.name != customCoverFile(context, trackId).name) {
            runCatching { legacyCustom.delete() }
        }
        val legacyThumb = legacyThumbFile(context, trackId)
        if (legacyThumb.name != thumbFile(context, trackId).name) {
            runCatching { legacyThumb.delete() }
        }
    }

    private fun hashedIdName(trackId: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(trackId.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (byte in digest) {
                val value = byte.toInt() and 0xFF
                append("0123456789abcdef"[value ushr 4])
                append("0123456789abcdef"[value and 0x0F])
            }
        }
    }

    private fun legacySafeIdName(trackId: String): String =
        trackId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
}