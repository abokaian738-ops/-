package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import java.io.ByteArrayOutputStream

object BarcodeGenerator {

    fun generateBarcodeBitmap(
        content: String,
        format: BarcodeFormat = BarcodeFormat.CODE_128,
        width: Int = 640,
        height: Int = 180
    ): Bitmap? {
        val clean = content.trim()
        if (clean.isBlank()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 1
            )
            val matrix: BitMatrix = MultiFormatWriter().encode(clean, format, width, height, hints)
            val w = matrix.width
            val h = matrix.height
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                val offset = y * w
                for (x in 0 until w) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, w, 0, 0, w, h)
            }
        }.getOrNull()
    }

    fun generateCode128ImageBitmap(content: String, width: Int = 640, height: Int = 160): ImageBitmap? =
        generateBarcodeBitmap(content, BarcodeFormat.CODE_128, width, height)?.asImageBitmap()

    fun generateQrImageBitmap(content: String, size: Int = 360): ImageBitmap? =
        generateBarcodeBitmap(content, BarcodeFormat.QR_CODE, size, size)?.asImageBitmap()

    fun toBase64PngDataUrl(
        content: String,
        format: BarcodeFormat = BarcodeFormat.CODE_128,
        width: Int = 520,
        height: Int = 140
    ): String {
        val bmp = generateBarcodeBitmap(content, format, width, height) ?: return ""
        return runCatching {
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            "data:image/png;base64,$b64"
        }.getOrDefault("")
    }
}
