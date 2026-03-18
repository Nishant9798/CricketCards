package com.cricketcards.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.isActive
import kotlin.random.Random

private data class RainDrop(
    var x: Float,
    var y: Float,
    var speed: Float,
    var length: Float,
    var alpha: Float
)

@Composable
fun DefeatEffect() {
    var drops by remember { mutableStateOf(emptyList<RainDrop>()) }
    var lastTime by remember { mutableLongStateOf(0L) }
    var vignetteAlpha by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        lastTime = withFrameMillis { it }

        while (isActive) {
            withFrameMillis { frameTime ->
                val dt = (frameTime - lastTime).coerceIn(0, 50) / 1000f
                lastTime = frameTime

                // Fade in vignette
                vignetteAlpha = (vignetteAlpha + dt * 0.8f).coerceAtMost(0.6f)

                // Spawn new drops
                val newDrops = if (drops.size < 50) {
                    (0 until 3).map {
                        RainDrop(
                            x = Random.nextFloat(),
                            y = -Random.nextFloat() * 0.1f,
                            speed = Random.nextFloat() * 0.6f + 0.4f,
                            length = Random.nextFloat() * 0.03f + 0.01f,
                            alpha = Random.nextFloat() * 0.3f + 0.1f
                        )
                    }
                } else emptyList()

                drops = (drops + newDrops).mapNotNull { d ->
                    d.y += d.speed * dt
                    d.x += (Random.nextFloat() - 0.5f) * 0.01f * dt

                    if (d.y > 1.1f) null else d
                }
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        // Rain drops
        val rainColor = Color(0xFF546E7A)
        for (d in drops) {
            val startX = d.x * size.width
            val startY = d.y * size.height
            val endY = startY + d.length * size.height

            drawLine(
                color = rainColor.copy(alpha = d.alpha),
                start = Offset(startX, startY),
                end = Offset(startX, endY),
                strokeWidth = 1.5f
            )
        }

        // Dark vignette overlay
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Black.copy(alpha = vignetteAlpha * 0.4f),
                    Color.Black.copy(alpha = vignetteAlpha * 0.7f)
                ),
                center = Offset(size.width / 2, size.height / 2),
                radius = size.width * 0.8f
            ),
            size = size
        )
    }
}
