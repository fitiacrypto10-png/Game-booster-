package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassFillStrong
import com.example.ui.theme.HyperIndigo
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonEmerald
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GameSpaceIntroAnimation(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardScale = remember { Animatable(0.76f) }
    val contentAlpha = remember { Animatable(0f) }
    val rippleProgress = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            contentAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            rippleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing)
            )
        }
        launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1450, easing = FastOutSlowInEasing)
            )
        }
        delay(1650)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .testTag("game_space_intro_overlay"),
        contentAlignment = Alignment.Center
    ) {
        HyperAmbientMeshBackground(
            primaryGlow = ElectricCyan,
            secondaryGlow = HyperIndigo
        )

        // Concentric iOS / HyperOS Luminous Fluid Ripples
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = minOf(size.width, size.height) * 0.65f
            val r1 = maxR * rippleProgress.value
            val r2 = maxR * ((rippleProgress.value * 1.25f).coerceAtMost(1f))

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, ElectricCyan.copy(alpha = 0.25f * (1f - rippleProgress.value))),
                    center = center,
                    radius = r1.coerceAtLeast(1f)
                ),
                center = center,
                radius = r1.coerceAtLeast(1f),
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = HyperIndigo.copy(alpha = 0.35f * (1f - rippleProgress.value)),
                center = center,
                radius = r2.coerceAtLeast(1f),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // Frosted Squircle Welcome Capsule
        HyperGlassSurface(
            modifier = Modifier
                .scale(cardScale.value)
                .alpha(contentAlpha.value),
            shape = RoundedCornerShape(32.dp),
            fillColor = GlassFillStrong,
            accentBorder = ElectricCyan
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_launcher_emblem_1796545379863),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(22.dp))
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.intro_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = ElectricCyan,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { progress.value },
                        modifier = Modifier
                            .width(230.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = ElectricCyan,
                        trackColor = Color.White.copy(alpha = 0.14f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.intro_initializing),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = NeonEmerald
                        )
                        Text(
                            text = "•",
                            color = CrimsonAlert
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.intro_tap_skip),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
        )
    }
}
