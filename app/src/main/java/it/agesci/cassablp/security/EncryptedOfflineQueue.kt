package it.agesci.cassablp.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import it.agesci.cassablp.domain.QueuedMovement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class EncryptedOfflineQueue(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val queueFile: File get() = File(context.filesDir, FILE_NAME)
    private val lock = Any()

    private val _pending = MutableStateFlow<List<QueuedMovement>>(emptyList())
    val pending: StateFlow<List<QueuedMovement>> = _pending.asStateFlow()

    init {
        _pending.value = readAllInternal()
    }

    fun enqueue(item: QueuedMovement) {
        synchronized(lock) {
            val updated = _pending.value + item
            writeAllInternal(updated)
            _pending.value = updated
        }
    }

    fun removeById(id: String) {
        synchronized(lock) {
            val updated = _pending.value.filterNot { it.id == id }
            writeAllInternal(updated)
            _pending.value = updated
        }
    }

    fun snapshot(): List<QueuedMovement> = synchronized(lock) { _pending.value }

    private fun readAllInternal(): List<QueuedMovement> {
        if (!queueFile.exists()) return emptyList()
        return try {
            val bytes = queueFile.readBytes()
            if (bytes.size <= IV_SIZE_BYTES) return emptyList()
            val iv = bytes.copyOfRange(0, IV_SIZE_BYTES)
            val cipherText = bytes.copyOfRange(IV_SIZE_BYTES, bytes.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
            val plain = cipher.doFinal(cipherText).decodeToString()
            json.decodeFromString<List<QueuedMovement>>(plain)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeAllInternal(items: List<QueuedMovement>) {
        if (items.isEmpty()) {
            if (queueFile.exists()) queueFile.delete()
            return
        }
        val plain = json.encodeToString(items).encodeToByteArray()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plain)
        val payload = ByteBuffer.allocate(iv.size + encrypted.size)
            .put(iv)
            .put(encrypted)
            .array()

        val temp = File(context.filesDir, "$FILE_NAME.tmp")
        temp.writeBytes(payload)
        if (!temp.renameTo(queueFile)) {
            queueFile.writeBytes(payload)
            temp.delete()
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "cassa_blp_offline_queue_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val FILE_NAME = "offline_queue.enc"
        private const val IV_SIZE_BYTES = 12
        private const val TAG_BITS = 128
    }
}
