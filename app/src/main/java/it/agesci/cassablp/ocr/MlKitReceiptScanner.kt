package it.agesci.cassablp.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import it.agesci.cassablp.security.EphemeralReceiptManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class MlKitReceiptScanner(
    private val context: Context,
    private val ephemeralReceiptManager: EphemeralReceiptManager
) {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun scanAndDeleteTempFile(tempFile: File): Result<ParsedReceipt> = withContext(Dispatchers.Default) {
        try {
            val image = InputImage.fromFilePath(context, Uri.fromFile(tempFile))
            val text = processImage(image)
            Result.success(ReceiptOcrParser.parse(text))
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            ephemeralReceiptManager.deleteFile(tempFile)
        }
    }

    suspend fun scanFromUri(uri: Uri): Result<ParsedReceipt> = withContext(Dispatchers.Default) {
        try {
            val image = InputImage.fromFilePath(context, uri)
            val text = processImage(image)
            Result.success(ReceiptOcrParser.parse(text))
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private suspend fun processImage(image: InputImage): String =
        suspendCancellableCoroutine { continuation ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (continuation.isActive) continuation.resume(result.text)
                }
                .addOnFailureListener { e ->
                    if (continuation.isActive) continuation.resumeWithException(e)
                }
        }
}
