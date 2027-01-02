package com.mrx7014.aivo.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

fun sharedChatLogoKey(conversationId: String): String = "chat_logo_$conversationId"

fun sharedChatTitleKey(conversationId: String): String = "chat_title_$conversationId"

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.aivoSharedElement(key: String?): Modifier {
    if (key.isNullOrBlank()) return this
    val reduceMotion = LocalReduceMotion.current || rememberReduceMotion()
    if (reduceMotion) return this
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalAnimatedVisibilityScope.current ?: return this
    return with(sharedScope) {
        this@aivoSharedElement.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedScope
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.aivoSharedBounds(key: String?): Modifier {
    if (key.isNullOrBlank()) return this
    val reduceMotion = LocalReduceMotion.current || rememberReduceMotion()
    if (reduceMotion) return this
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalAnimatedVisibilityScope.current ?: return this
    return with(sharedScope) {
        this@aivoSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedScope
        )
    }
}

/**
 * Tracks whether collapsible header controls (such as filter rows) should stay visible:
 * hides on deliberate downward scroll and returns immediately on upward scroll or at top.
 */
@Composable
fun rememberCollapsibleControlsVisible(
    listState: LazyListState,
    forceVisible: Boolean = false
): Boolean {
    var visible by remember { mutableStateOf(true) }
    var lastIndex by remember { mutableIntStateOf(0) }
    var lastOffset by remember { mutableIntStateOf(0) }

    LaunchedEffect(forceVisible) {
        if (forceVisible) visible = true
    }

    LaunchedEffect(listState, forceVisible) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (idx, offset) ->
                if (forceVisible || (idx == 0 && offset < 24)) {
                    visible = true
                } else {
                    val scrollingDown = idx > lastIndex || (idx == lastIndex && offset > lastOffset + 24)
                    val scrollingUp = idx < lastIndex || (idx == lastIndex && offset < lastOffset - 12)
                    if (scrollingDown) {
                        visible = false
                    } else if (scrollingUp) {
                        visible = true
                    }
                }
                lastIndex = idx
                lastOffset = offset
            }
    }
    return visible
}
