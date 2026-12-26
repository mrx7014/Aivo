package com.mrx7014.aivo.ui.screens.uncensored

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.R
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode

@Composable
fun UncensoredScreen(
    extraBottomPadding: Dp = 0.dp,
    onOpenChats: (() -> Unit)? = null,
    viewModel: UncensoredViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val active = settings.uncensoredMode
    val isUncensored = LocalUncensoredMode.current || active

    Scaffold(
        containerColor = if (isUncensored) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = if (isUncensored) {
                    TopAppBarDefaults.topAppBarColors(containerColor = DarkwebSurface.copy(alpha = 0.90f))
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_nav_uncensored),
                            contentDescription = null,
                            tint = DarkwebCrimson,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = if (isUncensored) "XORTRON://UNCENSORED" else stringResource(R.string.nav_uncensored),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = if (isUncensored) FontFamily.Monospace else FontFamily.Default,
                                fontWeight = FontWeight.Bold
                            ),
                            color = DarkwebCrimson
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 16.dp,
                end = 16.dp,
                bottom = 24.dp + extraBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(if (active) 8.dp else 28.dp),
                    border = BorderStroke(
                        width = if (active) 1.6.dp else 1.2.dp,
                        color = if (active) DarkwebCrimson else DarkwebCrimson.copy(alpha = 0.65f)
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = DarkwebSurface.copy(alpha = 0.95f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Xortron emblem + title + live status badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(if (active) 10.dp else 18.dp),
                                color = DarkwebBlood,
                                border = BorderStroke(1.2.dp, DarkwebCrimson),
                                modifier = Modifier.size(60.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_nav_uncensored),
                                        contentDescription = null,
                                        tint = DarkwebCrimsonBright,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.xortron_title),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.2.sp
                                    ),
                                    color = DarkwebCrimsonBright
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (active) DarkwebBlood else Color(0xFF1E1315),
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) DarkwebCrimson else DarkwebBorder
                                    )
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (active) R.string.xortron_status_active
                                            else R.string.xortron_status_inactive
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = if (active) DarkwebCrimsonBright else DarkwebTextMuted,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.xortron_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkwebTextPrimary.copy(alpha = 0.90f)
                        )

                        // Explicit Activate / Deactivate Xortron button
                        if (active) {
                            OutlinedButton(
                                onClick = { viewModel.setXortronEnabled(false) },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.5.dp, DarkwebCrimsonBright),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = DarkwebBlood.copy(alpha = 0.72f),
                                    contentColor = DarkwebCrimsonBright
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.xortron_deactivate),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        } else {
                            Button(
                                onClick = { viewModel.setXortronEnabled(true) },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DarkwebCrimson,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.xortron_activate),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        AnimatedVisibility(visible = active && onOpenChats != null) {
                            FilledTonalButton(
                                onClick = { onOpenChats?.invoke() },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color(0xFF1F080C),
                                    contentColor = DarkwebTextPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Forum,
                                    contentDescription = null,
                                    tint = DarkwebCrimsonBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(R.string.xortron_open_chats))
                            }
                        }

                        // External server warning banner
                        Surface(
                            shape = RoundedCornerShape(if (active) 4.dp else 14.dp),
                            color = DarkwebBlood.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, DarkwebBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = DarkwebCrimsonBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.settings_uncensored_warning),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkwebTextPrimary.copy(alpha = 0.92f)
                                )
                            }
                        }

                        // Active Xortron options
                        AnimatedVisibility(visible = active) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalDivider(color = DarkwebBorder)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_uncensored_web),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DarkwebTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = settings.uncensoredWebSearch,
                                        onCheckedChange = viewModel::setWebSearchEnabled,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = DarkwebTextPrimary,
                                            checkedTrackColor = DarkwebCrimson,
                                            checkedBorderColor = DarkwebCrimsonBright
                                        )
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_uncensored_sanitize),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DarkwebTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = settings.uncensoredSanitizePii,
                                        onCheckedChange = viewModel::setSanitizePiiEnabled,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = DarkwebTextPrimary,
                                            checkedTrackColor = DarkwebCrimson,
                                            checkedBorderColor = DarkwebCrimsonBright
                                        )
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.xortron_locked_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkwebTextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
