package com.example.localmusicplayer.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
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
import java.util.Collections
import android.net.Uri

object AlbumArtLoader {
    private const val TARGET_PX = 256
    private const val FULL_SIZE_PX = 720
    private const val MAX_MEMORY_BYTES = 16 * 1024 * 1024
    private val decodeSemaphore = Semaphore(permits = 2)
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
        val appContext = context.applicationContext
        customCoverFile(appContext, trackId).takeIf { it.exists() }?.let { custom ->
            withContext(Dispatchers.IO) {
                decodeSemaphore.withPermit {
                    memoryCache.get(trackId)?.let { return@withPermit it }
                    decodeFileScaled(custom, TARGET_PX)?.let { bmp ->
                        val square = centerCropSquare(bmp, TARGET_PX)
                        if (bmp !== square) bmp.recycle()
                        memoryCache.put(trackId, square)
                        return@withPermit square
                    }
                }
            }?.let { return it }
        }
        if (trackId in noArtIds) return null
        return withContext(Dispatchers.IO) {
            decodeSemaphore.withPermit {
                memoryCache.get(trackId)?.let { return@withPermit it }
                customCoverFile(appContext, trackId).takeIf { it.exists() }?.let { custom ->
                    decodeFileScaled(custom, TARGET_PX)?.let { bmp ->
                        val square = centerCropSquare(bmp, TARGET_PX)
                        if (bmp !== square) bmp.recycle()
                        memoryCache.put(trackId, square)
                        return@withPermit square
                    }
                }
                if (trackId in noArtIds) return@withPermit null
                val diskFile = thumbFile(appContext, trackId)
                if (diskFile.exists()) {
                    decodeFileScaled(diskFile)?.let { bmp ->
                        memoryCache.put(trackId, bmp)
                        return@withPermit bmp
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
                    saveThumb(diskFile, extracted)
                    memoryCache.put(trackId, extracted)
                    extracted
                }
            }
        }
    }

    suspend fun loadFull(context: Context, trackId: String, uri: Uri, isFromSaf: Boolean): Bitmap? =
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            customCoverFile(appContext, trackId).takeIf { it.exists() }?.let { custom ->
                decodeFileScaled(custom, FULL_SIZE_PX)?.let { bmp ->
                    val square = centerCropSquare(bmp, FULL_SIZE_PX)
                    if (bmp !== square) bmp.recycle()
                    return@withContext square
                }
            }
            val thumbnail = try {
                if (!isFromSaf && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    try {
                        appContext.contentResolver.loadThumbnail(
                            uri,
                            Size(FULL_SIZE_PX, FULL_SIZE_PX),
                            null,
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            val full = thumbnail?.let { centerCropSquare(it) }
                ?: try {
                    loadEmbeddedFull(appContext, uri)?.let { centerCropSquare(it) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    getCached(trackId)?.let { centerCropSquare(it) }
                } ?: getCached(trackId)?.let { centerCropSquare(it) }
            full
        }

    private fun loadEmbeddedFull(context: Context, uri: Uri): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val bytes = retriever.embeddedPicture ?: return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val options = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, FULL_SIZE_PX)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractBitmap(context: Context, uri: Uri, isFromSaf: Boolean): Bitmap? {
        if (!isFromSaf && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val fastThumb = runCatching {
                context.contentResolver.loadThumbnail(uri, Size(TARGET_PX, TARGET_PX), null)
            }.getOrNull()
            if (fastThumb != null) return toCompactRgb565(fastThumb)
        }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val bytes = retriever.embeddedPicture ?: return null
            decodeBytesScaled(bytes)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun decodeBytesScaled(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, TARGET_PX)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun decodeFileScaled(file: File): Bitmap? =
        BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        })

    private fun decodeFileScaled(file: File, targetPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }

    private fun toCompactRgb565(src: Bitmap): Bitmap {
        return centerCropSquare(src, TARGET_PX)
    }

    private fun centerCropSquare(src: Bitmap, targetPx: Int = FULL_SIZE_PX): Bitmap {
        val size = minOf(src.width, src.height).coerceAtLeast(1)
        val x = (src.width - size) / 2
        val y = (src.height - size) / 2
        val square = Bitmap.createBitmap(src, x, y, size, size)
        val scaled = if (square.width != targetPx || square.height != targetPx) {
            Bitmap.createScaledBitmap(square, targetPx, targetPx, true)
        } else {
            square
        }
        val result = if (scaled.config == Bitmap.Config.RGB_565) scaled
        else scaled.copy(Bitmap.Config.RGB_565, false)
        if (square !== src && square !== scaled) square.recycle()
        if (scaled !== src && scaled !== square && scaled !== result) scaled.recycle()
        return result
    }

    private fun computeInSampleSize(width: Int, height: Int, target: Int): Int {
        var sample = 1
        val maxDim = maxOf(width, height)
        while (maxDim / (sample * 2) >= target) sample *= 2
        return sample
    }

    private fun thumbFile(context: Context, trackId: String): File {
        val dir = File(context.cacheDir, "art_thumbs")
        if (!dir.exists()) dir.mkdirs()
        val safeName = safeIdName(trackId)
        return File(dir, "$safeName.jpg")
    }

    private fun saveThumb(file: File, bitmap: Bitmap) {
        runCatching {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
        }
    }

    private fun safeIdName(trackId: String): String =
        trackId.replace(Regex("[^a-zA-Z0-9_-]"), "_")

    private fun customCoverFile(context: Context, trackId: String): File {
        val dir = File(context.applicationContext.filesDir, "custom_covers")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${safeIdName(trackId)}.jpg")
    }

    suspend fun saveCustomCover(context: Context, trackId: String, sourceUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val bytes = runCatching {
                appContext.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
            }.getOrNull() ?: return@withContext false

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, 720)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                ?: return@withContext false

            val fullSquare = centerCropSquare(decoded, FULL_SIZE_PX)
            if (decoded !== fullSquare) decoded.recycle()
            val thumbSquare = centerCropSquare(fullSquare, TARGET_PX)

            runCatching {
                FileOutputStream(customCoverFile(appContext, trackId)).use { out ->
                    fullSquare.compress(Bitmap.CompressFormat.JPEG, 88, out)
                }
                saveThumb(thumbFile(appContext, trackId), thumbSquare)
                noArtIds.remove(trackId)
                memoryCache.put(trackId, thumbSquare)
                if (fullSquare !== thumbSquare) fullSquare.recycle()
                true
            }.getOrDefault(false)
        }

    suspend fun removeCustomCover(context: Context, trackId: String) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        customCoverFile(appContext, trackId).delete()
        thumbFile(appContext, trackId).delete()
        memoryCache.remove(trackId)
        noArtIds.remove(trackId)
    }
}
