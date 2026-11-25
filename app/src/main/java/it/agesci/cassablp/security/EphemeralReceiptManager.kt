package it.agesci.cassablp.security

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

class EphemeralReceiptManager(private val context: Context) {

    private val receiptsDir: File
        get() = File(context.cacheDir, "receipts").apply {
            if (!exists()) mkdirs()
        }

    fun createTempReceiptFile(): Pair<File, Uri> {
        val file = File(receiptsDir, "receipt_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    fun deleteFile(file: File?) {
        if (file != null && file.exists()) {
            file.delete()
        }
    }

    fun purgeAll() {
        val dir = File(context.cacheDir, "receipts")
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.delete() }
        }
    }
}
