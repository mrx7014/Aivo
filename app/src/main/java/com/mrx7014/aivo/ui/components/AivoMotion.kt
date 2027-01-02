package com.mrx7014.aivo.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch

/**
 * Centralized motion tokens for consistent durations, easing, and reduced-motion compliance
 * across tabs, sub-screens, sheets, inline action swaps, list changes, and message appearances.
 */
object AivoMotion {
    const val SHORT_MS = 150
    const val MEDIUM_MS = 220
    const val LONG_MS = 300

    /** Material 3 Emphasized Decelerate curve for entrances. */
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)

    /** Material 3 Standard curve for state swaps and tabs. */
    val Standard: Easing = FastOutSlowInEasing

    fun duration(ms: Int, reduceMotion: Boolean): Int = if (reduceMotion) 0 else ms

    fun <T> shortTween(reduceMotion: Boolean): FiniteAnimationSpec<T> =
        tween(durationMillis = duration(SHORT_MS, reduceMotion), easing = Standard)

    fun <T> mediumTween(reduceMotion: Boolean): FiniteAnimationSpec<T> =
        tween(durationMillis = duration(MEDIUM_MS, reduceMotion), easing = EmphasizedDecelerate)

    fun <T> placementTween(reduceMotion: Boolean): FiniteAnimationSpec<T> =
        tween(durationMillis = duration(MEDIUM_MS, reduceMotion), easing = Standard)

    fun tabTransition(reduceMotion: Boolean): ContentTransform {
        if (reduceMotion) {
            return fadeIn(tween(0)) togetherWith fadeOut(tween(0))
        }
        return (fadeIn(tween(MEDIUM_MS, easing = EmphasizedDecelerate)) +
            scaleIn(initialScale = 0.985f, animationSpec = tween(MEDIUM_MS, easing = EmphasizedDecelerate)))
            .togetherWith(
                fadeOut(tween(SHORT_MS, easing = Standard))
            )
    }

    fun screenTransition(reduceMotion: Boolean): ContentTransform {
        if (reduceMotion) {
            return fadeIn(tween(0)) togetherWith fadeOut(tween(0))
        }
        return (fadeIn(tween(MEDIUM_MS, easing = EmphasizedDecelerate)) +
            slideInVertically(
                animationSpec = tween(MEDIUM_MS, easing = EmphasizedDecelerate),
                initialOffsetY = { it / 28 }
            ))
            .togetherWith(
                fadeOut(tween(SHORT_MS, easing = Standard))
            )
    }

    fun sendStopTransition(reduceMotion: Boolean): ContentTransform {
        if (reduceMotion) {
            return fadeIn(tween(0)) togetherWith fadeOut(tween(0))
        }
        return (fadeIn(tween(SHORT_MS, easing = EmphasizedDecelerate)) +
            scaleIn(initialScale = 0.78f, animationSpec = tween(SHORT_MS, easing = EmphasizedDecelerate)))
            .togetherWith(
                fadeOut(tween(110, easing = Standard)) +
                    scaleOut(targetScale = 0.78f, animationSpec = tween(110, easing = Standard))
            )
    }

    fun expandEnter(reduceMotion: Boolean): EnterTransition =
        if (reduceMotion) fadeIn(tween(0))
        else fadeIn(tween(SHORT_MS, easing = EmphasizedDecelerate)) +
            expandVertically(tween(MEDIUM_MS, easing = EmphasizedDecelerate))

    fun collapseExit(reduceMotion: Boolean): ExitTransition =
        if (reduceMotion) fadeOut(tween(0))
        else fadeOut(tween(120, easing = Standard)) +
            shrinkVertically(tween(SHORT_MS, easing = Standard))

    fun floatingPillEnter(reduceMotion: Boolean): EnterTransition =
        if (reduceMotion) fadeIn(tween(0))
        else fadeIn(tween(SHORT_MS, easing = EmphasizedDecelerate)) +
            slideInVertically(tween(MEDIUM_MS, easing = EmphasizedDecelerate)) { it / 2 }

    fun floatingPillExit(reduceMotion: Boolean): ExitTransition =
        if (reduceMotion) fadeOut(tween(0))
        else fadeOut(tween(120, easing = Standard)) +
            slideOutVertically(tween(SHORT_MS, easing = Standard)) { it / 2 }

    fun listPlacementSpec(reduceMotion: Boolean): FiniteAnimationSpec<IntOffset> =
        tween(durationMillis = duration(MEDIUM_MS, reduceMotion), easing = EmphasizedDecelerate)
}

/**
 * One-shot entrance animation keyed strictly by [messageKey] so newly added chat messages
 * appear smoothly without ever re-triggering or causing jank during token streaming.
 */
fun Modifier.animateMessageEntrance(
    messageKey: String,
    reduceMotion: Boolean
): Modifier = composed {
    if (reduceMotion) return@composed this
    val alphaAnim = remember(messageKey) { Animatable(0f) }
    val shiftAnim = remember(messageKey) { Animatable(18f) }
    LaunchedEffect(messageKey) {
        launch {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(AivoMotion.MEDIUM_MS, easing = AivoMotion.EmphasizedDecelerate)
            )
        }
        launch {
            shiftAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(AivoMotion.MEDIUM_MS, easing = AivoMotion.EmphasizedDecelerate)
            )
        }
    }
    this.graphicsLayer {
        alpha = alphaAnim.value
        translationY = shiftAnim.value
    }
}
