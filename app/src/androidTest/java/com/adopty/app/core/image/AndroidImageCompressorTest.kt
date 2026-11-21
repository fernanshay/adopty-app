package com.adopty.app.core.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/** Spec 09 en un dispositivo real: decodificación, orientación EXIF, hilo y errores. */
@RunWith(AndroidJUnit4::class)
class AndroidImageCompressorTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val tasksOnCompressorThread = AtomicInteger()
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread({ tasksOnCompressorThread.incrementAndGet(); runnable.run() }, "compresor-test")
    }
    private lateinit var compressor: AndroidImageCompressor
    private lateinit var dir: File

    @Before
    fun setUp() {
        dir = File(context.cacheDir, "compresor-test").apply { mkdirs() }
        compressor = AndroidImageCompressor(context, executor.asCoroutineDispatcher(), ImageCompressionConfig())
    }

    @After
    fun tearDown() {
        executor.shutdown()
        dir.deleteRecursively()
    }

    @Test
    fun IMG_CA01_fotoDeCamaraDe4000x3000QuedaEn1080x810YLiviana() = runBlocking {
        val uri = writeJpeg("grande.jpg", 4000, 3000)

        val result = compressor.compress(uri)

        assertEquals(1080, result.width)
        assertEquals(810, result.height)
        val decoded = decode(result.bytes)
        assertEquals(1080, decoded.width)
        assertEquals(810, decoded.height)
        assertEquals("image/jpeg", result.mimeType)
        assertTrue("pesa ${result.bytes.size} bytes", result.bytes.size <= 500 * 1024)
    }

    @Test
    fun IMG_CA04_corrigeLaRotacionExifYQuitaLosMetadatos() = runBlocking {
        // Mitad izquierda roja y derecha azul; al rotar 90° a la derecha, el rojo queda arriba.
        val uri = writeJpeg("rotada.jpg", 4000, 3000) { exif ->
            exif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            exif.setLatLong(-12.1211, -77.0297) // Miraflores
        }

        val result = compressor.compress(uri)

        assertEquals(810, result.width)
        assertEquals(1080, result.height)
        val decoded = decode(result.bytes)
        assertTrue("arriba debe ser rojo", isReddish(decoded.getPixel(405, 100)))
        assertTrue("abajo debe ser azul", isBluish(decoded.getPixel(405, 980)))
        val exif = ExifInterface(ByteArrayInputStream(result.bytes))
        assertEquals(
            ExifInterface.ORIENTATION_UNDEFINED,
            exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED),
        )
        assertNull("no debe llevar ubicación GPS", exif.latLong)
    }

    @Test
    fun IMG_CA03_fotoPequenaNoSeAgranda() = runBlocking {
        val result = compressor.compress(writeJpeg("chica.jpg", 800, 600))

        assertEquals(800, result.width)
        assertEquals(600, result.height)
    }

    @Test
    fun IMG_CA07_comprimeEnElDispatcherInyectadoYNoEnElQueLlama() = runBlocking {
        compressor.compress(writeJpeg("hilo.jpg", 1200, 900))

        assertTrue(tasksOnCompressorThread.get() > 0)
    }

    @Test
    fun IMG_CA08_archivoQueNoEsImagenLanzaImageDecodeException() = runBlocking {
        val file = File(dir, "nota.txt").apply { writeText("esto no es una foto") }

        assertThrowsDecode { compressor.compress(Uri.fromFile(file)) }
    }

    @Test
    fun IMG_CA08_archivoInexistenteLanzaImageDecodeException() = runBlocking {
        assertThrowsDecode { compressor.compress(Uri.fromFile(File(dir, "no-existe.jpg"))) }
    }

    private suspend fun assertThrowsDecode(block: suspend () -> Unit) {
        try {
            block()
            fail("Se esperaba ImageDecodeException")
        } catch (expected: ImageDecodeException) {
            // correcto
        }
    }

    private fun writeJpeg(name: String, width: Int, height: Int, editExif: (ExifInterface) -> Unit = {}): Uri {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply {
            drawRect(0f, 0f, width / 2f, height.toFloat(), Paint().apply { color = Color.RED })
            drawRect(width / 2f, 0f, width.toFloat(), height.toFloat(), Paint().apply { color = Color.BLUE })
        }
        val file = File(dir, name)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        bitmap.recycle()
        ExifInterface(file).apply { editExif(this) }.saveAttributes()
        return Uri.fromFile(file)
    }

    private fun decode(bytes: ByteArray): Bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

    private fun isReddish(pixel: Int) = Color.red(pixel) > 200 && Color.blue(pixel) < 60
    private fun isBluish(pixel: Int) = Color.blue(pixel) > 200 && Color.red(pixel) < 60
}
