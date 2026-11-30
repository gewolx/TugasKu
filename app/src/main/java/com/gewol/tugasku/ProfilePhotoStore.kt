package com.gewol.tugasku

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Menyimpan foto profil pilihan pengguna secara lokal dan per akun.
 *
 * Foto tidak dikirim ke server milik aplikasi. Berkas sumber dibatasi 10 MB,
 * lalu dipotong kotak dan dikompres menjadi 256x256 px JPEG agar ringan
 * untuk avatar. Batas hasil simpan dijaga di bawah 256 KB.
 */
object ProfilePhotoStore {
    const val MAX_SOURCE_BYTES = 10L * 1024 * 1024

    private const val DIR = "profile"
    private const val AVATAR_SIZE = 256
    private const val DECODED_SIDE = 1024
    private const val MAX_AVATAR_BYTES = 256 * 1024
    private const val JPEG_QUALITY = 85

    enum class Problem { TOO_LARGE, INVALID, SAVE_FAILED }

    class ProblemException(val problem: Problem) : Exception(problem.name)

    /** Path avatar akun yang sedang masuk. Firebase UID dipakai bila ada. */
    fun currentPath(context: Context): String {
        val dir = File(context.filesDir, DIR)
        return File(dir, "avatar_${accountKey(context)}.jpg").absolutePath
    }

    fun has(context: Context): Boolean = File(currentPath(context)).isFile

    fun remove(context: Context) {
        runCatching { File(currentPath(context)).delete() }
    }

    fun createCameraUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        dir.listFiles()?.forEach { file ->
            if (file.isFile && System.currentTimeMillis() - file.lastModified() > 24 * 60 * 60_000L) {
                file.delete()
            }
        }
        val file = File(dir, "profile_capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
    }

    suspend fun save(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        val reportedSize = querySize(context, uri)
        if (reportedSize > MAX_SOURCE_BYTES) throw ProblemException(Problem.TOO_LARGE)

        val bytes = try {
            encodeAvatar(context, uri)
        } catch (e: ProblemException) {
            throw e
        } catch (ignored: Exception) {
            throw ProblemException(Problem.INVALID)
        }

        val target = File(currentPath(context))
        val dir = target.parentFile ?: throw ProblemException(Problem.SAVE_FAILED)
        // Folder "profile" belum pernah dibuat; tanpa ini outputStream() gagal
        // dan pengguna hanya melihat toast "Gagal menyimpan foto".
        if (!dir.isDirectory && !dir.mkdirs() && !dir.isDirectory) {
            throw ProblemException(Problem.SAVE_FAILED)
        }
        val temp = File(dir, "${target.name}.tmp")
        try {
            temp.outputStream().use { it.write(bytes) }
            val moved = temp.renameTo(target) || run {
                target.delete()
                temp.renameTo(target)
            }
            if (!moved) throw ProblemException(Problem.SAVE_FAILED)
        } catch (e: ProblemException) {
            throw e
        } catch (_: Exception) {
            throw ProblemException(Problem.SAVE_FAILED)
        } finally {
            temp.delete()
        }
    }

    private fun querySize(context: Context, uri: Uri): Long = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (index >= 0) cursor.getLong(index) else 0L
            } else {
                0L
            }
        } ?: 0L
    }.getOrDefault(0L)

    private fun encodeAvatar(context: Context, uri: Uri): ByteArray {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE)
            val longestSide = maxOf(info.size.width, info.size.height)
            val sample = (longestSide / DECODED_SIDE).coerceAtLeast(1)
            decoder.setTargetSampleSize(sample)
        }

        val side = minOf(decoded.width, decoded.height)
        if (side <= 0) throw ProblemException(Problem.INVALID)

        val square = Bitmap.createBitmap(
            decoded,
            (decoded.width - side) / 2,
            (decoded.height - side) / 2,
            side,
            side
        )
        val avatar = Bitmap.createScaledBitmap(square, AVATAR_SIZE, AVATAR_SIZE, true)
        val opaque = avatar.takeUnless { it.hasAlpha() } ?: Bitmap.createBitmap(
            AVATAR_SIZE,
            AVATAR_SIZE,
            Bitmap.Config.ARGB_8888
        ).apply {
            val canvas = Canvas(this)
            canvas.drawColor(Color.WHITE)
            canvas.drawBitmap(avatar, 0f, 0f, null)
        }
        return compress(opaque)
    }

    private fun compress(bitmap: Bitmap): ByteArray {
        var quality = JPEG_QUALITY
        while (quality >= 65) {
            val bytes = ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                out.toByteArray()
            }
            if (bytes.size <= MAX_AVATAR_BYTES) return bytes
            quality -= 10
        }
        // JPEG sangat kecil untuk 256 px, tetapi ini menjaga batas jika foto sangat berisik.
        val smaller = Bitmap.createScaledBitmap(bitmap, 192, 192, true)
        return ByteArrayOutputStream().use { out ->
            smaller.compress(Bitmap.CompressFormat.JPEG, 70, out)
            out.toByteArray()
        }
    }

    private fun accountKey(context: Context): String {
        val uid = SessionStore.firebaseUid(context)
        val raw = if (uid.isNotBlank()) "uid_$uid" else "email_${SessionStore.email(context)}"
        return raw.replace(Regex("[^A-Za-z0-9_-]"), "_").take(80)
    }
}
