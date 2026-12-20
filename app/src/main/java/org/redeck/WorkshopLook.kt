package org.redeck

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.ByteArrayInputStream
import android.util.Base64
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream

enum class ShellColor(val label: String, val argb: Long?) {
    Standard("Theme default", null), Cobalt("Cobalt", 0xFF1644D6), Cherry("Cherry", 0xFFB82E48),
    Jade("Jade", 0xFF16846D), Violet("Violet", 0xFF6348A3), Slate("Slate", 0xFF384457);

    companion object {
        fun read(value: String?) = entries.firstOrNull { it.name == value } ?: Standard
    }
}

enum class CoverCrop(val label: String, val zoom: Float) {
    Fill("Fill", 1f), Fit("Fit entire cover", 1f), Close("Center crop 125%", 1.25f), Tight("Center crop 150%", 1.5f);

    companion object {
        fun read(value: String?) = entries.firstOrNull { it.name == value } ?: Fill
    }
}

data class WorkshopLook(val shell: ShellColor, val crop: CoverCrop, val cover: ByteArray? = null)

internal object LookFile {
    const val maxCover = 6 * 1024 * 1024
    const val maxFile = 9 * 1024 * 1024

    fun readBytes(input: InputStream, max: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            require(output.size() + n <= max)
            output.write(buffer, 0, n)
        }
        return output.toByteArray()
    }

    fun validateCover(bytes: ByteArray): ByteArray {
        require(bytes.size in 1..maxCover)
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        require(options.outMimeType in setOf("image/png", "image/jpeg", "image/webp"))
        require(options.outWidth in 1..8192 && options.outHeight in 1..8192)
        options.inSampleSize = (maxOf(options.outWidth, options.outHeight) / 128).coerceAtLeast(1)
        options.inJustDecodeBounds = false
        requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)).recycle()
        return bytes
    }

    fun decode(input: InputStream): WorkshopLook {
        val json = JSONObject(readBytes(input, maxFile).decodeToString(throwOnInvalidSequence = true))
        require(json.getString("format") == "redeck-look" && json.getInt("version") == 1)
        val shell = ShellColor.valueOf(json.getString("shell"))
        val crop = CoverCrop.valueOf(json.getString("crop"))
        val cover = if (json.isNull("cover")) null else validateCover(Base64.decode(json.getString("cover"), Base64.NO_WRAP))
        return WorkshopLook(shell, crop, cover)
    }

    // Pack only the pixels, never a source file's GPS or other EXIF metadata.
    private fun normalizedCover(bytes: ByteArray): ByteArray {
        validateCover(bytes)
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        val max = maxOf(options.outWidth, options.outHeight)
        var sample = 1
        while ((max + sample - 1) / sample > 1024) sample *= 2
        options.inSampleSize = sample
        options.inJustDecodeBounds = false
        val source = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options))
        var rotated = source
        try {
            val orientation = runCatching {
                ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            val matrix = Matrix().apply {
                when (orientation) {
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
                    ExifInterface.ORIENTATION_TRANSPOSE -> { setRotate(90f); postScale(-1f, 1f) }
                    ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
                    ExifInterface.ORIENTATION_TRANSVERSE -> { setRotate(-90f); postScale(-1f, 1f) }
                    ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(-90f)
                }
            }
            if (!matrix.isIdentity) rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
            return ByteArrayOutputStream().use {
                require(rotated.compress(Bitmap.CompressFormat.PNG, 100, it))
                it.toByteArray().also { png -> require(png.size <= maxCover) }
            }
        } finally {
            if (rotated !== source) rotated.recycle()
            source.recycle()
        }
    }

    fun encode(look: WorkshopLook): ByteArray {
        val json = JSONObject().put("format", "redeck-look").put("version", 1)
            .put("shell", look.shell.name).put("crop", look.crop.name)
        look.cover?.let { json.put("cover", Base64.encodeToString(normalizedCover(it), Base64.NO_WRAP)) }
        return json.toString().encodeToByteArray()
    }
}
