package com.mrx7014.aivo.ui.components

import com.mrx7014.aivo.core.preferences.UiComplexityMode
import com.mrx7014.aivo.core.preferences.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase2MotionTourModeTest {

    @Test
    fun motionDurationHonorsReducedMotionSetting() {
        assertEquals(0, AivoMotion.duration(AivoMotion.MEDIUM_MS, reduceMotion = true))
        assertEquals(AivoMotion.MEDIUM_MS, AivoMotion.duration(AivoMotion.MEDIUM_MS, reduceMotion = false))
        assertEquals(0, AivoMotion.duration(AivoMotion.SHORT_MS, reduceMotion = true))
        assertEquals(AivoMotion.SHORT_MS, AivoMotion.duration(AivoMotion.SHORT_MS, reduceMotion = false))
    }

    @Test
    fun existingUsersDefaultToAdvancedUiMode() {
        val defaults = UserSettings()
        assertEquals(UiComplexityMode.ADVANCED, defaults.uiComplexityMode)
        assertFalse(defaults.hasCompletedGuidedTour)
        assertFalse(defaults.guidedTourMuted)
        assertTrue(defaults.dismissedHintIds.isEmpty())
    }

    @Test
    fun guidedTourDefinesShortUniqueTargetSteps() {
        assertEquals(4, DEFAULT_GUIDED_TOUR_STEPS.size)
        val ids = DEFAULT_GUIDED_TOUR_STEPS.map { it.targetId }.toSet()
        assertEquals(DEFAULT_GUIDED_TOUR_STEPS.size, ids.size)
        assertTrue(TourTargetId.NEW_CHAT in ids)
        assertTrue(TourTargetId.PRIVATE_CHAT in ids)
        assertTrue(TourTargetId.TAB_MODELS in ids)
        assertTrue(TourTargetId.TAB_SETTINGS in ids)
    }

    @Test
    fun spotlightRegistryRegistersAndUnregistersBoundsCleanly() {
        val registry = TourSpotlightRegistry()
        val rect = androidx.compose.ui.geometry.Rect(10f, 20f, 110f, 80f)
        registry.register(TourTargetId.NEW_CHAT, rect)
        assertEquals(rect, registry.targets[TourTargetId.NEW_CHAT])
        registry.unregister(TourTargetId.NEW_CHAT)
        assertFalse(registry.targets.containsKey(TourTargetId.NEW_CHAT))
    }
}
