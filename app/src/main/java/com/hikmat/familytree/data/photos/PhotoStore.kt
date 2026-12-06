package com.hikmat.familytree.data.photos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.util.UUID
import kotlin.math.max

/**
 * Stores profile photos as small JPEGs in the app's private files directory. Photos are copied
 * (never referenced by their original Uri, which expires) and downscaled to keep the app light.
 */
class PhotoStore(context: Context) {

    private val appContext = context.applicationContext
    private val dir: File get() = File(appContext.filesDir, "photos").apply { mkdirs() }

    /**
     * Copies, rotates upright and downscales the picked image. Returns the stored *file name*
     * (not an absolute path, so it still resolves after a backup is restored on a new phone).
     */
    fun importPhoto(uri: Uri, maxSide: Int = 640): String? {
        val resolver = appContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null

        val rotation = runCatching {
            resolver.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0
        }.getOrDefault(0)

        val scale = maxSide.toFloat() / max(decoded.width, decoded.height)
        val matrix = Matrix().apply {
            if (scale < 1f) postScale(scale, scale)
            if (rotation != 0) postRotate(rotation.toFloat())
        }
        val finalBitmap = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        val file = File(dir, "${UUID.randomUUID()}.jpg")
        file.outputStream().use { finalBitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        if (finalBitmap !== decoded) decoded.recycle()
        finalBitmap.recycle()
        return file.name
    }

    /** Deletes stored photos that no record points at any more. */
    fun deleteOrphans(inUse: Set<String>) {
        dir.listFiles()?.forEach { f -> if (f.name !in inUse) f.delete() }
    }

    companion object {
        /** Decodes a stored photo for display; null if missing. */
        fun load(context: Context, name: String?, maxSide: Int = 256): Bitmap? {
            if (name.isNullOrBlank()) return null
            val f = File(File(context.applicationContext.filesDir, "photos"), File(name).name)
            if (!f.exists()) return null
            val path = f.absolutePath
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
            return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }
}
