package com.mrx7014.aivo.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import com.mrx7014.aivo.ui.theme.AivoArabicTypography
import com.mrx7014.aivo.ui.theme.AivoDarkwebArabicTypography
import com.mrx7014.aivo.ui.theme.AivoDarkwebTypography
import com.mrx7014.aivo.ui.theme.AivoTypography
import com.mrx7014.aivo.ui.theme.IbmPlexSansArabicFontFamily
import com.mrx7014.aivo.ui.theme.selectAivoTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase4VisualPolishTest {

    @Test
    fun motionPolicyDetectsRemoveAnimations() {
        assertTrue(AivoMotionPolicy.isReduceMotionScale(0f))
        assertTrue(AivoMotionPolicy.isReduceMotionScale(-1f))
        assertFalse(AivoMotionPolicy.isReduceMotionScale(0.5f))
        assertFalse(AivoMotionPolicy.isReduceMotionScale(1f))
    }

    @Test
    fun hapticsRespectSystemSettingAndMapConstants() {
        assertFalse(AivoHaptics.isSystemHapticSettingEnabled(0))
        assertTrue(AivoHaptics.isSystemHapticSettingEnabled(1))

        assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, AivoHaptics.constantFor(AivoHapticKind.SEND))
        assertEquals(HapticFeedbackConstants.LONG_PRESS, AivoHaptics.constantFor(AivoHapticKind.LONG_PRESS))
        assertEquals(
            HapticFeedbackConstants.CONFIRM,
            AivoHaptics.constantFor(AivoHapticKind.REPLY_FINISHED, sdkInt = Build.VERSION_CODES.R)
        )
        assertEquals(
            HapticFeedbackConstants.CLOCK_TICK,
            AivoHaptics.constantFor(AivoHapticKind.REPLY_FINISHED, sdkInt = Build.VERSION_CODES.Q)
        )
    }

    @Test
    fun arabicTypographyUsesIbmPlexAndTallerLineHeight() {
        val enNormal = selectAivoTypography(uncensoredMode = false, isArabicLocale = false)
        val arNormal = selectAivoTypography(uncensoredMode = false, isArabicLocale = true)
        val enDark = selectAivoTypography(uncensoredMode = true, isArabicLocale = false)
        val arDark = selectAivoTypography(uncensoredMode = true, isArabicLocale = true)

        assertEquals(AivoTypography, enNormal)
        assertEquals(AivoArabicTypography, arNormal)
        assertEquals(AivoDarkwebTypography, enDark)
        assertEquals(AivoDarkwebArabicTypography, arDark)

        assertEquals(IbmPlexSansArabicFontFamily, arNormal.bodyLarge.fontFamily)
        assertEquals(IbmPlexSansArabicFontFamily, arDark.bodyLarge.fontFamily)

        assertTrue(
            "Arabic bodyLarge lineHeight should be taller than Latin",
            arNormal.bodyLarge.lineHeight.value > enNormal.bodyLarge.lineHeight.value
        )
        assertTrue(
            "Arabic bodyMedium lineHeight should be taller than Latin",
            arNormal.bodyMedium.lineHeight.value > enNormal.bodyMedium.lineHeight.value
        )
        assertTrue(
            "Arabic bodySmall lineHeight should be taller than Latin",
            arNormal.bodySmall.lineHeight.value > enNormal.bodySmall.lineHeight.value
        )
    }

    @Test
    fun sharedTransitionKeysAreDistinctPerConversation() {
        assertEquals("chat_logo_conv-1", sharedChatLogoKey("conv-1"))
        assertEquals("chat_title_conv-1", sharedChatTitleKey("conv-1"))
        assertNotEquals(sharedChatLogoKey("conv-1"), sharedChatTitleKey("conv-1"))
        assertNotEquals(sharedChatLogoKey("conv-1"), sharedChatLogoKey("conv-2"))
    }
}
