package it.agesci.cassablp.ui.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import it.agesci.cassablp.ui.theme.CassaPalette

@Composable
fun HomeScreen(
    state: HomeUiState,
    onNewMovement: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit,
    onSyncQueue: () -> Unit
) {
    val hazeState = remember { HazeState() }
    val glassStyle = remember {
        HazeDefaults.style(
            backgroundColor = CassaPalette.BgBase,
            tint = HazeTint(CassaPalette.BgGlass),
            blurRadius = 18.dp
        )
    }
    val haptic = LocalHapticFeedback.current

    Scaffold(
        containerColor = CassaPalette.BgBase,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hazeEffect(state = hazeState, style = glassStyle)
                    .background(CassaPalette.BgGlass)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Cassa BLP",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CassaPalette.TextPrimary
                    )
                    Text(
                        text = "Branca Lupetti · AGESCI",
                        style = MaterialTheme.typography.labelMedium,
                        color = CassaPalette.TextMuted
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    SyncStatusPill(isConnected = state.isGoogleConnected && state.statusMessage == null)
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Aggiorna",
                            tint = CassaPalette.TextPrimary
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Impostazioni",
                            tint = CassaPalette.TextPrimary
                        )
                    }
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .hazeEffect(state = hazeState, style = glassStyle)
                    .background(CassaPalette.BgGlass)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onNewMovement()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CassaPalette.Accent,
                        contentColor = CassaPalette.TextPrimary
                    )
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Nuovo Movimento",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                BalanceHeroCard(state = state)
            }

            if (state.pendingQueue.isNotEmpty()) {
                item {
                    OfflineQueueCard(
                        count = state.pendingQueue.size,
                        isSyncing = state.isSyncingQueue,
                        onSyncNow = onSyncQueue
                    )
                }
            }

            if (!state.statusMessage.isNullOrBlank()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = CassaPalette.BgSurface),
                        border = BorderStroke(1.dp, CassaPalette.BorderSubtle)
                    ) {
                        Text(
                            text = state.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CassaPalette.TextMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncStatusPill(isConnected: Boolean) {
    Surface(
        shape = CircleShape,
        color = CassaPalette.BgElevated,
        border = BorderStroke(1.dp, CassaPalette.BorderGlass)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = if (isConnected) CassaPalette.Income else CassaPalette.Warning,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isConnected) "Sincronizzato" else "Offline / Auth",
                style = MaterialTheme.typography.labelMedium,
                color = CassaPalette.TextPrimary
            )
        }
    }
}

@Composable
private fun BalanceHeroCard(state: HomeUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CassaPalette.BgSurface),
        border = BorderStroke(1.dp, CassaPalette.BorderGlass)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "SALDO GENERALE (SOLA LETTURA)",
                style = MaterialTheme.typography.labelMedium,
                color = CassaPalette.TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (state.isLoading) {
                SkeletonBox(modifier = Modifier.fillMaxWidth(0.55f).height(40.dp))
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkeletonBox(modifier = Modifier.weight(1f).height(52.dp))
                    SkeletonBox(modifier = Modifier.weight(1f).height(52.dp))
                    SkeletonBox(modifier = Modifier.weight(1f).height(52.dp))
                }
            } else {
                Text(
                    text = state.summary.generalBalance,
                    style = MaterialTheme.typography.displayLarge,
                    color = CassaPalette.TextPrimary
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MiniBalanceTile("Contanti", state.summary.cashBalance, Modifier.weight(1f))
                    MiniBalanceTile("Carta", state.summary.cardBalance, Modifier.weight(1f))
                    MiniBalanceTile("Banca", state.summary.bankBalance, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MiniBalanceTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CassaPalette.BgElevated,
        border = BorderStroke(1.dp, CassaPalette.BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = CassaPalette.TextMuted
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = CassaPalette.TextPrimary
            )
        }
    }
}

@Composable
private fun OfflineQueueCard(
    count: Int,
    isSyncing: Boolean,
    onSyncNow: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CassaPalette.BgElevated),
        border = BorderStroke(1.dp, CassaPalette.Warning.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$count movimenti in coda cifrata",
                    style = MaterialTheme.typography.titleMedium,
                    color = CassaPalette.TextPrimary
                )
                Text(
                    text = "Verranno inviati automaticamente al ritorno della rete.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CassaPalette.TextMuted
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            OutlinedButton(
                onClick = onSyncNow,
                enabled = !isSyncing,
                shape = CircleShape
            ) {
                Icon(imageVector = Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = if (isSyncing) "..." else "Invia")
            }
        }
    }
}

@Composable
private fun SkeletonBox(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .alpha(alpha)
            .background(CassaPalette.BorderSubtle)
    )
}
