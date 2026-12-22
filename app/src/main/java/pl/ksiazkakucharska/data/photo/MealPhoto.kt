package pl.ksiazkakucharska.data.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File

internal class MealPhoto(val preview: Bitmap) {
    // Re-encode pixels only; do not pass through the original file, GPS or other EXIF tags.
    fun jpeg(): ByteArray = ByteArrayOutputStream().use {
        check(preview.compress(Bitmap.CompressFormat.JPEG, 85, it))
        it.toByteArray()
    }

    companion object {
        private const val EDGE = 1280
        private fun directory(context: Context) = File(context.cacheDir, "meal-capture")

        fun prepareCamera(context: Context): Uri {
            val folder = directory(context)
            check(folder.isDirectory || folder.mkdirs())
            // Clean interrupted captures after a process death.
            folder.listFiles()?.filter { it.isFile && it.name.startsWith("photo-") }?.forEach { it.delete() }
            val file = File.createTempFile("photo-", ".jpg", folder)
            return FileProvider.getUriForFile(context, context.packageName + ".photo", file)
        }

        fun discardCameraFile(context: Context, uri: Uri) {
            if (uri.authority == context.packageName + ".photo") {
                runCatching { context.contentResolver.delete(uri, null, null) }
            }
        }

        fun read(context: Context, uri: Uri): MealPhoto {
            require(uri.scheme == "content")
            fun open() = requireNotNull(context.contentResolver.openInputStream(uri))
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            open().use { BitmapFactory.decodeStream(it, null, options) }
            val longest = maxOf(options.outWidth, options.outHeight)
            require(longest in 1..65536 && minOf(options.outWidth, options.outHeight) > 0)
            val orientation = runCatching {
                open().use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }
            }.getOrDefault(1)
            options.inJustDecodeBounds = false
            options.inSampleSize = 1
            while (longest / options.inSampleSize > EDGE * 3 / 2) options.inSampleSize *= 2
            val bitmap = requireNotNull(open().use { BitmapFactory.decodeStream(it, null, options) })
            val scale = (EDGE.toFloat() / maxOf(bitmap.width, bitmap.height)).coerceAtMost(1f)
            val matrix = Matrix().apply {
                setScale(scale, scale)
                when (orientation) {
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                    ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                    ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(-90f)
                    ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
                    ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(90f); postScale(1f, -1f) }
                }
            }
            val preview = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (preview !== bitmap) bitmap.recycle()
            return MealPhoto(preview)
        }
    }
}
