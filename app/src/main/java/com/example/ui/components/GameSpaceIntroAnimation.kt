package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmberBoost
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val CyberTeal = Color(0xFF19E6C1)
private val IntroDeepBg = Color(0xFF050409)

@Composable
fun GameSpaceIntroAnimation(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var skipped by remember { mutableStateOf(false) }

    // 1) 7 sweeping streaks progress (0f..1f)
    val streakProgress = remember { List(7) { Animatable(0f) } }
    // 2) Lightning bolt path draw & fill
    val boltDrawProgress = remember { Animatable(0f) }
    val boltFillAlpha = remember { Animatable(0f) }
    // 3) Staggered title letters ("ESPACE GAMING PRO")
    val titleChars = remember { "ESPACE GAMING PRO".toList() }
    val charProgress = remember { List(titleChars.size) { Animatable(0f) } }
    // 4) Gradient loading bar
    val loadBarProgress = remember { Animatable(0f) }
    // 5) Exit zoom-out
    val exitProgress = remember { Animatable(0f) }
    val tipAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Launch 7 horizontal light streaks
        streakProgress.forEachIndexed { idx, anim ->
            launch {
                delay(idx * 110L)
                anim.animateTo(1f, tween(durationMillis = 1050, easing = FastOutSlowInEasing))
            }
        }
        // Draw lightning bolt stroke -> fill
        launch {
            delay(180L)
            boltDrawProgress.animateTo(1f, tween(durationMillis = 950, easing = FastOutSlowInEasing))
            boltFillAlpha.animateTo(0.92f, tween(durationMillis = 480, easing = LinearEasing))
        }
        // Staggered letter rise-up reveal
        launch {
            delay(950L)
            titleChars.forEachIndexed { idx, animIdx ->
                launch {
                    delay(idx * 45L)
                    charProgress[idx].animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
            }
        }
        // Gradient loading bar
        launch {
            delay(280L)
            loadBarProgress.animateTo(1f, tween(durationMillis = 2050, easing = FastOutSlowInEasing))
        }
        // Tap to skip hint
        launch {
            delay(1500L)
            tipAlpha.animateTo(0.68f, tween(450))
        }

        delay(2750L)
        if (!skipped) {
            exitProgress.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
            onFinished()
        }
    }

    val exitScale = 1f + 0.55f * exitProgress.value
    val exitAlpha = (1f - exitProgress.value).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(IntroDeepBg.copy(alpha = exitAlpha))
            .graphicsLayer {
                scaleX = exitScale
                scaleY = exitScale
                alpha = exitAlpha
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (!skipped) {
                        skipped = true
                        onFinished()
                    }
                }
            )
            .testTag("game_space_intro_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Sweeping cyber-teal horizontal light streaks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val streakWidth = w * 0.62f

            streakProgress.forEachIndexed { idx, anim ->
                val p = anim.value
                if (p > 0f && p < 1f) {
                    val y = h * (0.08f + idx * 0.13f)
                    val startX = -streakWidth + (w + streakWidth * 1.4f) * p
                    val streakAlpha = (0.4f + (idx % 3) * 0.2f) * (1f - (p * 0.35f))
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                CyberTeal.copy(alpha = streakAlpha),
                                Color.Transparent
                            ),
                            startX = startX,
                            endX = startX + streakWidth
                        ),
                        topLeft = Offset(startX, y),
                        size = Size(streakWidth, 2.2.dp.toPx())
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            // Animated SVG-style Lightning Bolt (M13 2 4 14h7l-1 8 9-12h-7l1-8z scaled to 24x24 viewport)
            Canvas(modifier = Modifier.size(86.dp)) {
                val scaleX = size.width / 24f
                val scaleY = size.height / 24f

                val boltPath = Path().apply {
                    moveTo(13f * scaleX, 2f * scaleY)
                    lineTo(4f * scaleX, 14f * scaleY)
                    lineTo(11f * scaleX, 14f * scaleY)
                    lineTo(10f * scaleX, 22f * scaleY)
                    lineTo(19f * scaleX, 10f * scaleY)
                    lineTo(12f * scaleX, 10f * scaleY)
                    close()
                }

                // Ambient glow behind bolt
                val glowAlpha = (boltDrawProgress.value * 0.24f) + (boltFillAlpha.value * 0.28f)
                if (glowAlpha > 0f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(CyberTeal.copy(alpha = glowAlpha), Color.Transparent),
                            center = center,
                            radius = size.minDimension * 0.85f
                        ),
                        center = center,
                        radius = size.minDimension * 0.85f
                    )
                }

                // Fill fade-in
                if (boltFillAlpha.value > 0f) {
                    drawPath(
                        path = boltPath,
                        color = CyberTeal.copy(alpha = boltFillAlpha.value)
                    )
                }

                // Partial stroke trace
                val measure = PathMeasure().apply { setPath(boltPath, true) }
                val drawnPath = Path()
                measure.getSegment(0f, measure.length * boltDrawProgress.value, drawnPath, true)
                drawPath(
                    path = drawnPath,
                    color = CyberTeal,
                    style = Stroke(
                        width = 2.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Staggered letter-by-letter reveal: ESPACE GAMING PRO
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                titleChars.forEachIndexed { idx, ch ->
                    val p = charProgress[idx].value
                    Text(
                        text = if (ch == ' ') "\u00A0" else ch.toString(),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.2.sp
                        ),
                        color = Color.White,
                        modifier = Modifier.graphicsLayer {
                            alpha = p
                            translationY = (1f - p) * 14.dp.toPx()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Crimson -> Amber Gradient Loading Bar
            Box(
                modifier = Modifier
                    .width(196.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val fillW = size.width * loadBarProgress.value
                    if (fillW > 0f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(CrimsonAlert, AmberBoost)),
                            size = Size(fillW, size.height),
                            cornerRadius = CornerRadius(999f, 999f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.intro_tap_skip),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = Color.White,
                modifier = Modifier.alpha(tipAlpha.value)
            )
        }
    }
}
