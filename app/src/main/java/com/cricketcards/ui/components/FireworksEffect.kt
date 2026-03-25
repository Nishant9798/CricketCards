package com.cricketcards.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Full-screen fireworks effect for victory celebrations.
 * Multiple firework bursts with trails and fading particles.
 */
@Composable
fun FireworksEffect(modifier: Modifier = Modifier) {
    val fireworks = remember {
        List(6) { i ->
            FireworkBurst(
                centerX = 0.15f + Random.nextFloat() * 0.7f,
                centerY = 0.15f + Random.nextFloat() * 0.4f,
                delay = i * 0.15f,
                particleCount = 24 + Random.nextInt(16),
                baseColor = listOf(
                    Color(0xFFFFD700), // Gold
                    Color(0xFF4CAF50), // Green
                    Color(0xFF2196F3), // Blue
                    Color(0xFFFF5722), // Orange
                    Color(0xFFE91E63), // Pink
                    Color(0xFF9C27B0)  // Purple
                )[i % 6],
                particles = List(24 + Random.nextInt(16)) {
                    FireworkParticle(
                        angle = Random.nextFloat() * 360f,
                        speed = 1.5f + Random.nextFloat() * 3f,
                        size = 2f + Random.nextFloat() * 4f,
                        decay = 0.5f + Random.nextFloat() * 0.5f
                    )
                }
            )
        }
    }

    val animProgress by rememberInfiniteTransition(label = "firework").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fireworkProgress"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        fireworks.forEach { burst ->
            val t = ((animProgress + burst.delay) % 1f)

            // Rising trail (first 30% of animation)
            if (t < 0.3f) {
                val trailT = t / 0.3f
                val trailX = burst.centerX * size.width
                val trailY = size.height - (size.height * (1f - burst.centerY) * trailT)
                val trailAlpha = (1f - trailT) * 0.8f

                drawCircle(
                    color = Color.White.copy(alpha = trailAlpha),
                    radius = 3f,
                    center = Offset(trailX, trailY)
                )
                // Trail sparkle
                drawCircle(
                    color = burst.baseColor.copy(alpha = trailAlpha * 0.5f),
                    radius = 6f,
                    center = Offset(trailX, trailY)
                )
            }

            // Burst (after 30%)
            if (t >= 0.3f) {
                val burstT = (t - 0.3f) / 0.7f // 0 to 1 over remaining time
                val cx = burst.centerX * size.width
                val cy = burst.centerY * size.height

                burst.particles.forEach { particle ->
                    val dist = particle.speed * burstT * 80f
                    val gravity = burstT * burstT * 30f // gravity pull
                    val alpha = ((1f - burstT) * particle.decay).coerceIn(0f, 1f)

                    if (alpha > 0.01f) {
                        val angleRad = Math.toRadians(particle.angle.toDouble())
                        val px = cx + cos(angleRad).toFloat() * dist
                        val py = cy + sin(angleRad).toFloat() * dist + gravity

                        // Main particle
                        drawCircle(
                            color = burst.baseColor.copy(alpha = alpha),
                            radius = particle.size * (1f - burstT * 0.6f),
                            center = Offset(px, py)
                        )

                        // Glow
                        drawCircle(
                            color = Color.White.copy(alpha = alpha * 0.3f),
                            radius = particle.size * 2f * (1f - burstT * 0.8f),
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }
    }
}

private data class FireworkBurst(
    val centerX: Float,
    val centerY: Float,
    val delay: Float,
    val particleCount: Int,
    val baseColor: Color,
    val particles: List<FireworkParticle>
)

private data class FireworkParticle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val decay: Float
)
