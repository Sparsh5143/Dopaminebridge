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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.dopaminebridge.app.sensory.HapticPattern
import com.dopaminebridge.app.ui.theme.LocalAccentPalette
import com.dopaminebridge.app.viewmodel.DopamineViewModel
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

private const val GRID_COLS = 24
private const val GRID_ROWS = 40
private const val DURATION_SECONDS = 45
private const val CLEAR_THRESHOLD = 0.92f

private class DustMote(var x: Float, var y: Float, var speed: Float, var radius: Float, var alpha: Float)

@Composable
fun FogClearScreen(viewModel: DopamineViewModel, onComplete: (loopMode: Boolean) -> Unit) {
    val palette = LocalAccentPalette.current
    val state by viewModel.uiState.collectAsState()

    val cleared = remember { mutableStateOf(BooleanArray(GRID_COLS * GRID_ROWS)) }
    var clearedFraction by remember { mutableFloatStateOf(0f) }
    var elapsedSeconds by remember { mutableFloatStateOf(0f) }
    var finished by remember { mutableStateOf(false) }
    var sparkTrail by remember { mutableStateOf(listOf<Pair<Float, Float>>()) }

    val dustMotes = remember {
        List(24) {
            DustMote(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                speed = 0.01f + Random.nextFloat() * 0.02f,
                radius = 1.5f + Random.nextFloat() * 2.5f,
                alpha = 0.1f + Random.nextFloat() * 0.25f
            )
        }
    }

    LaunchedEffect(Unit) {
        while (!finished) {
            delay(100)
            elapsedSeconds += 0.1f
            dustMotes.forEach { it.y -= it.speed * 0.016f; if (it.y < 0f) it.y = 1f }
            if (elapsedSeconds >= DURATION_SECONDS && !finished) {
                finished = true
            }
        }
    }

    LaunchedEffect(finished) {
        if (finished) {
            viewModel.sensoryEngine.playChord(listOf(523.25, 659.25, 783.99, 1046.50))
            viewModel.haptic(HapticPattern.SUCCESS)
            delay(700)
            onComplete(state.loopActive)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050508))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .pointerInput(finished) {
                    if (finished) return@pointerInput
                    detectDragGestures(
                        onDrag = { change, _ ->
                            val cellW = size.width / GRID_COLS
                            val cellH = size.height / GRID_ROWS
                            val col = (change.position.x / cellW).toInt().coerceIn(0, GRID_COLS - 1)
                            val row = (change.position.y / cellH).toInt().coerceIn(0, GRID_ROWS - 1)
                            val radius = 1
                            val arr = cleared.value
                            var newlyCleared = false
                            for (dr in -radius..radius) {
                                for (dc in -radius..radius) {
                                    val r = row + dr
                                    val c = col + dc
                                    if (r in 0 until GRID_ROWS && c in 0 until GRID_COLS) {
                                        val idx = r * GRID_COLS + c
                                        if (!arr[idx]) {
                                            arr[idx] = true
                                            newlyCleared = true
                                        }
                                    }
                                }
                            }
                            if (newlyCleared) {
                                cleared.value = arr.copyOf()
                                clearedFraction = arr.count { it }.toFloat() / arr.size
                                sparkTrail = (sparkTrail + (change.position.x to change.position.y)).takeLast(14)
                                viewModel.haptic(HapticPattern.TICK)
                                if ((clearedFraction * 100).toInt() % 8 == 0) {
                                    viewModel.sensoryEngine.playAscendingChime((clearedFraction * 20).toInt())
                                }
                                if (clearedFraction >= CLEAR_THRESHOLD && !finished) {
                                    finished = true
                                }
                            }
                        }
                    )
                }
        ) {
            drawRect(color = Color(0xFF0A0A14))

            val cellW = size.width / GRID_COLS
            val cellH = size.height / GRID_ROWS
            val arr = cleared.value
            for (r in 0 until GRID_ROWS) {
                for (c in 0 until GRID_COLS) {
                    if (!arr[r * GRID_COLS + c]) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF2A2A3A).copy(alpha = 0.9f), Color(0xFF14141E).copy(alpha = 0.95f))
                            ),
                            topLeft = androidx.compose.ui.geometry.Offset(c * cellW, r * cellH),
                            size = androidx.compose.ui.geometry.Size(cellW, cellH)
                        )
                    }
                }
            }

            dustMotes.forEach { mote ->
                drawCircle(
                    color = Color.White.copy(alpha = mote.alpha),
                    radius = mote.radius,
                    center = androidx.compose.ui.geometry.Offset(mote.x * size.width, mote.y * size.height)
                )
            }

            sparkTrail.forEachIndexed { index, (x, y) ->
                val fraction = (index + 1f) / sparkTrail.size
                drawCircle(
                    color = palette.primary.copy(alpha = fraction * 0.8f),
                    radius = 6f * fraction,
                    center = androidx.compose.ui.geometry.Offset(x, y)
                )
            }

            for (r in 0 until GRID_ROWS) {
                for (c in 0 until GRID_COLS) {
                    if (arr[r * GRID_COLS + c]) {
                        drawRect(
                            color = Color.Transparent,
                            topLeft = androidx.compose.ui.geometry.Offset(c * cellW, r * cellH),
                            size = androidx.compose.ui.geometry.Size(cellW, cellH),
                            blendMode = BlendMode.Clear
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                state.primaryTarget.ifBlank { "Your target awaits beneath the fog" },
                style = MaterialTheme.typography.headlineMedium,
                color = palette.primaryBright,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 140.dp)
            )
        }

        Text(
            text = "${(clearedFraction * 100).toInt()}% cleared  ·  ${DURATION_SECONDS - elapsedSeconds.toInt()}s",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp)
        )
    }
}
