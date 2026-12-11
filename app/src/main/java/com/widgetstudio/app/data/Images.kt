package com.widgetstudio.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

/** User images are copied into app storage (downsampled), so widgets never depend on gallery URIs or permissions. */
object Images {
    private const val MAX_DIM = 1600
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private fun file(ctx: Context, name: String): File = File(File(ctx.filesDir, "images").apply { mkdirs() }, name)

    /** Returns null when the file is missing or unreadable; callers fall back gracefully. */
    fun load(ctx: Context, name: String?): Bitmap? {
        if (name.isNullOrBlank()) return null
        cache.get(name)?.let { return it }
        return try {
            BitmapFactory.decodeFile(file(ctx, name).path)?.also { cache.put(name, it) }
        } catch (e: Throwable) {
            null
        }
    }

    fun import(ctx: Context, uri: Uri): String? = try {
        val src = ImageDecoder.createSource(ctx.contentResolver, uri)
        val bmp = ImageDecoder.decodeBitmap(src) { dec, info, _ ->
            dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val m = max(info.size.width, info.size.height)
            if (m > MAX_DIM) {
                val k = MAX_DIM.toFloat() / m
                dec.setTargetSize(
                    (info.size.width * k).toInt().coerceAtLeast(1),
                    (info.size.height * k).toInt().coerceAtLeast(1)
                )
            }
        }
        val name = "img_${UUID.randomUUID().toString().take(12)}.jpg"
        FileOutputStream(file(ctx, name)).use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        name
    } catch (e: Throwable) {
        null
    }
}
