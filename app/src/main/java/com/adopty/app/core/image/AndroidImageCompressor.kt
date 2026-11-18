package com.adopty.app.core.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * Implementación con `BitmapFactory` + `ExifInterface` (spec 09). No usa `ImageDecoder` porque
 * `minSdk = 26` y esa API es 28+.
 *
 * Pasos: leer dimensiones → leer orientación EXIF → decodificar con submuestreo → escalar al tamaño
 * final → rotar → codificar en JPEG (sin EXIF) bajando la calidad si hace falta.
 */
class AndroidImageCompressor(
    private val context: Context,
    private val dispatcher: CoroutineDispatcher,
    private val config: ImageCompressionConfig,
) : ImageCompressor {

    private val calculator = ImageResizeCalculator(config.maxDimensionPx)
    private val qualityStrategy = JpegQualityStrategy(config)

    override suspend fun compress(uri: Uri): CompressedImage = withContext(dispatcher) {
        val source = readSize(uri)
        val orientation = readOrientation(uri)
        val decoded = decodeSampled(uri, calculator.inSampleSize(source))

        // El tamaño final se calcula sobre la foto ya orientada (vertical u horizontal).
        val oriented = if (orientation.swapsSides) ImageSize(source.height, source.width) else source
        val target = calculator.targetSize(oriented)
        val beforeRotation = if (orientation.swapsSides) ImageSize(target.height, target.width) else target

        val scaled = decoded.scaleTo(beforeRotation)
        val final = scaled.applyOrientation(orientation)
        try {
            // Bitmap.compress no escribe EXIF: la foto sale sin orientación ni GPS.
            val jpeg = qualityStrategy.encode { quality -> final.toJpeg(quality) }
            CompressedImage(jpeg.bytes, final.width, final.height, jpeg.quality)
        } finally {
            final.recycle()
        }
    }

    private fun readSize(uri: Uri): ImageSize {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(uri).use { BitmapFactory.decodeStream(it, null, options) }
        if (options.outWidth <= 0 || options.outHeight <= 0) throw ImageDecodeException("No es una imagen: $uri")
        return ImageSize(options.outWidth, options.outHeight)
    }

    /** Si el EXIF no se puede leer, se asume que la foto ya viene derecha. */
    private fun readOrientation(uri: Uri): Orientation = try {
        open(uri).use { stream ->
            val exif = ExifInterface(stream)
            Orientation(exif.rotationDegrees, exif.isFlipped)
        }
    } catch (e: IOException) {
        Orientation(0, false)
    }

    private fun decodeSampled(uri: Uri, sampleSize: Int): Bitmap {
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return open(uri).use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw ImageDecodeException("No se pudo decodificar: $uri")
    }

    private fun open(uri: Uri): InputStream = try {
        context.contentResolver.openInputStream(uri)
    } catch (e: IOException) {
        throw ImageDecodeException("No se pudo abrir: $uri", e)
    } catch (e: SecurityException) {
        throw ImageDecodeException("Sin permiso para leer: $uri", e)
    } ?: throw ImageDecodeException("No se pudo abrir: $uri")

    private fun Bitmap.scaleTo(size: ImageSize): Bitmap {
        if (width == size.width && height == size.height) return this
        return Bitmap.createScaledBitmap(this, size.width, size.height, true).also { recycle() }
    }

    private fun Bitmap.applyOrientation(orientation: Orientation): Bitmap {
        if (orientation.degrees == 0 && !orientation.flipped) return this
        // Primero rotar y después reflejar: así quedan bien TRANSPOSE (90° + espejo) y TRANSVERSE (270° + espejo).
        val matrix = Matrix().apply {
            postRotate(orientation.degrees.toFloat())
            if (orientation.flipped) postScale(-1f, 1f)
        }
        return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true).also { if (it !== this) recycle() }
    }

    private fun Bitmap.toJpeg(quality: Int): ByteArray =
        ByteArrayOutputStream().use { out ->
            compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.toByteArray()
        }

    private data class Orientation(val degrees: Int, val flipped: Boolean) {
        val swapsSides: Boolean get() = degrees % 180 != 0
    }
}
