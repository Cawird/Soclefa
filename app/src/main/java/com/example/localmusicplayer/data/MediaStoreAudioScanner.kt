package com.example.localmusicplayer.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.example.localmusicplayer.model.AudioTrack
import com.example.localmusicplayer.model.formatTrackTitle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

object MediaStoreAudioScanner {

    private const val MIN_NON_MUSIC_DURATION_MS = 15_000L

    suspend fun scanDeviceAudio(
        context: Context,
        includeNonMusicAudio: Boolean,
        unknownArtist: String,
    ): List<AudioTrack> = withContext(Dispatchers.IO) {
        val resolver = context.applicationContext.contentResolver
        val includeRelativePath = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            if (includeRelativePath) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        val selection = if (includeNonMusicAudio) {
            "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR " +
                "(${MediaStore.Audio.Media.DURATION} >= ? AND " +
                "${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND " +
                "${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 AND " +
                "${MediaStore.Audio.Media.IS_ALARM} = 0))"
        } else {
            "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        }

        val selectionArgs = if (includeNonMusicAudio) {
            arrayOf(MIN_NON_MUSIC_DURATION_MS.toString())
        } else {
            null
        }

        val tracks = mutableListOf<AudioTrack>()

        try {
            resolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleIdx = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistIdx = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumIdx = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val displayNameIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val durationIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val sizeIdx = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val mimeIdx = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val dateIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                val relPathIdx = if (includeRelativePath) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    -1
                }

                while (cursor.moveToNext()) {
                    currentCoroutineContext().ensureActive()

                    val id = cursor.getLong(idIdx)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id,
                    )
                    val displayName = if (displayNameIdx >= 0) {
                        cursor.getString(displayNameIdx).orEmpty()
                    } else {
                        ""
                    }
                    val rawTitle = if (titleIdx >= 0) cursor.getString(titleIdx) else null
                    val rawArtist = if (artistIdx >= 0) cursor.getString(artistIdx) else null
                    val rawAlbum = if (albumIdx >= 0) cursor.getString(albumIdx) else null
                    val durationMs = if (durationIdx >= 0 && !cursor.isNull(durationIdx)) {
                        cursor.getLong(durationIdx).coerceAtLeast(0L)
                    } else {
                        0L
                    }
                    val sizeBytes = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        cursor.getLong(sizeIdx).takeIf { it >= 0L }
                    } else {
                        null
                    }
                    val mimeType = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                    val dateAdded = if (dateIdx >= 0 && !cursor.isNull(dateIdx)) {
                        cursor.getLong(dateIdx)
                    } else {
                        0L
                    }
                    val relativeFolder = if (relPathIdx >= 0) {
                        cursor.getString(relPathIdx).orEmpty().trimEnd('/')
                    } else {
                        ""
                    }

                    val formattedTitle = formatTrackTitle(rawTitle, displayName, id.toString())
                    val (artist, title) = splitArtistAndTitle(
                        rawTitle = formattedTitle,
                        rawArtist = rawArtist,
                        unknownArtist = unknownArtist,
                    )
                    val album = cleanNullableTag(rawAlbum)

                    tracks.add(
                        AudioTrack(
                            id = "ms:$id",
                            uri = contentUri,
                            title = title,
                            artist = artist,
                            album = album,
                            displayName = displayName.ifBlank { title },
                            relativeFolder = relativeFolder,
                            durationMs = durationMs,
                            sizeBytes = sizeBytes,
                            dateAddedSec = dateAdded,
                            mimeType = mimeType,
                            isFromSaf = false,
                        ),
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            return@withContext emptyList()
        }

        tracks
    }

    private fun splitArtistAndTitle(
        rawTitle: String,
        rawArtist: String?,
        unknownArtist: String,
    ): Pair<String, String> {
        val cleanArtist = rawArtist?.trim()?.takeIf {
            it.isNotEmpty() && it != MediaStore.UNKNOWN_STRING && it != "<unknown>"
        }
        if (cleanArtist != null) return cleanArtist to rawTitle

        val dashIdx = rawTitle.indexOf(" - ")
        if (dashIdx > 0 && dashIdx + 3 < rawTitle.length) {
            val parsedArtist = rawTitle.substring(0, dashIdx).trim()
            val parsedTitle = rawTitle.substring(dashIdx + 3).trim()
            if (parsedArtist.isNotEmpty() && parsedTitle.isNotEmpty()) {
                return parsedArtist to parsedTitle
            }
        }
        return unknownArtist to rawTitle
    }

    private fun cleanNullableTag(raw: String?): String {
        val candidate = raw?.trim()
        return if (candidate.isNullOrEmpty() || candidate == MediaStore.UNKNOWN_STRING) "" else candidate
    }
}
