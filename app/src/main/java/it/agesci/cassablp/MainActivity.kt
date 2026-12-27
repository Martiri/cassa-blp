package it.agesci.cassablp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import it.agesci.cassablp.data.auth.AuthTokenResult
import it.agesci.cassablp.ui.components.UpdateAvailableSheet
import it.agesci.cassablp.ui.home.HomeScreen
import it.agesci.cassablp.ui.home.HomeViewModel
import it.agesci.cassablp.ui.movement.NewMovementScreen
import it.agesci.cassablp.ui.movement.NewMovementViewModel
import it.agesci.cassablp.ui.settings.SettingsScreen
import it.agesci.cassablp.ui.theme.CassaBlpTheme
import it.agesci.cassablp.ui.theme.CassaPalette
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private var isUnlockedState = mutableStateOf(false)
    private var lockErrorState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        enableEdgeToEdge()

        val appContainer = (application as CassaApplication).container
        triggerBiometricUnlock(appContainer)

        setContent {
            CassaBlpTheme {
                val unlocked by isUnlockedState
                val lockError by lockErrorState

                if (!unlocked) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(CassaPalette.BgBase)
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = CassaPalette.Accent
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Cassa BLP protetta",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CassaPalette.TextPrimary
                        )
                        if (!lockError.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = lockError!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CassaPalette.TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { triggerBiometricUnlock(appContainer) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = CassaPalette.Accent)
                        ) {
                            Text("Sblocca")
                        }
                    }
                } else {
                    val navController = rememberNavController()
                    val homeViewModel = remember {
                        HomeViewModel(
                            repository = appContainer.repository,
                            offlineQueue = appContainer.offlineQueue,
                            securePrefsStore = appContainer.securePrefsStore
                        )
                    }
                    val availableUpdate by homeViewModel.availableUpdate.collectAsStateWithLifecycle()
                    val scope = rememberCoroutineScope()
                    val consentLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.StartIntentSenderForResult()
                    ) { result ->
                        appContainer.authManager.handleConsentResult(result.data)
                        homeViewModel.refresh()
                    }

                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            val state by homeViewModel.uiState.collectAsStateWithLifecycle()
                            HomeScreen(
                                state = state,
                                onNewMovement = { navController.navigate("new_movement") },
                                onOpenSettings = { navController.navigate("settings") },
                                onRefresh = { homeViewModel.refresh() },
                                onSyncQueue = { homeViewModel.syncOfflineQueue() }
                            )
                        }

                        composable("new_movement") {
                            val movementViewModel = remember {
                                NewMovementViewModel(
                                    repository = appContainer.repository,
                                    ocrScanner = appContainer.ocrScanner,
                                    ephemeralReceiptManager = appContainer.ephemeralReceiptManager
                                )
                            }
                            val state by movementViewModel.uiState.collectAsStateWithLifecycle()
                            NewMovementScreen(
                                state = state,
                                viewModel = movementViewModel,
                                onBack = { navController.popBackStack() },
                                onDone = {
                                    homeViewModel.refresh()
                                    navController.popBackStack("home", inclusive = false)
                                }
                            )
                        }

                        composable("settings") {
                            SettingsScreen(
                                securePrefsStore = appContainer.securePrefsStore,
                                onConnectGoogle = {
                                    scope.launch {
                                        when (val res = appContainer.authManager.authorizeSheets()) {
                                            is AuthTokenResult.NeedsConsent -> {
                                                consentLauncher.launch(
                                                    IntentSenderRequest.Builder(res.pendingIntent).build()
                                                )
                                            }
                                            is AuthTokenResult.Token -> homeViewModel.refresh()
                                            is AuthTokenResult.Error -> Unit
                                        }
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    availableUpdate?.let { update ->
                        UpdateAvailableSheet(
                            currentVersion = BuildConfig.VERSION_NAME,
                            update = update,
                            onDownload = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(update.downloadUrl))
                                runCatching { startActivity(intent) }
                                homeViewModel.dismissUpdate()
                            },
                            onDismiss = { homeViewModel.dismissUpdate() }
                        )
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        (application as CassaApplication).container.ephemeralReceiptManager.purgeAll()
    }

    private fun triggerBiometricUnlock(container: AppContainer) {
        container.biometricLockManager.authenticate(
            activity = this,
            onSuccess = {
                isUnlockedState.value = true
                lockErrorState.value = null
            },
            onError = { err ->
                lockErrorState.value = err
            }
        )
    }
}
