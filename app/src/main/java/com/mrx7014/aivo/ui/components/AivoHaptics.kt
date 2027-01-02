package com.mrx7014.aivo.ui.components

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * Pure policy check for system "Remove animations" (ANIMATOR_DURATION_SCALE == 0f).
 */
object AivoMotionPolicy {
    fun isReduceMotionScale(animatorDurationScale: Float): Boolean = animatorDurationScale <= 0f

    fun readSystemReduceMotion(context: Context): Boolean = runCatching {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        isReduceMotionScale(scale)
    }.getOrDefault(false)
}

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { AivoMotionPolicy.readSystemReduceMotion(context) }
}

enum class AivoHapticKind {
    SEND,
    REPLY_FINISHED,
    LONG_PRESS
}

/**
 * Light tactile feedback helper that strictly respects the system Haptic Feedback setting
 * (never passes FLAG_IGNORE_GLOBAL_SETTING) and requires no VIBRATE permission.
 */
object AivoHaptics {

    fun isSystemHapticSettingEnabled(hapticFeedbackEnabledSetting: Int): Boolean =
        hapticFeedbackEnabledSetting != 0

    fun isEnabled(view: View): Boolean {
        if (!view.isHapticFeedbackEnabled) return false
        val systemSetting = runCatching {
            Settings.System.getInt(
                view.context.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED,
                1
            )
        }.getOrDefault(1)
        return isSystemHapticSettingEnabled(systemSetting)
    }

    fun constantFor(kind: AivoHapticKind, sdkInt: Int = Build.VERSION.SDK_INT): Int = when (kind) {
        AivoHapticKind.SEND -> HapticFeedbackConstants.CONTEXT_CLICK
        AivoHapticKind.REPLY_FINISHED -> if (sdkInt >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        AivoHapticKind.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
    }

    fun perform(view: View, kind: AivoHapticKind) {
        if (!isEnabled(view)) return
        runCatching {
            view.performHapticFeedback(constantFor(kind))
        }
    }
}
