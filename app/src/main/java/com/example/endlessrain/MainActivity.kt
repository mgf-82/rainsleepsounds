package com.example.endlessrain

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        setContent {
            EndlessRainApp(
                onPlayPause = { sendPlaybackCommand(RainPlaybackService.ACTION_PLAY_PAUSE) },
                onTimerSelected = ::setTimer,
            )
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        val hasPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun sendPlaybackCommand(action: String) {
        val intent = Intent(this, RainPlaybackService::class.java).setAction(action)
        ContextCompat.startForegroundService(this, intent)
    }

    private fun setTimer(option: TimerOption) {
        val intent = Intent(this, RainPlaybackService::class.java)
            .setAction(RainPlaybackService.ACTION_SET_TIMER)
            .putExtra(RainPlaybackService.EXTRA_TIMER_OPTION, option.name)
        if (option == TimerOption.Off) {
            startService(intent)
        } else {
            ContextCompat.startForegroundService(this, intent)
        }
    }
}

@Composable
private fun EndlessRainApp(
    onPlayPause: () -> Unit,
    onTimerSelected: (TimerOption) -> Unit,
) {
    val state by RainPlayerState.state.collectAsState()
    val colors = darkColorScheme(
        primary = Color(0xFF86D9C7),
        secondary = Color(0xFF90A9B9),
        background = Color(0xFF071014),
        surface = Color(0xFF071014),
        onPrimary = Color(0xFF061214),
        onBackground = Color(0xFFE4F1F2),
        onSurface = Color(0xFFE4F1F2),
    )

    MaterialTheme(colorScheme = colors) {
        Surface(modifier = Modifier.fillMaxSize()) {
            RainPlayerScreen(
                state = state,
                onPlayPause = onPlayPause,
                onTimerSelected = onTimerSelected,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun RainPlayerScreen(
    state: PlaybackUiState,
    onPlayPause: () -> Unit,
    onTimerSelected: (TimerOption) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF050A0D),
                        Color(0xFF0A1820),
                        Color(0xFF112B35),
                    ),
                ),
            )
            .padding(horizontal = 24.dp, vertical = 36.dp),
    ) {
        CloudTexture(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "Endless Rain",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFEAF7F5),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = playbackStatus(state),
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFAFC9D0),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(44.dp))
            Button(
                onClick = onPlayPause,
                modifier = Modifier
                    .size(168.dp)
                    .clip(CircleShape),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.isPlaying) Color(0xFF0E3038) else Color(0xFF7BD3BF),
                    contentColor = if (state.isPlaying) Color(0xFFEAF7F5) else Color(0xFF061214),
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
            ) {
                Text(
                    text = if (state.isPlaying) "Pause" else "Play",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(44.dp))
            Text(
                text = "Timer",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFEAF7F5),
            )
            Spacer(modifier = Modifier.height(14.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TimerOption.entries.forEach { option ->
                    FilterChip(
                        selected = state.timerOption == option,
                        onClick = {
                            if (state.timerOption != option) {
                                onTimerSelected(option)
                            }
                        },
                        label = {
                            Text(
                                text = option.label,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        },
                        shape = RoundedCornerShape(8.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.BottomCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (state.isPlaying) Color(0xFF7BD3BF) else Color(0xFF667D86)),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = if (state.isPlaying) "Playing in background" else "Ready",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFAFC9D0),
            )
        }
    }
}

@Composable
private fun CloudTexture(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCloud(0.16f, 0.16f, 0.36f, Color.White.copy(alpha = 0.035f))
        drawCloud(0.78f, 0.24f, 0.42f, Color(0xFF9EC4D0).copy(alpha = 0.055f))
        drawCloud(0.28f, 0.74f, 0.50f, Color(0xFF7A9BA8).copy(alpha = 0.045f))
        drawCircle(Color(0xFFB8D8DF).copy(alpha = 0.025f), radius = size.minDimension * 0.42f, center = center)
    }
}

private fun DrawScope.drawCloud(x: Float, y: Float, scale: Float, color: Color) {
    val w = size.width
    val h = size.height
    val base = size.minDimension * scale
    val centerX = w * x
    val centerY = h * y
    drawCircle(color, radius = base * 0.26f, center = androidx.compose.ui.geometry.Offset(centerX - base * 0.22f, centerY))
    drawCircle(color, radius = base * 0.34f, center = androidx.compose.ui.geometry.Offset(centerX, centerY - base * 0.08f))
    drawCircle(color, radius = base * 0.24f, center = androidx.compose.ui.geometry.Offset(centerX + base * 0.30f, centerY + base * 0.02f))
    drawCircle(color, radius = base * 0.18f, center = androidx.compose.ui.geometry.Offset(centerX + base * 0.52f, centerY + base * 0.08f))
}

private fun playbackStatus(state: PlaybackUiState): String {
    if (!state.isPlaying) return "Ready to play all night"
    if (state.timerOption == TimerOption.Off) return "Playing until you stop it"
    return state.remainingMillis?.let { "Stops in ${formatRemaining(it)}" } ?: "Timer set"
}

private fun formatRemaining(remainingMillis: Long): String {
    val totalMinutes = (remainingMillis + 59_999L) / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
}
