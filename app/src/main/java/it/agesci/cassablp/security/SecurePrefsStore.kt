package it.agesci.cassablp.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecurePrefsStore(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "cassa_blp_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    var spreadsheetId: String
        get() = prefs.getString(KEY_SPREADSHEET_ID, DEFAULT_SPREADSHEET_ID) ?: DEFAULT_SPREADSHEET_ID
        set(value) {
            prefs.edit().putString(KEY_SPREADSHEET_ID, value.trim().ifBlank { DEFAULT_SPREADSHEET_ID }).apply()
        }

    var isGoogleConnected: Boolean
        get() = prefs.getBoolean(KEY_GOOGLE_CONNECTED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_GOOGLE_CONNECTED, value).apply()
        }

    fun resetSpreadsheetId() {
        spreadsheetId = DEFAULT_SPREADSHEET_ID
    }

    companion object {
        const val DEFAULT_SPREADSHEET_ID = "1AM9ujMvjDPDe0-rm31ZQd6IR85dNApEMt4lJ_q5ABe0"
        private const val KEY_SPREADSHEET_ID = "spreadsheet_id"
        private const val KEY_GOOGLE_CONNECTED = "google_connected"
    }
}
