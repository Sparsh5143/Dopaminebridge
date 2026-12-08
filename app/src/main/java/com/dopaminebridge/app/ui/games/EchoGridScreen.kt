package com.dopaminebridge.app.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.dopaminebridge.app.ui.theme.LocalAccentPalette
import com.dopaminebridge.app.viewmodel.DopamineViewModel
import kotlinx.coroutines.delay
import kotlin.random.Random

private val GRID_FREQUENCIES = doubleArrayOf(
    261.63, 293.66, 329.63,
    392.00, 440.00, 523.25,
    587.33, 659.25, 783.99
)
private const val DURATION_SECONDS = 90
private const val LOOKBACK = 3
private const val MIN_INTERVAL_MS = 1000L
private const val MAX_INTERVAL_MS = 1800L
private const val ROLLING_WINDOW = 4

@Composable
fun EchoGridScreen(viewModel: DopamineViewModel, onComplete: () -> Unit) {
    val palette = LocalAccentPalette.current

    var sequence by remember { mutableStateOf(listOf<Int>()) }
    var highlightedTile by remember { mutableIntStateOf(-1) }
    var selectedTile by remember { mutableStateOf<Int?>(null) }
    var feedback by remember { mutableStateOf<Boolean?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var beatIntervalMs by remember { mutableIntStateOf(1500) }
    var finished by remember { mutableStateOf(false) }
    val recentResults = remember { mutableStateOf(listOf<Boolean>()) }
    var canAnswer by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (!finished && elapsedSeconds < DURATION_SECONDS) {
            val nextTile = Random.nextInt(9)
            sequence = sequence + nextTile
            highlightedTile = nextTile
            selectedTile = null
            feedback = null
            canAnswer = sequence.size > LOOKBACK
            viewModel.sensoryEngine.playTone(GRID_FREQUENCIES[nextTile], 160)
            viewModel.haptic(HapticPattern.TICK)
            delay(220)
            highlightedTile = -1
            delay((beatIntervalMs - 220).coerceAtLeast(300).toLong())

            elapsedSeconds += beatIntervalMs / 1000
            val window = recentResults.value.takeLast(ROLLING_WINDOW)
            if (window.size >= ROLLING_WINDOW) {
                val accuracy = window.count { it }.toFloat() / window.size
                beatIntervalMs = when {
                    accuracy > 0.85f -> (beatIntervalMs - 200).coerceAtLeast(MIN_INTERVAL_MS.toInt())
                    accuracy < 0.5f -> (beatIntervalMs + 150).coerceAtMost(MAX_INTERVAL_MS.toInt())
                    else -> beatIntervalMs
                }
            }
        }
        finished = true
        delay(400)
        onComplete()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Echo Grid", style = MaterialTheme.typography.headlineMedium, color = palette.primaryBright)
        Text(
            "Tap the tile from $LOOKBACK steps ago  ·  Score: $score  ·  ${DURATION_SECONDS - elapsedSeconds}s",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )

        androidx.compose.foundation.layout.Spacer(Modifier.padding(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(9) { index ->
                val isHighlighted = highlightedTile == index
                val isSelected = selectedTile == index
                val tileColor = when {
                    isHighlighted -> palette.primary
                    isSelected && feedback == true -> Color(0xFF00E676)
                    isSelected && feedback == false -> Color(0xFFFF2A5F)
                    else -> MaterialTheme.colorScheme.surface
                }
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .background(tileColor, RoundedCornerShape(16.dp))
                        .clickable(enabled = canAnswer && selectedTile == null) {
                            val targetIndexInSequence = sequence.size - 1 - LOOKBACK
                            if (targetIndexInSequence >= 0) {
                                val expected = sequence[targetIndexInSequence]
                                val correct = expected == index
                                selectedTile = index
                                feedback = correct
                                recentResults.value = recentResults.value + correct
                                if (correct) {
                                    score += 10
                                    viewModel.sensoryEngine.playTone(GRID_FREQUENCIES[index], 120)
                                    viewModel.haptic(HapticPattern.SUCCESS)
                                } else {
                                    viewModel.haptic(HapticPattern.ERROR)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {}
            }
        }
    }
}
