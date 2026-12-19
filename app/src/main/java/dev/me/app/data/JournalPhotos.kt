package dev.me.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import dev.me.app.domain.PHOTO_MAX_SIDE
import dev.me.app.domain.exifRotation
import dev.me.app.domain.fitScale
import dev.me.app.domain.sampleSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.util.UUID

/**
 * Fichiers des photos du journal, dans `filesDir/journal`. Une photo choisie est copiée (réduite à
 * [PHOTO_MAX_SIDE] px et redressée selon son EXIF) : elle reste lisible même si l'originale disparaît.
 */
class JournalPhotos(private val context: Context) {
    private val dir: File get() = File(context.filesDir, "journal").apply { mkdirs() }

    fun file(name: String): File = File(dir, name)

    /** Copie l'image [uri] du sélecteur de photos et renvoie le nom du fichier créé. */
    suspend fun import(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            fun <T> read(block: (InputStream) -> T): T =
                (context.contentResolver.openInputStream(uri) ?: error("image introuvable")).use(block)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            read { BitmapFactory.decodeStream(it, null, bounds) }
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, PHOTO_MAX_SIDE)
            }
            val decoded = read { BitmapFactory.decodeStream(it, null, options) } ?: error("image illisible")
            val orientation = runCatching {
                read { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val scale = fitScale(decoded.width, decoded.height, PHOTO_MAX_SIDE)
            val matrix = Matrix().apply {
                postScale(scale, scale)
                postRotate(exifRotation(orientation).toFloat())
            }
            val photo = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            val name = "${UUID.randomUUID()}.jpg"
            file(name).outputStream().use { photo.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            name
        }
    }

    suspend fun delete(name: String) {
        withContext(Dispatchers.IO) { file(name).delete() }
    }
}

/** Décode [file] pour l'affichage, sous-échantillonné tant que son plus grand côté reste au-dessus de [maxSide] px. */
fun decodePhoto(file: File, maxSide: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxSide) }
    return BitmapFactory.decodeFile(file.path, options)
}
