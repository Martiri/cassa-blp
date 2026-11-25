package it.agesci.cassablp

import android.app.Application
import it.agesci.cassablp.data.auth.GoogleAuthManager
import it.agesci.cassablp.data.sheets.CassaRepository
import it.agesci.cassablp.data.sheets.SheetsApiService
import it.agesci.cassablp.ocr.MlKitReceiptScanner
import it.agesci.cassablp.security.BiometricLockManager
import it.agesci.cassablp.security.EncryptedOfflineQueue
import it.agesci.cassablp.security.EphemeralReceiptManager
import it.agesci.cassablp.security.SecurePrefsStore
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class AppContainer(application: Application) {
    val securePrefsStore = SecurePrefsStore(application)
    val ephemeralReceiptManager = EphemeralReceiptManager(application)
    val offlineQueue = EncryptedOfflineQueue(application)
    val biometricLockManager = BiometricLockManager(application)
    val authManager = GoogleAuthManager(application, securePrefsStore)
    val ocrScanner = MlKitReceiptScanner(application, ephemeralReceiptManager)

    private val json = Json { ignoreUnknownKeys = true }
    private val okHttp = OkHttpClient.Builder().build()

    private val sheetsApi: SheetsApiService = Retrofit.Builder()
        .baseUrl("https://sheets.googleapis.com/")
        .client(okHttp)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(SheetsApiService::class.java)

    val repository = CassaRepository(
        context = application,
        sheetsApi = sheetsApi,
        authManager = authManager,
        securePrefsStore = securePrefsStore,
        offlineQueue = offlineQueue
    )
}

class CassaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.ephemeralReceiptManager.purgeAll()
    }
}
