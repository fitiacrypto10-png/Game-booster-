package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ShizukuConnectionState
import com.example.ui.theme.AmberBoost
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassFillStrong
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.OnAmberBoost

@Composable
fun ShizukuStatusBanner(
    state: ShizukuConnectionState,
    onOpenShizukuApp: () -> Unit,
    onRequestPermission: () -> Unit,
    onRetryBind: () -> Unit,
    onOpenHelper: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor by animateColorAsState(
        targetValue = when (state) {
            is ShizukuConnectionState.NotRunning -> CrimsonAlert
            is ShizukuConnectionState.BindingTimeout -> CrimsonAlert
            is ShizukuConnectionState.Unauthorized -> AmberBoost
            is ShizukuConnectionState.Binding -> ElectricCyan
            is ShizukuConnectionState.Ready -> NeonEmerald
        },
        label = "shizuku_accent"
    )

    HyperGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("shizuku_status_banner"),
        shape = RoundedCornerShape(20.dp),
        fillColor = GlassFillStrong,
        accentBorder = accentColor.copy(alpha = 0.75f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state) {
                is ShizukuConnectionState.NotRunning,
                is ShizukuConnectionState.BindingTimeout -> {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = stringResource(R.string.shizuku_status_not_running),
                        tint = accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }

                is ShizukuConnectionState.Unauthorized -> {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = stringResource(R.string.shizuku_status_unauthorized),
                        tint = accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }

                is ShizukuConnectionState.Binding -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp,
                        color = accentColor
                    )
                }

                is ShizukuConnectionState.Ready -> {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.shizuku_status_ready),
                        tint = accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                val title = when (state) {
                    is ShizukuConnectionState.NotRunning -> stringResource(R.string.shizuku_status_not_running)
                    is ShizukuConnectionState.Unauthorized -> stringResource(R.string.shizuku_status_unauthorized)
                    is ShizukuConnectionState.Binding -> stringResource(R.string.shizuku_status_binding)
                    is ShizukuConnectionState.BindingTimeout -> stringResource(R.string.shizuku_status_timeout)
                    is ShizukuConnectionState.Ready -> stringResource(R.string.shizuku_status_ready)
                }
                val subtitle = when (state) {
                    is ShizukuConnectionState.NotRunning -> stringResource(R.string.shizuku_status_not_running_desc)
                    is ShizukuConnectionState.Unauthorized -> stringResource(R.string.shizuku_status_unauthorized_desc)
                    is ShizukuConnectionState.Binding -> "Initialisation IPC UserService…"
                    is ShizukuConnectionState.BindingTimeout -> state.reason
                    is ShizukuConnectionState.Ready -> {
                        val mode = if (state.isFallbackDirectShell) "Direct Shell" else "IPC UserService"
                        "${stringResource(R.string.shizuku_status_ready_desc, state.uid)} • $mode"
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when (state) {
                is ShizukuConnectionState.NotRunning -> {
                    Button(
                        onClick = onOpenShizukuApp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_shizuku_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAlert,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.shizuku_action_open_app),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }

                is ShizukuConnectionState.Unauthorized -> {
                    Button(
                        onClick = onRequestPermission,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("authorize_shizuku_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberBoost,
                            contentColor = OnAmberBoost
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.shizuku_action_authorize),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                is ShizukuConnectionState.Ready -> {
                    Surface(
                        color = NeonEmerald.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "API v${state.apiVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = NeonEmerald,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                is ShizukuConnectionState.Binding,
                is ShizukuConnectionState.BindingTimeout -> {
                    Button(
                        onClick = onRetryBind,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("retry_shizuku_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan.copy(alpha = 0.22f),
                            contentColor = ElectricCyan
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "Réessayer",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            IconButton(
                onClick = onOpenHelper,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("shizuku_helper_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = stringResource(R.string.shizuku_helper_title),
                    tint = Color.White.copy(alpha = 0.78f)
                )
            }
        }
    }
}
