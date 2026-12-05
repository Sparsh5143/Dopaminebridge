package com.dopaminebridge.app.ui.focus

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dopaminebridge.app.sensory.HapticPattern
import com.dopaminebridge.app.sensory.SoundscapeId
import com.dopaminebridge.app.ui.theme.LocalAccentPalette
import com.dopaminebridge.app.viewmodel.DopamineViewModel

private val durationOptions = listOf(5, 15, 25, 45)

@Composable
fun FocusLockScreen(viewModel: DopamineViewModel, onDone: () -> Unit) {
    val palette = LocalAccentPalette.current
    val state by viewModel.uiState.collectAsState()
    var selectedDuration by remember { mutableIntStateOf(25) }
    var brownNoiseEnabled by remember { mutableStateOf(false) }
    var acknowledged by remember { mutableStateOf(false) }

    val timer = state.timer

    LaunchedEffect(timer.justCompleted) {
        if (timer.justCompleted && !acknowledged) {
            acknowledged = true
            viewModel.haptic(HapticPattern.SUCCESS)
            viewModel.sensoryEngine.playChord(listOf(523.25, 659.25, 783.99, 1046.50))
            viewModel.onFocusSessionAcknowledged(selectedDuration)
            if (brownNoiseEnabled) viewModel.sensoryEngine.stopSoundscape()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (!timer.isRunning && !acknowledged) {
            Text("Focus Lock", style = MaterialTheme.typography.headlineMedium, color = palette.primaryBright)
            Text(
                state.primaryTarget.ifBlank { "No target set" },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )
            androidx.compose.foundation.layout.Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                durationOptions.forEach { minutes ->
                    val selected = selectedDuration == minutes
                    Box(
                        modifier = Modifier
                            .background(
                                if (selected) palette.primary else MaterialTheme.colorScheme.surface,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedDuration = minutes }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            "${minutes}m",
                            color = if (selected) palette.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .background(
                        if (brownNoiseEnabled) palette.primaryDim else MaterialTheme.colorScheme.surface,
                        RoundedCornerShape(50)
                    )
                    .clickable {
                        brownNoiseEnabled = !brownNoiseEnabled
                        viewModel.toggleBrownNoise(brownNoiseEnabled && !timer.isRunning)
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(if (brownNoiseEnabled) "Brown Noise: ON" else "Brown Noise: OFF", color = MaterialTheme.colorScheme.onSurface)
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(28.dp))
            Button(
                onClick = {
                    acknowledged = false
                    viewModel.startFocusSession(selectedDuration)
                    if (brownNoiseEnabled) viewModel.sensoryEngine.startSoundscape(SoundscapeId.DEEP_BROWN_NOISE)
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text("LOCK IN $selectedDuration MIN", style = MaterialTheme.typography.titleLarge)
            }
        } else if (timer.isRunning) {
            val minutes = (timer.remainingMs / 60000).toInt()
            val seconds = ((timer.remainingMs % 60000) / 1000).toInt()
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .background(MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    String.format("%02d:%02d", minutes, seconds),
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.primaryBright
                )
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(20.dp))
            Text(timer.targetText.ifBlank { "Stay locked in" }, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
            androidx.compose.foundation.layout.Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    viewModel.stopFocusSession()
                    if (brownNoiseEnabled) viewModel.sensoryEngine.stopSoundscape()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text("End Session Early")
            }
        } else {
            Text("Sprint complete!", style = MaterialTheme.typography.headlineMedium, color = palette.primaryBright)
            Text("+${if (selectedDuration >= 45) 2 else 1} Energy Core", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
            androidx.compose.foundation.layout.Spacer(Modifier.height(24.dp))
            Button(onClick = onDone, colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)) {
                Text("Done")
            }
        }
    }
}
