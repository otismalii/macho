package ke.wulfzzbyte.machoplus.core.vision

import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.security.MessageDigest

internal object NativeMirage {
    init { System.loadLibrary("macho_jni") }
    external fun nativeRuntimeAvailable(): Boolean
    external fun nativeLoadModel(modelPath: String): String
    external fun nativeDescribeRgb(rgb24: ByteArray, width: Int, height: Int, optionsJson: String, language: String, keywords: String): String
}

internal class MirageEngine(private val context: Context) {
    private val mutex = Mutex()
    private var loadedPath: String? = null

    suspend fun analyseStockPhoto(bitmap: Bitmap): String = withContext(Dispatchers.Default) {
        mutex.withLock {
            check(NativeMirage.nativeRuntimeAvailable()) { "Cactus runtime not linked. See docs/RUNTIME_INTEGRATION.md." }
            val model = ModelAssetInstaller.install(context)
            if (loadedPath != model.absolutePath) {
                val result = NativeMirage.nativeLoadModel(model.absolutePath)
                check(result == "OK") { "Mirage model load failed: " + result }
                loadedPath = model.absolutePath
            }
            val options = """{"sections":["objects","text"],"fields":["bbox","score"],"max_objects":80,"max_text_lines":80}"""
            NativeMirage.nativeDescribeRgb(bitmap.toRgb24(), bitmap.width, bitmap.height, options, "en", "")
        }
    }
}

internal object ModelAssetInstaller {
    private const val ASSET_PATH = "models/mirage.cact"
    private const val SHA256 = "4249a0f7515272ff76b9414bec17d7e7daf84b15b66c7fb4f17fce1e66f9f237"

    fun install(context: Context): File {
        val directory = File(context.filesDir, "models").apply { mkdirs() }
        val destination = File(directory, "mirage.cact")
        if (destination.exists() && digest(destination) == SHA256) return destination
        destination.delete()
        val temp = File(directory, "mirage.cact.part")
        try {
            context.assets.open(ASSET_PATH).use { input -> temp.outputStream().use { input.copyTo(it) } }
        } catch (error: FileNotFoundException) {
            temp.delete()
            throw FileNotFoundException("Embedded Mirage model missing. Run scripts/fetch_mirage_model.sh and rebuild.")
        }
        if (digest(temp) != SHA256) {
            temp.delete()
            throw SecurityException("Mirage model checksum mismatch; refusing to load it.")
        }
        check(temp.renameTo(destination)) { "Unable to move verified Mirage model into app-private storage." }
        return destination
    }

    private fun digest(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) { val n = input.read(buffer); if (n < 0) break; md.update(buffer, 0, n) }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}

private fun Bitmap.toRgb24(): ByteArray {
    require(width > 0 && height > 0) { "Image dimensions must be positive." }
    val argb = IntArray(width * height)
    getPixels(argb, 0, width, 0, 0, width, height)
    val rgb = ByteArray(width * height * 3)
    var p = 0
    for (pixel in argb) {
        rgb[p++] = ((pixel shr 16) and 0xff).toByte()
        rgb[p++] = ((pixel shr 8) and 0xff).toByte()
        rgb[p++] = (pixel and 0xff).toByte()
    }
    return rgb
}
