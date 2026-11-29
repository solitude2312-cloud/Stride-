package com.example.system

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.StatFs
import androidx.core.content.FileProvider
import com.example.data.ProofHashEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

sealed interface ProofValidationResult {
    data class Valid(
        val savedPath: String,
        val hashValue: Long,
        val hashHex: String,
        val lowStorageWarning: Boolean
    ) : ProofValidationResult

    data class Rejected(val reason: String) : ProofValidationResult
}

object ProofImageProcessor {
    private const val MAX_DIMENSION_PX = 800
    private const val DUPLICATE_HAMMING_THRESHOLD = 4
    private const val LOW_STORAGE_BYTES = 15L * 1024L * 1024L

    fun createTempCameraUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file
    }

    fun isLowStorage(context: Context): Boolean {
        return runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes < LOW_STORAGE_BYTES
        }.getOrDefault(false)
    }

    suspend fun processAndValidateProof(
        context: Context,
        sourceUri: Uri,
        existingHashes: List<ProofHashEntity>
    ): ProofValidationResult = withContext(Dispatchers.IO) {
        try {
            val mime = context.contentResolver.getType(sourceUri)
            if (mime != null && !mime.startsWith("image/")) {
                return@withContext ProofValidationResult.Rejected(
                    "Only image photos or screenshots are accepted as proof."
                )
            }

            // Decode bounds first to guard against corrupted or giant non-image payloads
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                return@withContext ProofValidationResult.Rejected(
                    "Selected file could not be decoded as a valid image."
                )
            }

            // Subsample if huge before full decode
            val maxRaw = max(boundsOptions.outWidth, boundsOptions.outHeight)
            var sampleSize = 1
            while (maxRaw / sampleSize > MAX_DIMENSION_PX * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext ProofValidationResult.Rejected(
                "Unable to load image bytes from the selected file."
            )

            // Scale to max 800px
            val scaledBitmap = scaleToMaxDimension(rawBitmap, MAX_DIMENSION_PX)
            if (scaledBitmap !== rawBitmap) {
                rawBitmap.recycle()
            }

            // Compute 64-bit perceptual average hash (aHash)
            val hashValue = computeAverageHash64(scaledBitmap)
            val hashHex = java.lang.Long.toHexString(hashValue).padStart(16, '0')

            // Reject duplicate / near-duplicate proofs
            val duplicate = existingHashes.firstOrNull { existing ->
                hammingDistance(existing.hashValue, hashValue) <= DUPLICATE_HAMMING_THRESHOLD
            }
            if (duplicate != null) {
                scaledBitmap.recycle()
                return@withContext ProofValidationResult.Rejected(
                    "Duplicate proof detected! Please capture or select a fresh image for this task."
                )
            }

            val proofsDir = File(context.filesDir, "proofs").apply { mkdirs() }
            val outFile = File(proofsDir, "proof_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos)
            }
            scaledBitmap.recycle()

            ProofValidationResult.Valid(
                savedPath = outFile.absolutePath,
                hashValue = hashValue,
                hashHex = hashHex,
                lowStorageWarning = isLowStorage(context)
            )
        } catch (e: Exception) {
            ProofValidationResult.Rejected(
                e.localizedMessage ?: "Failed to process proof image."
            )
        }
    }

    private fun scaleToMaxDimension(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val scale = maxDim.toFloat() / max(w, h).toFloat()
        val newW = (w * scale).toInt().coerceAtLeast(1)
        val newH = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    /**
     * Computes a 64-bit average perceptual hash (8x8 grayscale luminance comparison).
     */
    fun computeAverageHash64(bitmap: Bitmap): Long {
        val small = Bitmap.createScaledBitmap(bitmap, 8, 8, true)
        val luminances = IntArray(64)
        var sum = 0L
        var idx = 0
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                val pixel = small.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                val lum = (299 * r + 587 * g + 114 * b) / 1000
                luminances[idx++] = lum
                sum += lum
            }
        }
        if (small !== bitmap) small.recycle()
        val mean = sum / 64.0
        var hash = 0L
        for (i in 0 until 64) {
            if (luminances[i] >= mean) {
                hash = hash or (1L shl i)
            }
        }
        return hash
    }

    fun hammingDistance(a: Long, b: Long): Int {
        return java.lang.Long.bitCount(a xor b)
    }
}
