package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ShizukuConnectionState
import com.example.ui.theme.AmberBoost
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassFill
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBg
import kotlin.math.cos
import kotlin.math.sin

fun Modifier.hyperBounceClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.955f,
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
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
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
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mesh_phase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = ObsidianBg)

        val w = size.width
        val h = size.height

        val orb1Center = Offset(
            x = w * (0.24f + 0.08f * cos(phase)),
            y = h * (0.28f + 0.10f * sin(phase))
        )
        val orb2Center = Offset(
            x = w * (0.78f + 0.07f * sin(phase * 0.8f)),
            y = h * (0.72f + 0.09f * cos(phase * 0.8f))
        )
        val orb3Center = Offset(
            x = w * (0.52f + 0.06f * sin(phase + 1.5f)),
            y = h * (0.18f + 0.06f * cos(phase + 1.5f))
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(animatedPrimary.copy(alpha = 0.28f), Color.Transparent),
                center = orb1Center,
                radius = w * 0.55f
            ),
            center = orb1Center,
            radius = w * 0.55f
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(animatedSecondary.copy(alpha = 0.24f), Color.Transparent),
                center = orb2Center,
                radius = w * 0.52f
            ),
            center = orb2Center,
            radius = w * 0.52f
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.06f), Color.Transparent),
                center = orb3Center,
                radius = w * 0.42f
            ),
            center = orb3Center,
            radius = w * 0.42f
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
            else -> NeonEmerald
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
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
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
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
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
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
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
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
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
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }

                    else -> {
                        val readyState = state as? ShizukuConnectionState.Ready
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = stringResource(R.string.shizuku_status_ready),
                            tint = NeonEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        val suffix = if (readyState?.isFallbackDirectShell == true) "Direct" else "uid=${readyState?.uid ?: 2000}"
                        Text(
                            text = "${stringResource(R.string.shizuku_status_ready)} • $suffix",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
