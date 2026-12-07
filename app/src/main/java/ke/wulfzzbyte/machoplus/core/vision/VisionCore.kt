package ke.wulfzzbyte.machoplus.core.vision

import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.security.MessageDigest
import java.io.File

internal object NativeMirage {
    init { System.loadLibrary("macho_jni") }

    external fun nativeRuntimeAvailable(): Boolean
    external fun nativeLoadModel(modelPath: String): String
    external fun nativeDescribeRgb(
        rgb24: ByteArray,
        width: Int,
        height: Int,
        optionsJson: String,
        language: String,
        keywords: String
    ): String
}

internal class MirageEngine(private val context: Context) {
    private val mutex = Mutex()
    private var loadedPath: String? = null

    suspend fun analyseStockPhoto(bitmap: Bitmap): String = withContext(Dispatchers.Default) {
        mutex.withLock {
            check(NativeMirage.nativeRuntimeAvailable()) {
                "Cactus runtime is not linked. Run scripts/fetch_mirage_assets.sh and rebuild."
            }
            val model = ModelAssetInstaller.install(context)
            if (loadedPath != model.absolutePath) {
                val result = NativeMirage.nativeLoadModel(model.absolutePath)
                check(result == "OK") { "Mirage model load failed: $result" }
                loadedPath = model.absolutePath
            }

            val inferenceBitmap = ImageFiles.forInference(bitmap)
            try {
                val options = """{"sections":["objects","text"],"fields":["bbox","score","description"],"max_objects":40,"max_text_lines":40,"max_tokens":768}"""
                NativeMirage.nativeDescribeRgb(
                    inferenceBitmap.toRgb24(),
                    inferenceBitmap.width,
                    inferenceBitmap.height,
                    options,
                    "en",
                    ""
                )
            } finally {
                if (inferenceBitmap !== bitmap) inferenceBitmap.recycle()
            }
        }
    }
}

internal object ModelAssetInstaller {
    private const val ASSET_PATH = "models/mirage.cact"
    private const val SHA256 = "4249a0f7515272ff76b9414bec17d7e7daf84b15b66c7fb4f17fce1e66f9f237"

    fun install(context: Context): File {
        val directory = File(context.filesDir, "models")
        check(directory.mkdirs() || directory.exists()) { "Unable to create private model storage." }
        val destination = File(directory, "mirage.cact")
        if (destination.exists() && digest(destination) == SHA256) return destination

        destination.delete()
        val temporary = File(directory, "mirage.cact.part")
        try {
            context.assets.open(ASSET_PATH).use { input ->
                temporary.outputStream().use { output -> input.copyTo(output) }
            }
        } catch (error: FileNotFoundException) {
            temporary.delete()
            throw FileNotFoundException(
                "Embedded Mirage weights are missing. Run scripts/fetch_mirage_assets.sh before building."
            )
        }

        if (digest(temporary) != SHA256) {
            temporary.delete()
            throw SecurityException("Mirage model SHA-256 mismatch; refusing to load it.")
        }
        check(temporary.renameTo(destination)) {
            "Could not move the verified Mirage model into app-private storage."
        }
        return destination
    }

    private fun digest(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                md.update(buffer, 0, count)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}

private fun Bitmap.toRgb24(): ByteArray {
    require(width > 0 && height > 0) { "Image dimensions must be positive." }
    val argb = IntArray(width * height)
    getPixels(argb, 0, width, 0, 0, width, height)
    val rgb = ByteArray(width * height * 3)
    var offset = 0
    for (pixel in argb) {
        rgb[offset++] = ((pixel shr 16) and 0xff).toByte()
        rgb[offset++] = ((pixel shr 8) and 0xff).toByte()
        rgb[offset++] = (pixel and 0xff).toByte()
    }
    return rgb
}
