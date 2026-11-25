package it.agesci.cassablp.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.agesci.cassablp.security.SecurePrefsStore
import it.agesci.cassablp.ui.theme.CassaPalette

@Composable
fun SettingsScreen(
    securePrefsStore: SecurePrefsStore,
    onConnectGoogle: () -> Unit,
    onBack: () -> Unit
) {
    var sheetId by remember { mutableStateOf(securePrefsStore.spreadsheetId) }
    var savedNotice by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = CassaPalette.BgBase,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Indietro",
                        tint = CassaPalette.TextPrimary
                    )
                }
                Text(
                    text = "Impostazioni e Sicurezza",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CassaPalette.TextPrimary
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CassaPalette.BgSurface),
                border = BorderStroke(1.dp, CassaPalette.BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Account Google Sheets",
                        style = MaterialTheme.typography.titleMedium,
                        color = CassaPalette.TextPrimary
                    )
                    Text(
                        text = "Scope minimo: https://www.googleapis.com/auth/spreadsheets",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CassaPalette.TextMuted
                    )
                    Button(
                        onClick = onConnectGoogle,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = CassaPalette.Accent)
                    ) {
                        Text("Collega / Autorizza Google")
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CassaPalette.BgSurface),
                border = BorderStroke(1.dp, CassaPalette.BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "ID Foglio Google (Cifrato AES-256)",
                        style = MaterialTheme.typography.titleMedium,
                        color = CassaPalette.TextPrimary
                    )
                    OutlinedTextField(
                        value = sheetId,
                        onValueChange = { sheetId = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                securePrefsStore.spreadsheetId = sheetId
                                savedNotice = "ID salvato in EncryptedSharedPreferences."
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = CassaPalette.Accent)
                        ) {
                            Text("Salva ID")
                        }
                        OutlinedButton(
                            onClick = {
                                securePrefsStore.resetSpreadsheetId()
                                sheetId = securePrefsStore.spreadsheetId
                                savedNotice = "Ripristinato ID CASSA_BLP_26/27."
                            },
                            shape = CircleShape
                        ) {
                            Text("Default 26/27")
                        }
                    }
                    if (!savedNotice.isNullOrBlank()) {
                        Text(text = savedNotice!!, color = CassaPalette.Income, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CassaPalette.BgSurface),
                border = BorderStroke(1.dp, CassaPalette.BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Garanzie Privacy Attive", style = MaterialTheme.typography.titleMedium, color = CassaPalette.TextPrimary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("• FLAG_SECURE attivo (anti-screenshot)", style = MaterialTheme.typography.bodyMedium, color = CassaPalette.TextMuted)
                    Text("• Blocco biometrico all'apertura", style = MaterialTheme.typography.bodyMedium, color = CassaPalette.TextMuted)
                    Text("• Zero-Persistence del nome operatore", style = MaterialTheme.typography.bodyMedium, color = CassaPalette.TextMuted)
                    Text("• Foto scontrini solo in cacheDir e cancellate subito", style = MaterialTheme.typography.bodyMedium, color = CassaPalette.TextMuted)
                }
            }
        }
    }
}
