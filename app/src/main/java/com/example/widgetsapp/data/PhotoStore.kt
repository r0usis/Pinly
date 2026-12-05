package com.example.widgetsapp.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File

/** Fotos escolhidas pelo usuário são copiadas (reduzidas) para o armazenamento do app: o launcher não tem acesso às URIs originais. */
object PhotoStore {
    private const val MAX_STORED_PX = 1000
    private val cache = object : android.util.LruCache<String, Bitmap>(6) {}

    fun importUri(context: Context, uri: Uri): String? = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_STORED_PX * 2) sample *= 2
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null
        val scale = MAX_STORED_PX.toFloat() / maxOf(bmp.width, bmp.height)
        val out = if (scale < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true) else bmp
        val dir = File(context.filesDir, "photos").apply { mkdirs() }
        val file = File(dir, "p_${System.nanoTime()}.jpg")
        file.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        file.absolutePath
    }.getOrNull()

    fun load(path: String?): Bitmap? {
        if (path.isNullOrEmpty()) return null
        cache.get(path)?.let { return it }
        val bmp = runCatching { BitmapFactory.decodeFile(path) }.getOrNull() ?: return null
        cache.put(path, bmp)
        return bmp
    }

    fun delete(path: String) {
        runCatching { File(path).delete() }
        cache.remove(path)
    }
}
