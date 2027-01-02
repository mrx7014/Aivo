package com.mrx7014.aivo.ui.screens.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.network.FaviconUrlResolver
import com.mrx7014.aivo.domain.model.SearchSource
import com.mrx7014.aivo.tools.DuckDuckGoSearchProvider
import com.mrx7014.aivo.tools.NewsRssSearchProvider
import com.mrx7014.aivo.tools.WebSearchTool
import com.mrx7014.aivo.tools.WikipediaSearchProvider
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary

/**
 * Compact Sources pill displaying up to 3 overlapped site favicons fetched directly from each
 * site's own origin, plus "+N" when more than 3 sources exist. Tapping opens [SourcesBottomSheet].
 */
@Composable
internal fun SourcesPill(
    sources: List<SearchSource>,
    isUncensored: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (sources.isEmpty()) return
    val visibleFavicons = remember(sources) { sources.take(3) }
    val overflowCount = (sources.size - 3).coerceAtLeast(0)
    val pillDesc = stringResource(R.string.sources_pill_cd, sources.size)

    val providerBadgeRes = remember(sources) {
        val tag = sources.firstNotNullOfOrNull { it.providerTag.takeIf { t -> t.isNotBlank() } }
        when {
            tag.equals(DuckDuckGoSearchProvider.VIA_DUCKDUCKGO, ignoreCase = true) -> R.string.chat_sources_via_ddg
            tag.equals(WikipediaSearchProvider.VIA_WIKIPEDIA, ignoreCase = true) -> R.string.chat_sources_via_wikipedia
            tag.equals(NewsRssSearchProvider.VIA_NEWS, ignoreCase = true) -> R.string.chat_sources_via_news
            tag.equals(WebSearchTool.VIA_WEB_SEARCH, ignoreCase = true) -> R.string.chat_sources_via_web
            else -> null
        }
    }

    val ringColor = if (isUncensored) DarkwebSurface else MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(if (isUncensored) 8.dp else 99.dp),
        color = if (isUncensored) DarkwebSurface else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (isUncensored) DarkwebBorder else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = modifier
            .heightIn(min = 40.dp)
            .semantics { contentDescription = pillDesc }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OverlappedFaviconsStack(
                urls = visibleFavicons.map { it.url },
                ringColor = ringColor,
                isUncensored = isUncensored
            )
            Text(
                text = stringResource(R.string.chat_sources_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isUncensored) DarkwebTextPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
            if (overflowCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = if (isUncensored) DarkwebBlood else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.sources_pill_more, overflowCount),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            if (providerBadgeRes != null) {
                Text(
                    text = stringResource(providerBadgeRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUncensored) DarkwebTextMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OverlappedFaviconsStack(
    urls: List<String>,
    ringColor: Color,
    isUncensored: Boolean,
    badgeSize: Dp = 22.dp,
    overlap: Dp = 7.dp
) {
    Layout(
        content = {
            urls.forEach { url ->
                SiteFaviconAvatar(
                    pageUrl = url,
                    size = badgeSize,
                    ringColor = ringColor,
                    isUncensored = isUncensored
                )
            }
        }
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        if (placeables.isEmpty()) return@Layout layout(0, 0) {}
        val overlapPx = overlap.roundToPx()
        val itemWidth = placeables.first().width
        val step = (itemWidth - overlapPx).coerceAtLeast(1)
        val totalWidth = itemWidth + step * (placeables.size - 1)
        val totalHeight = placeables.maxOf { it.height }
        layout(totalWidth, totalHeight) {
            placeables.forEachIndexed { idx, p ->
                p.placeRelative(
                    x = idx * step,
                    y = (totalHeight - p.height) / 2,
                    zIndex = idx.toFloat()
                )
            }
        }
    }
}

/**
 * Fetches a site's favicon directly from `{origin}/favicon.ico` using Coil's memory & disk cache,
 * falling back cleanly to the domain's first letter if unavailable or offline.
 */
@Composable
internal fun SiteFaviconAvatar(
    pageUrl: String,
    size: Dp,
    ringColor: Color = MaterialTheme.colorScheme.surface,
    isUncensored: Boolean = false
) {
    val context = LocalContext.current
    val faviconUrl = remember(pageUrl) { FaviconUrlResolver.resolveFaviconUrl(pageUrl) }
    val initial = remember(pageUrl) { FaviconUrlResolver.fallbackInitial(pageUrl) }
    var imageLoaded by remember(faviconUrl) { mutableStateOf(false) }
    var imageFailed by remember(faviconUrl) { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (isUncensored) DarkwebBlood else MaterialTheme.colorScheme.primaryContainer)
            .border(width = 1.5.dp, color = ringColor, shape = CircleShape)
    ) {
        if (!imageLoaded || imageFailed || faviconUrl == null) {
            Text(
                text = initial,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1
            )
        }
        if (faviconUrl != null && !imageFailed) {
            val request = remember(context, faviconUrl) {
                ImageRequest.Builder(context)
                    .data(faviconUrl)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onSuccess = { imageLoaded = true },
                onError = {
                    imageLoaded = false
                    imageFailed = true
                },
                modifier = Modifier
                    .size(size - 3.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SourcesBottomSheet(
    sources: List<SearchSource>,
    isUncensored: Boolean,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.sources_sheet_title, sources.size),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 460.dp)
            ) {
                items(sources) { source ->
                    val domain = remember(source.url) { FaviconUrlResolver.extractDomain(source.url) }
                    val safeUrl = remember(source.url) {
                        source.url.trim().takeIf {
                            it.startsWith("https://", ignoreCase = true) ||
                                it.startsWith("http://", ignoreCase = true)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = safeUrl != null) {
                                safeUrl?.let { runCatching { uriHandler.openUri(it) } }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SiteFaviconAvatar(
                                pageUrl = source.url,
                                size = 32.dp,
                                ringColor = MaterialTheme.colorScheme.outlineVariant,
                                isUncensored = isUncensored
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = source.title.ifBlank { domain.ifBlank { source.url } },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (domain.isNotBlank()) {
                                    Text(
                                        text = domain,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = source.url,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                }
            }
        }
    }
}
