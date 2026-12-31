package pl.cybercat.android.overlay

import android.content.Context
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

/**
 * Installs a versioned PNG sprite pack into app-private storage.
 * The caller uses Android's Storage Access Framework, so no broad storage permission is needed.
 */
class CatSpritePackStore(context: Context) {
    private val root = File(context.filesDir, "cybercat")
    private val spriteDirectory = File(root, "sprites")

    fun isInstalled(): Boolean =
        (1..FRAME_COUNT).all { spriteFile(it)?.let { file -> file.isFile && file.length() > 0L } == true }

    fun spriteFile(index: Int): File? {
        if (index !in 1..FRAME_COUNT) return null
        return File(spriteDirectory, fileName(index)).takeIf { it.isFile }
    }

    @Throws(IllegalArgumentException::class, IllegalStateException::class)
    fun install(input: InputStream) {
        require(root.exists() || root.mkdirs()) { "Nie można utworzyć katalogu danych aplikacji." }
        val staging = File(root, "sprites_importing")
        val backup = File(root, "sprites_previous")
        staging.deleteRecursively()
        require(staging.mkdirs()) { "Nie można przygotować importu grafik." }

        try {
            val seen = mutableSetOf<String>()
            var manifestSeen = false
            var totalBytes = 0

            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) {
                        zip.closeEntry()
                        continue
                    }
                    val name = entry.name
                    require(name == MANIFEST_NAME || SPRITE_NAME.matches(name)) {
                        "Nieobsługiwany plik w paczce: $name"
                    }
                    require(seen.add(name)) { "Powtórzony plik: $name" }

                    val limit = if (name == MANIFEST_NAME) MAX_MANIFEST_BYTES else MAX_SPRITE_BYTES
                    val bytes = readEntry(zip, limit)
                    totalBytes += bytes.size
                    require(totalBytes <= MAX_TOTAL_BYTES) { "Paczka grafik jest zbyt duża." }

                    if (name == MANIFEST_NAME) {
                        validateManifest(bytes)
                        manifestSeen = true
                    } else {
                        validatePng(bytes, name)
                        File(staging, name).writeBytes(bytes)
                    }
                    zip.closeEntry()
                }
            }

            require(manifestSeen) { "Brak manifest.json." }
            require((1..FRAME_COUNT).all { fileName(it) in seen }) {
                "Paczka musi zawierać wszystkie 16 grafik."
            }
            File(staging, MANIFEST_NAME).writeText(
                """{"format":"cybercat-sprite-pack","version":1,"frames":16}""",
                StandardCharsets.UTF_8
            )

            backup.deleteRecursively()
            if (spriteDirectory.exists()) {
                require(spriteDirectory.renameTo(backup)) { "Nie można zabezpieczyć poprzedniej paczki." }
            }
            if (!staging.renameTo(spriteDirectory)) {
                if (backup.exists()) backup.renameTo(spriteDirectory)
                throw IllegalStateException("Nie udało się aktywować nowej paczki grafik.")
            }
            backup.deleteRecursively()
        } catch (error: Exception) {
            staging.deleteRecursively()
            if (!spriteDirectory.exists() && backup.exists()) backup.renameTo(spriteDirectory)
            throw error
        }
    }

    private fun validateManifest(bytes: ByteArray) {
        val json = JSONObject(String(bytes, StandardCharsets.UTF_8))
        require(json.optString("format") == FORMAT) { "Nieznany format paczki." }
        require(json.optInt("version") == PACK_VERSION) { "Nieobsługiwana wersja paczki." }
        require(json.optInt("frames") == FRAME_COUNT) { "Paczka musi zawierać 16 klatek." }
        val size = json.optJSONArray("frame_size")
        require(size == null || (size.length() == 2 && size.optInt(0) == 320 && size.optInt(1) == 320)) {
            "Nieprawidłowy rozmiar grafik."
        }
    }

    private fun validatePng(bytes: ByteArray, name: String) {
        require(bytes.size >= PNG_SIGNATURE.size &&
            PNG_SIGNATURE.indices.all { bytes[it] == PNG_SIGNATURE[it] }) {
            "Plik $name nie jest obrazem PNG."
        }
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        require(options.outWidth == 320 && options.outHeight == 320) {
            "Grafika $name musi mieć rozmiar 320×320 px."
        }
    }

    private fun readEntry(input: InputStream, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8_192)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            require(output.size() + count <= maxBytes) { "Plik w paczce przekracza dozwolony rozmiar." }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun fileName(index: Int) = "sprite_%02d.png".format(index)

    companion object {
        private const val FORMAT = "cybercat-sprite-pack"
        private const val PACK_VERSION = 1
        private const val FRAME_COUNT = 16
        private const val MANIFEST_NAME = "manifest.json"
        private const val MAX_MANIFEST_BYTES = 16 * 1024
        private const val MAX_SPRITE_BYTES = 700 * 1024
        private const val MAX_TOTAL_BYTES = 8 * 1024 * 1024
        private val SPRITE_NAME = Regex("""sprite_(0[1-9]|1[0-6])\.png""")
        private val PNG_SIGNATURE = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        )
    }
}
