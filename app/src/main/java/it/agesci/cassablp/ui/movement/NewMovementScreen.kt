package it.agesci.cassablp.ui.movement

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import it.agesci.cassablp.domain.Destination
import it.agesci.cassablp.domain.MovementType
import it.agesci.cassablp.domain.MovementValidator
import it.agesci.cassablp.domain.SubmitOutcome
import it.agesci.cassablp.ui.theme.CassaPalette

@Composable
fun NewMovementScreen(
    state: NewMovementUiState,
    viewModel: NewMovementViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val hazeState = remember { HazeState() }
    val glassStyle = remember {
        HazeDefaults.style(
            backgroundColor = CassaPalette.BgBase,
            tint = HazeTint(CassaPalette.BgGlass),
            blurRadius = 18.dp
        )
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        viewModel.onCameraCaptured(success)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            takePictureLauncher.launch(viewModel.createCameraTarget())
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        viewModel.onGalleryPicked(uri)
    }

    if (state.submitOutcome != null) {
        OutcomeScreen(outcome = state.submitOutcome, onDone = onDone)
        return
    }

    Scaffold(
        containerColor = CassaPalette.BgBase,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hazeEffect(state = hazeState, style = glassStyle)
                    .background(CassaPalette.BgGlass)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (state.step > 1) viewModel.goToStep(state.step - 1) else onBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Indietro",
                            tint = CassaPalette.TextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nuovo Movimento",
                            style = MaterialTheme.typography.titleMedium,
                            color = CassaPalette.TextPrimary
                        )
                        Text(
                            text = "Passaggio ${state.step} di 4",
                            style = MaterialTheme.typography.labelMedium,
                            color = CassaPalette.TextMuted
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { state.step / 4f },
                    modifier = Modifier.fillMaxWidth(),
                    color = CassaPalette.Accent,
                    trackColor = CassaPalette.BorderSubtle
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = innerPadding.calculateTopPadding() + 16.dp,
                    bottom = innerPadding.calculateBottomPadding() + 16.dp
                )
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AnimatedContent(
                targetState = state.step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "movement_step"
            ) { step ->
                when (step) {
                    1 -> StepAcquisition(
                        isScanning = state.isScanningOcr,
                        onScanCamera = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                takePictureLauncher.launch(viewModel.createCameraTarget())
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        onPickGallery = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onManual = { viewModel.startManual() }
                    )

                    2 -> StepDestination(
                        state = state,
                        onSelectDestination = viewModel::selectDestination,
                        onSelectActivity = viewModel::selectActivity,
                        onRetryActivities = viewModel::loadActivities,
                        onNext = { viewModel.goToStep(3) }
                    )

                    3 -> StepTypeAndPayment(
                        state = state,
                        onSelectType = viewModel::selectType,
                        onSelectPayment = viewModel::selectPaymentMethod,
                        onNext = { viewModel.goToStep(4) }
                    )

                    4 -> StepDetails(
                        state = state,
                        viewModel = viewModel,
                        onSubmit = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.submit()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StepAcquisition(
    isScanning: Boolean,
    onScanCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onManual: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Come vuoi inserire il movimento?",
            style = MaterialTheme.typography.headlineMedium,
            color = CassaPalette.TextPrimary
        )
        if (isScanning) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CassaPalette.BgSurface),
                border = BorderStroke(1.dp, CassaPalette.BorderSubtle)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = CassaPalette.Accent)
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Estrazione OCR offline in corso...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CassaPalette.TextPrimary
                    )
                }
            }
        } else {
            ActionChoiceCard(
                icon = Icons.Rounded.CameraAlt,
                title = "Scansiona Scontrino (Fotocamera)",
                subtitle = "Elaborazione ML Kit 100% offline. La foto viene eliminata subito dopo.",
                onClick = onScanCamera
            )
            ActionChoiceCard(
                icon = Icons.Rounded.PhotoLibrary,
                title = "Importa da Galleria",
                subtitle = "Estrae data, importo totale ed esercente.",
                onClick = onPickGallery
            )
            ActionChoiceCard(
                icon = Icons.Rounded.Edit,
                title = "Inserimento Manuale Rapido",
                subtitle = "Compila direttamente i campi del movimento.",
                onClick = onManual
            )
        }
    }
}

@Composable
private fun ActionChoiceCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CassaPalette.BgSurface),
        border = BorderStroke(1.dp, CassaPalette.BorderGlass)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = CassaPalette.BgElevated,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = CassaPalette.Accent,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = CassaPalette.TextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = CassaPalette.TextMuted)
            }
        }
    }
}

@Composable
private fun StepDestination(
    state: NewMovementUiState,
    onSelectDestination: (Destination) -> Unit,
    onSelectActivity: (it.agesci.cassablp.domain.ActivitySlot) -> Unit,
    onRetryActivities: () -> Unit,
    onNext: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Destinazione",
            style = MaterialTheme.typography.headlineMedium,
            color = CassaPalette.TextPrimary
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Destination.entries.forEach { dest ->
                val selected = state.draft.destination == dest
                Card(
                    modifier = Modifier.weight(1f).clickable { onSelectDestination(dest) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) CassaPalette.Accent.copy(alpha = 0.16f) else CassaPalette.BgSurface
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (selected) CassaPalette.Accent else CassaPalette.BorderSubtle
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = CassaPalette.TextPrimary
                        )
                        Text(
                            text = if (dest == Destination.CASSA) "Movimenti ordinari" else "Uscite, VdB, Campo",
                            style = MaterialTheme.typography.labelMedium,
                            color = CassaPalette.TextMuted
                        )
                    }
                }
            }
        }

        if (state.draft.destination == Destination.USCITE_CAMPI) {
            Text(
                text = "Seleziona Attività (1–10)",
                style = MaterialTheme.typography.titleMedium,
                color = CassaPalette.TextPrimary
            )

            when {
                state.isLoadingActivities -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = CassaPalette.Accent)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Lettura tabelle da Uscite/Campi...", color = CassaPalette.TextMuted)
                    }
                }
                state.activitiesError != null -> {
                    OutlinedButton(onClick = onRetryActivities, shape = CircleShape) {
                        Text("Riprova caricamento attività")
                    }
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.activities.forEach { slot ->
                            val selected = state.draft.activityIndex == slot.index
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !slot.isFull) { onSelectActivity(slot) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) CassaPalette.Accent.copy(alpha = 0.16f) else CassaPalette.BgSurface
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        slot.isFull -> CassaPalette.Expense.copy(alpha = 0.5f)
                                        selected -> CassaPalette.Accent
                                        else -> CassaPalette.BorderSubtle
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = slot.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (slot.isFull) CassaPalette.TextMuted else CassaPalette.TextPrimary
                                        )
                                        Text(
                                            text = if (slot.isFull) {
                                                "Tabella piena (15/15 righe occupate)"
                                            } else {
                                                "${slot.freeSlots}/15 righe libere · Saldo ${slot.currentBalance}"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (slot.isFull) CassaPalette.Expense else CassaPalette.TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val canContinue = state.draft.destination == Destination.CASSA ||
            state.draft.activityIndex != null

        Button(
            onClick = onNext,
            enabled = canContinue,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = CassaPalette.Accent)
        ) {
            Text("Continua", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun StepTypeAndPayment(
    state: NewMovementUiState,
    onSelectType: (MovementType) -> Unit,
    onSelectPayment: (it.agesci.cassablp.domain.PaymentMethod) -> Unit,
    onNext: () -> Unit
) {
    val allowedPayments = MovementValidator.allowedPaymentMethods(state.draft.destination)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Tipo e Pagamento",
            style = MaterialTheme.typography.headlineMedium,
            color = CassaPalette.TextPrimary
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            MovementType.entries.forEach { type ->
                val selected = state.draft.type == type
                val semanticColor = if (type == MovementType.ENTRATA) CassaPalette.Income else CassaPalette.Expense
                Card(
                    modifier = Modifier.weight(1f).clickable { onSelectType(type) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) semanticColor.copy(alpha = 0.18f) else CassaPalette.BgSurface
                    ),
                    border = BorderStroke(1.dp, if (selected) semanticColor else CassaPalette.BorderSubtle)
                ) {
                    Text(
                        text = type.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = CassaPalette.TextPrimary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        Text(
            text = "Metodo di pagamento",
            style = MaterialTheme.typography.titleMedium,
            color = CassaPalette.TextPrimary
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            allowedPayments.forEach { method ->
                val selected = state.draft.paymentMethod == method
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onSelectPayment(method) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) CassaPalette.Accent.copy(alpha = 0.16f) else CassaPalette.BgSurface
                    ),
                    border = BorderStroke(1.dp, if (selected) CassaPalette.Accent else CassaPalette.BorderSubtle)
                ) {
                    Text(
                        text = method.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = CassaPalette.TextPrimary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CassaPalette.Warning.copy(alpha = 0.12f)),
            border = BorderStroke(1.dp, CassaPalette.Warning.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = CassaPalette.Warning,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Non registrare mai le ricariche della carta prepagata: vengono gestite dall'Amministrazione.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CassaPalette.TextPrimary
                )
            }
        }

        Button(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = CassaPalette.Accent)
        ) {
            Text("Continua", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun StepDetails(
    state: NewMovementUiState,
    viewModel: NewMovementViewModel,
    onSubmit: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Dettagli Movimento",
            style = MaterialTheme.typography.headlineMedium,
            color = CassaPalette.TextPrimary
        )

        if (!state.ocrNotice.isNullOrBlank()) {
            Text(
                text = state.ocrNotice,
                style = MaterialTheme.typography.labelMedium,
                color = CassaPalette.Accent
            )
        }

        OutlinedTextField(
            value = state.draft.date,
            onValueChange = viewModel::updateDate,
            label = { Text("Data (gg/mm/aaaa)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        OutlinedTextField(
            value = state.draft.description,
            onValueChange = viewModel::updateDescription,
            label = { Text("Operazione / Descrizione") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        OutlinedTextField(
            value = state.draft.amountInput,
            onValueChange = viewModel::updateAmount,
            label = { Text("Importo (€)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        // Zero-Persistence: nessun autocorrect o suggerimento persistente
        OutlinedTextField(
            value = state.draft.operatorName,
            onValueChange = viewModel::updateOperatorName,
            label = { Text("Eseguito da / Chi ha operato") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        OutlinedTextField(
            value = state.draft.notes,
            onValueChange = viewModel::updateNotes,
            label = { Text("Note (opzionale)") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        if (!state.errorMessage.isNullOrBlank()) {
            Text(
                text = state.errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = CassaPalette.Expense
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = onSubmit,
            enabled = !state.isSubmitting,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = CassaPalette.Accent)
        ) {
            if (state.isSubmitting) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = CassaPalette.TextPrimary)
            } else {
                Text("Conferma e Invia", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun OutcomeScreen(
    outcome: SubmitOutcome,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CassaPalette.BgBase)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = CassaPalette.Income,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = when (outcome) {
                is SubmitOutcome.SyncedOnline -> "Movimento registrato su Google Sheets"
                is SubmitOutcome.QueuedOffline -> "Movimento salvato in coda cifrata"
            },
            style = MaterialTheme.typography.headlineMedium,
            color = CassaPalette.TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = when (outcome) {
                is SubmitOutcome.SyncedOnline -> "Il nome operatore è stato azzerato dalla memoria."
                is SubmitOutcome.QueuedOffline -> outcome.reason
            },
            style = MaterialTheme.typography.bodyMedium,
            color = CassaPalette.TextMuted
        )
        Spacer(modifier = Modifier.height(28.dp))
        Button(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = CassaPalette.Accent)
        ) {
            Text("Torna alla Home", style = MaterialTheme.typography.titleMedium)
        }
    }
}
