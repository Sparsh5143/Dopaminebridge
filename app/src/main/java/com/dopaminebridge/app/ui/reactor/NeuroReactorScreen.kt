package com.dopaminebridge.app.ui.reactor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.dopaminebridge.app.sensory.AudioProfile
import com.dopaminebridge.app.sensory.HapticPattern
import com.dopaminebridge.app.sensory.SoundscapeId
import com.dopaminebridge.app.ui.theme.LocalAccentPalette
import com.dopaminebridge.app.ui.theme.ThemeId
import com.dopaminebridge.app.viewmodel.DopamineViewModel
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class OrbitNode(
    var angle: Float,
    val radius: Float,
    val speed: Float,
    var fused: Boolean = false,
    var fuseProgress: Float = 0f
)

@Composable
fun NeuroReactorScreen(viewModel: DopamineViewModel, onBack: () -> Unit) {
    val palette = LocalAccentPalette.current
    val state by viewModel.uiState.collectAsState()
    val progress = state.progress

    val nodes = remember { androidx.compose.runtime.mutableStateListOf<OrbitNode>() }
    var pulseFlashAlpha by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(16)
            nodes.forEach { it.angle += it.speed }
            if (pulseFlashAlpha > 0f) pulseFlashAlpha = (pulseFlashAlpha - 0.03f).coerceAtLeast(0f)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Neuro-Reactor", style = MaterialTheme.typography.headlineMedium, color = palette.primaryBright)
            Text("${progress.energyCores} cores", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .pointerInput(Unit) {
                    detectTapInjectCore(viewModel) { success ->
                        if (success) {
                            nodes.add(OrbitNode(angle = Random.nextFloat() * 360f, radius = 60f + Random.nextInt(80), speed = 1.2f + Random.nextFloat() * 1.5f))
                            pulseFlashAlpha = 0.6f
                            viewModel.haptic(HapticPattern.SUCCESS)
                            viewModel.sensoryEngine.playTone(440.0, 220, profile = currentAudioProfile(progress.activeAudioProfile))
                        } else {
                            viewModel.haptic(HapticPattern.ERROR)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = palette.primary.copy(alpha = pulseFlashAlpha), radius = size.minDimension / 2f, center = center)
                drawCircle(color = palette.primaryDim.copy(alpha = 0.5f), radius = 40f, center = center)
                nodes.forEach { node ->
                    val rad = Math.toRadians(node.angle.toDouble())
                    val x = center.x + node.radius * cos(rad).toFloat()
                    val y = center.y + node.radius * sin(rad).toFloat()
                    drawCircle(color = palette.primaryBright, radius = 8f, center = Offset(x, y))
                    drawLine(color = palette.primary.copy(alpha = 0.3f), start = center, end = Offset(x, y), strokeWidth = 2f)
                }
            }
            Text(
                "Tap to inject a core",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
            )
        }

        Text("THEMES", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            items(ThemeId.values().toList()) { theme ->
                val unlocked = progress.unlockedThemes.split(",").contains(theme.name)
                UnlockChip(
                    label = theme.displayName,
                    cost = theme.unlockCost,
                    unlocked = unlocked,
                    active = progress.activeTheme == theme.name
                ) {
                    if (unlocked) {
                        viewModel.setActiveTheme(theme)
                    } else {
                        viewModel.unlockTheme(theme, theme.unlockCost) { }
                    }
                }
            }
        }

        Text("AUDIO PROFILES", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            items(AudioProfile.values().toList()) { profile ->
                val unlocked = progress.unlockedAudioProfiles.split(",").contains(profile.name)
                UnlockChip(label = profile.name.replace("_", " "), cost = 3, unlocked = unlocked, active = progress.activeAudioProfile == profile.name) {
                    if (unlocked) viewModel.setActiveAudioProfile(profile) else viewModel.unlockAudioProfile(profile, 3) { }
                }
            }
        }

        Text("SOUNDSCAPES", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            items(SoundscapeId.values().toList()) { soundscape ->
                val unlocked = progress.unlockedSoundscapes.split(",").contains(soundscape.name)
                UnlockChip(label = soundscape.name.replace("_", " "), cost = 4, unlocked = unlocked, active = progress.activeSoundscape == soundscape.name) {
                    if (unlocked) viewModel.setActiveSoundscape(soundscape) else viewModel.unlockSoundscape(soundscape, 4) { }
                }
            }
        }
    }
}

@Composable
private fun UnlockChip(label: String, cost: Int, unlocked: Boolean, active: Boolean, onClick: () -> Unit) {
    val palette = LocalAccentPalette.current
    Box(
        modifier = Modifier
            .background(
                if (active) palette.primary else MaterialTheme.colorScheme.surface,
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            if (unlocked) label else "$label ($cost)",
            color = if (active) palette.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = if (unlocked) 1f else 0.5f)
        )
    }
}

private fun currentAudioProfile(name: String): AudioProfile =
    AudioProfile.values().find { it.name == name } ?: AudioProfile.CRYSTAL_CHIMES

private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectTapInjectCore(
    viewModel: DopamineViewModel,
    onResult: (Boolean) -> Unit
) {
    detectTapGestures {
        viewModel.spendCoreForReactorPulse(onResult)
    }
}
