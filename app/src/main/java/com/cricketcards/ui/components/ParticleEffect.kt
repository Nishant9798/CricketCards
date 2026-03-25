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
 * Spark particles that burst outward - used for winning stat selection.
 */
@Composable
fun SparkEffect(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFFFD700),
    particleCount: Int = 30
) {
    val particles = remember {
        List(particleCount) {
            SparkParticle(
                angle = Random.nextFloat() * 360f,
                speed = 2f + Random.nextFloat() * 5f,
                size = 2f + Random.nextFloat() * 4f,
                color = listOf(
                    Color(0xFFFFD700),
                    Color(0xFFFFA000),
                    Color.White,
                    Color(0xFF4CAF50),
                    Color(0xFFFF6F00)
                ).random(),
                lifetime = 0.6f + Random.nextFloat() * 0.6f
            )
        }
    }

    val animProgress by rememberInfiniteTransition(label = "spark").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkProgress"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val centerX = size.width / 2
        val centerY = size.height / 2

        particles.forEach { p ->
            val progress = (animProgress * 1.5f).coerceAtMost(1f)
            if (progress < p.lifetime) {
                val t = progress / p.lifetime
                val dist = p.speed * t * 60f
                val alpha = (1f - t).coerceIn(0f, 1f)
                val angleRad = Math.toRadians(p.angle.toDouble())
                val x = centerX + cos(angleRad).toFloat() * dist
                val y = centerY + sin(angleRad).toFloat() * dist

                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.size * (1f - t * 0.5f),
                    center = Offset(x, y)
                )
            }
        }
    }
}

private data class SparkParticle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val lifetime: Float
)

/**
 * Dust/ember particles that float upward - used for losing rounds.
 */
@Composable
fun EmberEffect(
    modifier: Modifier = Modifier,
    particleCount: Int = 20
) {
    val particles = remember {
        List(particleCount) {
            EmberParticle(
                x = Random.nextFloat(),
                startY = 0.8f + Random.nextFloat() * 0.3f,
                speed = 0.3f + Random.nextFloat() * 0.5f,
                size = 1.5f + Random.nextFloat() * 3f,
                drift = (Random.nextFloat() - 0.5f) * 0.3f,
                color = listOf(
                    Color(0xFFE53935),
                    Color(0xFFFF6F00),
                    Color(0xFF795548),
                    Color(0xFF9E9E9E)
                ).random(),
                delay = Random.nextFloat()
            )
        }
    }

    val animProgress by rememberInfiniteTransition(label = "ember").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "emberProgress"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        particles.forEach { p ->
            val t = ((animProgress + p.delay) % 1f)
            val alpha = if (t < 0.1f) t / 0.1f else if (t > 0.7f) (1f - t) / 0.3f else 1f
            val x = (p.x + p.drift * t) * size.width
            val y = (p.startY - p.speed * t) * size.height

            drawCircle(
                color = p.color.copy(alpha = alpha.coerceIn(0f, 0.6f)),
                radius = p.size,
                center = Offset(x, y)
            )
        }
    }
}

private data class EmberParticle(
    val x: Float,
    val startY: Float,
    val speed: Float,
    val size: Float,
    val drift: Float,
    val color: Color,
    val delay: Float
)
