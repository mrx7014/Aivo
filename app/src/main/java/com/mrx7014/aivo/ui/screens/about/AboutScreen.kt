package com.mrx7014.aivo.ui.screens.about

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.BuildConfig
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.AppIconVariant
import com.mrx7014.aivo.ui.components.AivoIconPreview
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode

private const val REPO_URL = "https://github.com/mrx7014/Aivo"
private const val DEVELOPER_URL = "https://github.com/mrx7014"
private const val RELEASES_URL = "https://github.com/mrx7014/Aivo/releases"
private const val ISSUES_URL = "https://github.com/mrx7014/Aivo/issues"
private const val LICENSE_URL = "https://github.com/mrx7014/Aivo/blob/main/LICENSE"

@Composable
fun AboutScreen(
    appIcon: AppIconVariant,
    onBack: () -> Unit
) {
    val isUncensored = LocalUncensoredMode.current
    val uriHandler = LocalUriHandler.current
    val cardShape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(24.dp)
    val cardBorder = if (isUncensored) BorderStroke(1.dp, DarkwebBorder) else null

    Scaffold(
        containerColor = if (isUncensored) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = if (isUncensored) {
                    TopAppBarDefaults.topAppBarColors(containerColor = DarkwebSurface.copy(alpha = 0.88f))
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                title = {
                    if (isUncensored) {
                        Column {
                            Text(
                                text = stringResource(R.string.aivo_dark_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = DarkwebCrimson
                            )
                            Text(
                                text = stringResource(R.string.settings_about_title),
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkwebCrimsonBright.copy(alpha = 0.85f)
                            )
                        }
                    } else {
                        Text(stringResource(R.string.settings_about_title))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // App identity hero card
            item {
                Card(
                    shape = cardShape,
                    border = if (isUncensored) BorderStroke(1.dp, DarkwebCrimson) else null,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isUncensored) DarkwebSurface.copy(alpha = 0.90f)
                        else MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AivoIconPreview(
                            variant = if (isUncensored) AppIconVariant.XORTRON_CREST else appIcon,
                            size = 80.dp,
                            cornerRadius = if (isUncensored) 10.dp else 22.dp
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.about_version_label,
                                    BuildConfig.VERSION_NAME,
                                    BuildConfig.VERSION_CODE
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.about_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Developer & Links card
            item {
                Card(
                    shape = cardShape,
                    border = cardBorder,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isUncensored) DarkwebSurface.copy(alpha = 0.90f)
                        else MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AboutLinkRow(
                            icon = Icons.Rounded.Person,
                            title = stringResource(R.string.about_developer_label),
                            subtitle = "${stringResource(R.string.about_developer_name)} · github.com/mrx7014",
                            onClick = { runCatching { uriHandler.openUri(DEVELOPER_URL) } }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        AboutLinkRow(
                            icon = Icons.Rounded.Code,
                            title = stringResource(R.string.about_repository),
                            subtitle = REPO_URL,
                            onClick = { runCatching { uriHandler.openUri(REPO_URL) } }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        AboutLinkRow(
                            icon = Icons.Rounded.Download,
                            title = stringResource(R.string.about_releases),
                            subtitle = RELEASES_URL,
                            onClick = { runCatching { uriHandler.openUri(RELEASES_URL) } }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        AboutLinkRow(
                            icon = Icons.Rounded.BugReport,
                            title = stringResource(R.string.about_issues),
                            subtitle = ISSUES_URL,
                            onClick = { runCatching { uriHandler.openUri(ISSUES_URL) } }
                        )
                    }
                }
            }

            // License & Tech Stack card
            item {
                Card(
                    shape = cardShape,
                    border = cardBorder,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isUncensored) DarkwebSurface.copy(alpha = 0.90f)
                        else MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AboutLinkRow(
                            icon = Icons.Rounded.Gavel,
                            title = stringResource(R.string.about_license_label),
                            subtitle = stringResource(R.string.about_license_value),
                            onClick = { runCatching { uriHandler.openUri(LICENSE_URL) } }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        Text(
                            text = stringResource(R.string.about_tech_stack),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
