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
        // a câmera salva a foto "deitada" e guarda o giro certo no EXIF: aplica esse giro (e espelhamento) antes de salvar
        val orientation = runCatching {
            android.media.ExifInterface(bytes.inputStream()).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(android.media.ExifInterface.ORIENTATION_NORMAL).let { exif ->
            if (exif != android.media.ExifInterface.ORIENTATION_NORMAL && exif != android.media.ExifInterface.ORIENTATION_UNDEFINED) exif
            else when (mediaStoreDegrees(context, uri)) {   // alguns apps tiram o EXIF e deixam o giro só na galeria
                90 -> android.media.ExifInterface.ORIENTATION_ROTATE_90
                180 -> android.media.ExifInterface.ORIENTATION_ROTATE_180
                270 -> android.media.ExifInterface.ORIENTATION_ROTATE_270
                else -> exif
            }
        }
        val scale = minOf(1f, MAX_STORED_PX.toFloat() / maxOf(bmp.width, bmp.height))
        val m = android.graphics.Matrix().apply {
            postScale(scale, scale)
            when (orientation) {
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                android.media.ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
                android.media.ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(270f); postScale(-1f, 1f) }
            }
        }
        val out = if (m.isIdentity) bmp else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        val dir = File(context.filesDir, "photos").apply { mkdirs() }
        val file = File(dir, "p_${System.nanoTime()}.jpg")
        file.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        file.absolutePath
    }.getOrNull()

    private fun mediaStoreDegrees(context: Context, uri: Uri): Int = runCatching {
        context.contentResolver.query(uri, arrayOf(android.provider.MediaStore.Images.ImageColumns.ORIENTATION), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getInt(0) else 0
        } ?: 0
    }.getOrDefault(0)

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
