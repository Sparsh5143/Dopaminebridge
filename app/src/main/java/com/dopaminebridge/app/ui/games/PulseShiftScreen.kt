package com.dopaminebridge.app.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.dopaminebridge.app.sensory.HapticPattern
import com.dopaminebridge.app.ui.theme.AmberDiamond
import com.dopaminebridge.app.ui.theme.CrimsonWarning
import com.dopaminebridge.app.ui.theme.CyanHexagon
import com.dopaminebridge.app.viewmodel.DopamineViewModel
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

private const val DURATION_SECONDS = 90
private const val STOP_SIGNAL_PROBABILITY = 0.25
private const val FREEZE_WINDOW_MS = 1100L
private const val SPAWN_INTERVAL_MS = 1400L

private enum class SignalKind { CYAN_LEFT, AMBER_RIGHT, STOP }

private data class ActiveSignal(
    val kind: SignalKind,
    val spawnedAtMs: Long,
    var resolved: Boolean = false,
    var frozen: Boolean = false
)

@Composable
fun PulseShiftScreen(viewModel: DopamineViewModel, onComplete: (loopMode: Boolean) -> Unit) {
    val state by viewModel.uiState.collectAsState()

    var elapsedSeconds by remember { mutableFloatStateOf(0f) }
    var finished by remember { mutableStateOf(false) }
    var combo by remember { mutableIntStateOf(0) }
    var impulseBlockedCount by remember { mutableIntStateOf(0) }
    var reactionTimeMs by remember { mutableFloatStateOf(0f) }
    var impulseScore by remember { mutableIntStateOf(0) }
    var activeSignal by remember { mutableStateOf<ActiveSignal?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var touchActiveSinceSpawn by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val startTime = System.currentTimeMillis()
        while (!finished) {
            val isStop = Random.nextDouble() < STOP_SIGNAL_PROBABILITY
            touchActiveSinceSpawn = false
            activeSignal = ActiveSignal(
                kind = if (isStop) SignalKind.STOP else if (Random.nextBoolean()) SignalKind.CYAN_LEFT else SignalKind.AMBER_RIGHT,
                spawnedAtMs = System.currentTimeMillis()
            )
            if (isStop) {
                viewModel.sensoryEngine.playTone(80.0, 220, volume = 0.5f)
            }
            delay(SPAWN_INTERVAL_MS)
            val signal = activeSignal
            if (signal != null && !signal.resolved && signal.kind == SignalKind.STOP) {
                if (!touchActiveSinceSpawn) {
                    impulseBlockedCount++
                    impulseScore += 15
                    viewModel.sensoryEngine.playChord(listOf(392.0, 523.25))
                    viewModel.haptic(HapticPattern.SUCCESS)
                } else {
                    viewModel.haptic(HapticPattern.ERROR)
                }
            }
            elapsedSeconds += SPAWN_INTERVAL_MS / 1000f
            if (elapsedSeconds >= DURATION_SECONDS) finished = true
        }
    }

    LaunchedEffect(finished) {
        if (finished) {
            viewModel.sensoryEngine.playChord(listOf(440.0, 554.37, 659.25))
            delay(500)
            onComplete(state.loopActive)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050508))
            .pointerInput(activeSignal) {
                detectDragGestures(
                    onDragStart = { touchActiveSinceSpawn = true },
                    onDrag = { change, drag ->
                        dragOffset += drag
                        change.consume()
                    },
                    onDragEnd = {
                        val signal = activeSignal
                        if (signal != null && !signal.resolved && signal.kind != SignalKind.STOP) {
                            val isLeft = dragOffset.x < -60f
                            val isRight = dragOffset.x > 60f
                            val expectedLeft = signal.kind == SignalKind.CYAN_LEFT
                            val correct = (isLeft && expectedLeft) || (isRight && !expectedLeft)
                            signal.resolved = true
                            val rt = (System.currentTimeMillis() - signal.spawnedAtMs).toFloat()
                            if (correct) {
                                combo++
                                impulseScore += 10
                                reactionTimeMs = rt
                                viewModel.sensoryEngine.playTone(if (expectedLeft) 659.25 else 523.25, 100)
                                viewModel.haptic(HapticPattern.TICK)
                            } else {
                                combo = 0
                                viewModel.haptic(HapticPattern.ERROR)
                            }
                        } else if (signal != null && signal.kind == SignalKind.STOP) {
                            combo = 0
                        }
                        dragOffset = Offset.Zero
                    }
                )
            }
    ) {
        val signal = activeSignal
        val isStopSignal = signal?.kind == SignalKind.STOP
        val signalColor = when (signal?.kind) {
            SignalKind.CYAN_LEFT -> CyanHexagon
            SignalKind.AMBER_RIGHT -> AmberDiamond
            SignalKind.STOP -> CrimsonWarning
            null -> Color.Gray
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2f + dragOffset.x
            val centerY = size.height / 2f + dragOffset.y * 0.3f

            for (i in 1..combo.coerceAtMost(10)) {
                drawCircle(
                    color = signalColor.copy(alpha = 0.15f * i / 10f),
                    radius = 90f + i * 14f,
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(width = 3f)
                )
            }

            if (signal?.kind == SignalKind.CYAN_LEFT || signal?.kind == SignalKind.AMBER_RIGHT) {
                drawCircle(color = signalColor.copy(alpha = 0.25f), radius = 110f, center = Offset(centerX, centerY))
                drawCircle(color = signalColor, radius = 60f, center = Offset(centerX, centerY), style = Stroke(width = 8f))
            } else if (isStopSignal) {
                drawCircle(color = signalColor.copy(alpha = 0.3f), radius = 130f, center = Offset(size.width / 2f, size.height / 2f))
                drawCircle(color = signalColor, radius = 90f, center = Offset(size.width / 2f, size.height / 2f), style = Stroke(width = 10f))
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isStopSignal) "FREEZE!" else "Swipe Left = Cyan · Right = Amber",
                style = MaterialTheme.typography.headlineMedium,
                color = if (isStopSignal) CrimsonWarning else Color.White.copy(alpha = 0.8f)
            )
        }

        Column(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Combo x$combo", style = MaterialTheme.typography.titleLarge, color = Color.White)
            Text("Reaction: ${reactionTimeMs.toInt()}ms  ·  Score: $impulseScore", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
            Text("Impulse Blocked: $impulseBlockedCount  ·  ${DURATION_SECONDS - elapsedSeconds.toInt()}s", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
        }
    }
}
