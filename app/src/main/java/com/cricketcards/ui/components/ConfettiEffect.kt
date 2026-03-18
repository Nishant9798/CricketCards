package com.cricketcards.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlinx.coroutines.isActive
import kotlin.random.Random

private data class ConfettiParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var rotation: Float,
    var rotationSpeed: Float,
    var color: Color,
    var size: Float,
    var alpha: Float,
    var isCircle: Boolean
)

@Composable
fun ConfettiEffect() {
    val colors = remember {
        listOf(
            Color(0xFFFFD700), // Gold
            Color(0xFF43A047), // Green
            Color(0xFFFFFFFF), // White
            Color(0xFF81C784), // Light green
            Color(0xFFFFC107), // Amber
            Color(0xFF26A69A), // Teal
        )
    }

    var particles by remember { mutableStateOf(emptyList<ConfettiParticle>()) }
    var lastTime by remember { mutableLongStateOf(0L) }
    var spawned by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val startTime = withFrameMillis { it }
        lastTime = startTime

        while (isActive) {
            withFrameMillis { frameTime ->
                val elapsed = (frameTime - startTime) / 1000f // seconds since start
                val dt = (frameTime - lastTime).coerceIn(0, 50) / 1000f
                lastTime = frameTime

                // Spawn particles in bursts during first 0.6s
                val toSpawn = if (elapsed < 0.6f && spawned < 100) {
                    val target = (elapsed / 0.6f * 100).toInt().coerceAtMost(100)
                    val count = target - spawned
                    spawned = target
                    count
                } else 0

                val newParticles = (0 until toSpawn).map {
                    ConfettiParticle(
                        x = Random.nextFloat(),
                        y = Random.nextFloat() * -0.2f, // start above screen
                        vx = (Random.nextFloat() - 0.5f) * 0.3f,
                        vy = Random.nextFloat() * 0.15f + 0.1f,
                        rotation = Random.nextFloat() * 360f,
                        rotationSpeed = (Random.nextFloat() - 0.5f) * 300f,
                        color = colors.random(),
                        size = Random.nextFloat() * 8f + 4f,
                        alpha = 1f,
                        isCircle = Random.nextBoolean()
                    )
                }

                particles = (particles + newParticles).mapNotNull { p ->
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.vy += 0.25f * dt // gravity
                    p.vx += (Random.nextFloat() - 0.5f) * 0.5f * dt // drift
                    p.rotation += p.rotationSpeed * dt

                    // Fade after 2 seconds
                    if (elapsed > 2f) {
                        p.alpha = (p.alpha - dt * 0.5f).coerceAtLeast(0f)
                    }

                    if (p.y > 1.3f || p.alpha <= 0f) null else p
                }
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        for (p in particles) {
            val px = p.x * size.width
            val py = p.y * size.height
            val c = p.color.copy(alpha = p.alpha)

            if (p.isCircle) {
                drawCircle(color = c, radius = p.size, center = Offset(px, py))
            } else {
                rotate(p.rotation, pivot = Offset(px, py)) {
                    drawRect(
                        color = c,
                        topLeft = Offset(px - p.size / 2, py - p.size),
                        size = Size(p.size, p.size * 2)
                    )
                }
            }
        }
    }
}
