package com.dopaminebridge.app.ui.dashboard

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.dopaminebridge.app.navigation.Routes
import com.dopaminebridge.app.sensory.HapticIntensity
import com.dopaminebridge.app.ui.theme.LocalAccentPalette
import com.dopaminebridge.app.viewmodel.DopamineViewModel

private val quickChips = listOf("Read 10 pages", "Clear 5 emails", "Solve 1 problem", "Write 1 paragraph", "Tidy 1 surface")

@Composable
fun DashboardScreen(viewModel: DopamineViewModel, onNavigate: (String) -> Unit) {
    val state by viewModel.uiState.collectAsState()
    val palette = LocalAccentPalette.current
    var targetInput by remember { mutableStateOf(state.primaryTarget) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        StatusRow(energyCores = state.progress.energyCores, focusMinutes = state.progress.totalDeepFocusMinutes)

        Spacer(Modifier.height(20.dp))
        TargetInputCard(
            targetInput = targetInput,
            onTargetChange = {
                targetInput = it
                viewModel.setPrimaryTarget(it)
            },
            onChipSelected = {
                targetInput = it
                viewModel.setPrimaryTarget(it)
            }
        )

        Spacer(Modifier.height(24.dp))
        IgniteButton(enabled = targetInput.isNotBlank()) {
            viewModel.startIgniteFocusLoop()
            onNavigate(Routes.FOG_CLEAR)
        }

        Spacer(Modifier.height(28.dp))
        Text(
            "QUICK ACCESS",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        Spacer(Modifier.height(10.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(quickAccessTiles) { tile ->
                QuickAccessTile(tile = tile, accent = palette.primary) {
                    onNavigate(tile.route)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        BrownNoiseAndHapticsRow(
            brownNoiseOn = false,
            hapticIntensity = viewModel.currentHapticIntensity(),
            onToggleBrownNoise = viewModel::toggleBrownNoise,
            onHapticChange = viewModel::setHapticIntensity
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun StatusRow(energyCores: Int, focusMinutes: Int) {
    val palette = LocalAccentPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("ENERGY CORES", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            Text("$energyCores", style = MaterialTheme.typography.headlineMedium, color = palette.primary, fontWeight = FontWeight.Bold)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("DEEP FOCUS MIN", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            Text("$focusMinutes", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TargetInputCard(
    targetInput: String,
    onTargetChange: (String) -> Unit,
    onChipSelected: (String) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("What is your #1 target right now?", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = targetInput,
                onValueChange = onTargetChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Type your target...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickChips.take(3).forEach { chip ->
                    ChipButton(chip) { onChipSelected(chip) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickChips.drop(3).forEach { chip ->
                    ChipButton(chip) { onChipSelected(chip) }
                }
            }
        }
    }
}

@Composable
private fun ChipButton(label: String, onClick: () -> Unit) {
    val palette = LocalAccentPalette.current
    Box(
        modifier = Modifier
            .border(1.dp, palette.primaryDim, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.primary)
    }
}

@Composable
private fun IgniteButton(enabled: Boolean, onClick: () -> Unit) {
    val palette = LocalAccentPalette.current
    val transition = rememberInfiniteTransition(label = "ignite_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse_alpha"
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        Text(
            "IGNITE FOCUS (2.5 MIN WARM-UP)",
            style = MaterialTheme.typography.titleLarge,
            color = palette.onPrimary.copy(alpha = if (enabled) pulseAlpha else 0.4f)
        )
    }
}

private data class QuickTile(val label: String, val route: String)
private val quickAccessTiles = listOf(
    QuickTile("Echo Grid", Routes.ECHO_GRID),
    QuickTile("Focus Lock", Routes.FOCUS_LOCK),
    QuickTile("Neuro-Reactor", Routes.NEURO_REACTOR)
)

@Composable
private fun QuickAccessTile(tile: QuickTile, accent: Color, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .clickable { onClick() }
    ) {
        Box(Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.BottomStart) {
            Text(tile.label, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun BrownNoiseAndHapticsRow(
    brownNoiseOn: Boolean,
    hapticIntensity: HapticIntensity,
    onToggleBrownNoise: (Boolean) -> Unit,
    onHapticChange: (HapticIntensity) -> Unit
) {
    var noiseOn by remember { mutableStateOf(brownNoiseOn) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChipButton(if (noiseOn) "Brown Noise: ON" else "Brown Noise: OFF") {
            noiseOn = !noiseOn
            onToggleBrownNoise(noiseOn)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HapticIntensity.values().forEach { intensity ->
                val selected = intensity == hapticIntensity
                Box(
                    modifier = Modifier
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent,
                            RoundedCornerShape(50)
                        )
                        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f), RoundedCornerShape(50))
                        .clickable { onHapticChange(intensity) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(intensity.name.take(1), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
