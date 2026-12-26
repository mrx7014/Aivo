package com.mrx7014.aivo.ui.screens.comingsoon

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode

@Composable
fun TopModelsComingSoonScreen() {
    val isUncensored = LocalUncensoredMode.current
    Scaffold(
        containerColor = if (isUncensored) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = if (isUncensored) {
                    TopAppBarDefaults.topAppBarColors(containerColor = DarkwebSurface.copy(alpha = 0.88f))
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                title = { Text(stringResource(R.string.nav_top_models)) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(68.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.coming_soon_title),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.coming_soon_top_models_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun UncensoredHubComingSoonScreen() {
    val isUncensored = LocalUncensoredMode.current
    Scaffold(
        containerColor = if (isUncensored) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = if (isUncensored) {
                    TopAppBarDefaults.topAppBarColors(containerColor = DarkwebSurface.copy(alpha = 0.88f))
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                title = {
                    Text(
                        text = if (isUncensored) "AIVO://UNCENSORED" else stringResource(R.string.nav_uncensored),
                        color = DarkwebCrimson,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(if (isUncensored) 8.dp else 28.dp),
                border = BorderStroke(1.5.dp, DarkwebCrimson.copy(alpha = 0.85f)),
                colors = CardDefaults.cardColors(
                    containerColor = DarkwebSurface.copy(alpha = 0.94f)
                ),
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = DarkwebBlood,
                        border = BorderStroke(1.dp, DarkwebCrimson),
                        modifier = Modifier.size(76.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_nav_uncensored),
                                contentDescription = null,
                                tint = DarkwebCrimsonBright,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.coming_soon_title),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = DarkwebCrimsonBright,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.coming_soon_uncensored_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkwebTextMuted,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = DarkwebBlood.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, DarkwebCrimson.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "UNCENSORED // HUB",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            ),
                            color = DarkwebTextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
