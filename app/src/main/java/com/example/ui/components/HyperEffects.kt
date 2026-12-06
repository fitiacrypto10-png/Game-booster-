package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ShizukuConnectionState
import com.example.ui.theme.AmberBoost
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassFill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBg
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private val CyberTeal = Color(0xFF19E6C1)

fun Modifier.hyperBounceClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.955f,
    enableRippleBurst: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "hyper_bounce_scale"
    )

    var lastPressOffset by remember { mutableStateOf<Offset?>(null) }
    val rippleAnim = remember { Animatable(0f) }

    LaunchedEffect(interactionSource, enableRippleBurst) {
        if (!enableRippleBurst) return@LaunchedEffect
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Press) {
                lastPressOffset = interaction.pressPosition
                rippleAnim.snapTo(0f)
                rippleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            val pressCenter = lastPressOffset
            val p = rippleAnim.value
            if (enableRippleBurst && pressCenter != null && p > 0f && p < 1f) {
                val maxR = max(size.width, size.height) * 1.1f
                val r = (maxR * p).coerceAtLeast(1f)
                val a = 0.42f * (1f - p)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = a), Color.Transparent),
                        center = pressCenter,
                        radius = r
                    ),
                    center = pressCenter,
                    radius = r
                )
            }
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
fun HyperAmbientMeshBackground(
    primaryGlow: Color,
    secondaryGlow: Color,
    modifier: Modifier = Modifier
) {
    val animatedPrimary by animateColorAsState(
        targetValue = primaryGlow,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "mesh_primary"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = secondaryGlow,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "mesh_secondary"
    )

    val transition = rememberInfiniteTransition(label = "ambient_mesh")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mesh_phase"
    )
    val driftBreath by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mesh_drift_breath"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = ObsidianBg)

        val w = size.width
        val h = size.height

        val orb1Center = Offset(
            x = w * (0.14f + 0.08f * cos(phase)),
            y = h * (0.16f + 0.10f * sin(phase))
        )
        val orb2Center = Offset(
            x = w * (0.86f + 0.07f * sin(phase * 0.8f)),
            y = h * (0.84f + 0.09f * cos(phase * 0.8f))
        )
        val orb3Center = Offset(
            x = w * (0.52f + 0.06f * sin(phase + 1.5f)),
            y = h * (0.22f + 0.06f * cos(phase + 1.5f))
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(animatedPrimary.copy(alpha = (0.34f * driftBreath).coerceAtMost(0.46f)), Color.Transparent),
                center = orb1Center,
                radius = w * 0.58f
            ),
            center = orb1Center,
            radius = w * 0.58f
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(animatedSecondary.copy(alpha = (0.24f * driftBreath).coerceAtMost(0.35f)), Color.Transparent),
                center = orb2Center,
                radius = w * 0.54f
            ),
            center = orb2Center,
            radius = w * 0.54f
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.05f), Color.Transparent),
                center = orb3Center,
                radius = w * 0.42f
            ),
            center = orb3Center,
            radius = w * 0.42f
        )
    }
}

@Composable
fun PulsingStatusDot(
    color: Color = CyberTeal,
    dotSize: Dp = 9.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "status_dot_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_progress"
    )

    Box(
        modifier = modifier.size(dotSize * 2.1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseR = dotSize.toPx() / 2f
            val haloR = baseR + (size.minDimension / 2f - baseR) * pulse
            drawCircle(
                color = color.copy(alpha = 0.65f * (1f - pulse)),
                center = center,
                radius = haloR
            )
            drawCircle(
                color = color,
                center = center,
                radius = baseR
            )
        }
    }
}

@Composable
fun MiniRamRingGauge(
    availableMb: Long,
    totalMb: Long,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val ratio = if (totalMb > 0L) (availableMb.toFloat() / totalMb.toFloat()).coerceIn(0.05f, 1f) else 0.4f
    val animatedSweep by animateFloatAsState(
        targetValue = ratio * 360f,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "ram_ring_sweep"
    )

    Canvas(modifier = modifier.size(20.dp)) {
        val strokePx = 2.6.dp.toPx()
        drawArc(
            color = Color.White.copy(alpha = 0.16f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
        drawArc(
            color = accentColor,
            startAngle = -90f,
            sweepAngle = animatedSweep,
            useCenter = false,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun HyperGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    fillColor: Color = GlassFill,
    accentBorder: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val borderBrush = if (accentBorder != null) {
        Brush.linearGradient(
            colors = listOf(
                accentBorder.copy(alpha = 0.78f),
                Color.White.copy(alpha = 0.14f),
                accentBorder.copy(alpha = 0.30f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.05f),
                Color.White.copy(alpha = 0.12f)
            )
        )
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = fillColor,
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = 0.dp
    ) {
        Box(content = content)
    }
}

@Composable
fun HyperDynamicIsland(
    state: ShizukuConnectionState,
    isBoosting: Boolean,
    onOpenShizukuApp: () -> Unit,
    onRequestPermission: () -> Unit,
    onRetryBind: () -> Unit,
    onOpenHelper: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillColor by animateColorAsState(
        targetValue = when {
            isBoosting -> ElectricCyan
            state is ShizukuConnectionState.NotRunning -> CrimsonAlert
            state is ShizukuConnectionState.BindingTimeout -> CrimsonAlert
            state is ShizukuConnectionState.Unauthorized -> AmberBoost
            state is ShizukuConnectionState.Binding -> ElectricCyan
            else -> CyberTeal
        },
        animationSpec = tween(400),
        label = "island_color"
    )

    val onClickAction: () -> Unit = when {
        isBoosting -> ({})
        state is ShizukuConnectionState.NotRunning -> onOpenHelper
        state is ShizukuConnectionState.Unauthorized -> onRequestPermission
        state is ShizukuConnectionState.Binding -> onRetryBind
        state is ShizukuConnectionState.BindingTimeout -> onOpenHelper
        else -> onOpenHelper
    }

    val stateKey = when {
        isBoosting -> "boosting"
        state is ShizukuConnectionState.Unauthorized -> "Unauthorized"
        state is ShizukuConnectionState.BindingTimeout -> "BindingTimeout"
        state is ShizukuConnectionState.Ready -> "Ready"
        else -> state::class.simpleName ?: "unknown"
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xE60B0E17),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    pillColor.copy(alpha = 0.85f),
                    Color.White.copy(alpha = 0.25f),
                    pillColor.copy(alpha = 0.85f)
                )
            )
        ),
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(999.dp))
            .hyperBounceClick(enabled = !isBoosting, onClick = onClickAction)
            .testTag("compact_shizuku_pill")
    ) {
        AnimatedContent(
            targetState = stateKey,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.92f)).togetherWith(fadeOut(tween(180)))
            },
            label = "dynamic_island_content"
        ) { target ->
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (target) {
                    "boosting" -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = ElectricCyan
                        )
                        Text(
                            text = stringResource(R.string.btn_boosting),
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    "NotRunning" -> {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = stringResource(R.string.shizuku_status_not_running),
                            tint = CrimsonAlert,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.shizuku_action_open_app),
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonAlert,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    "Unauthorized" -> {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = stringResource(R.string.shizuku_action_authorize),
                            tint = AmberBoost,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.shizuku_action_authorize),
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberBoost,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    "Binding" -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = ElectricCyan
                        )
                        Text(
                            text = stringResource(R.string.shizuku_status_binding),
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    "BindingTimeout" -> {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = stringResource(R.string.shizuku_status_timeout),
                            tint = CrimsonAlert,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.shizuku_status_timeout),
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonAlert,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    else -> {
                        val readyState = state as? ShizukuConnectionState.Ready
                        PulsingStatusDot(color = CyberTeal, dotSize = 8.dp)
                        val suffix = if (readyState?.isFallbackDirectShell == true) "Direct" else "uid=${readyState?.uid ?: 2000}"
                        Text(
                            text = "${stringResource(R.string.shizuku_status_ready)} • $suffix",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BoostShockwaveOverlay(
    visible: Boolean,
    steps: List<String>,
    completedCount: Int,
    modifier: Modifier = Modifier
) {
    val shockwave = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            shockwave.snapTo(0f)
            shockwave.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
            )
        }
    }

    val total = steps.size.coerceAtLeast(1)
    val targetFraction = (completedCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "boost_ring_progress"
    )
    val percent = (animatedFraction * 100f).roundToInt().coerceIn(0, 100)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)),
        exit = fadeOut(tween(280)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xBF06050A))
                .testTag("boost_progress_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Expanding orange-red shockwave ring (@keyframes shock)
            if (shockwave.value > 0f && shockwave.value < 1f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxRadius = max(size.width, size.height) * 0.72f
                    val radius = (36.dp.toPx() + maxRadius * shockwave.value).coerceAtLeast(1f)
                    drawCircle(
                        color = AmberBoost.copy(alpha = 0.85f * (1f - shockwave.value)),
                        center = center,
                        radius = radius,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 620.dp)
            ) {
                // Circular SVG-style Progress Ring
                Box(
                    modifier = Modifier.size(136.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 9.dp.toPx()
                        drawArc(
                            color = Color.White.copy(alpha = 0.12f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(CrimsonAlert, AmberBoost, CyberTeal, CrimsonAlert)
                            ),
                            startAngle = -90f,
                            sweepAngle = animatedFraction * 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        fontFamily = JetBrainsMonoFontFamily,
                        color = Color.White
                    )
                }

                // Live Boost Step Checklist
                Column(
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    steps.take(6).forEachIndexed { idx, label ->
                        val isDone = idx < completedCount
                        val rowAlpha by animateFloatAsState(
                            targetValue = if (isDone) 1f else 0.36f,
                            animationSpec = tween(250),
                            label = "step_alpha_$idx"
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.alpha(rowAlpha)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (isDone) CyberTeal else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isDone) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF00241D),
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else {
                                    Surface(
                                        modifier = Modifier.size(20.dp),
                                        shape = CircleShape,
                                        color = Color.Transparent,
                                        border = BorderStroke(1.8.dp, Color.White.copy(alpha = 0.55f))
                                    ) {}
                                }
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isDone) FontWeight.SemiBold else FontWeight.Normal,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
