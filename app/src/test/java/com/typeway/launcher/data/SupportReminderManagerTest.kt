package com.typeway.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupportReminderManagerTest {

    private val dayMs = 24L * 60L * 60L * 1000L
    private val firstUse = 1_700_000_000_000L

    private fun evaluate(
        nowMs: Long,
        stage: Int = 0,
        lastShownMs: Long = 0L,
        neverShowAgain: Boolean = false,
        firstUseMs: Long = firstUse,
    ): SupportReminderDecision = SupportReminderManager.evaluateSupportReminder(
        nowMs = nowMs,
        firstInstallOrUseTimestampMs = firstUseMs,
        supportReminderStage = stage,
        lastSupportReminderShownMs = lastShownMs,
        neverShowAgain = neverShowAgain,
    )

    @Test
    fun `no reminder before 2 days of use`() {
        val beforeTwoDays = evaluate(nowMs = firstUse + 2L * dayMs - 1L)
        assertFalse(beforeTwoDays.shouldShow)
        assertEquals(SupportReminderKind.NONE, beforeTwoDays.kind)

        val immediately = evaluate(nowMs = firstUse + 60_000L)
        assertFalse(immediately.shouldShow)
    }

    @Test
    fun `first warm reminder at 2 days has no never show again checkbox`() {
        val decision = evaluate(nowMs = firstUse + 2L * dayMs)
        assertTrue(decision.shouldShow)
        assertEquals(SupportReminderKind.FIRST_AFTER_TWO_DAYS, decision.kind)
        assertFalse(decision.showNeverShowAgain)
        assertEquals(1, decision.targetStage)
    }

    @Test
    fun `no second reminder between 2 days and 90 days after the first was shown`() {
        val decision = evaluate(
            nowMs = firstUse + 89L * dayMs,
            stage = 1,
            lastShownMs = firstUse + 2L * dayMs,
        )
        assertFalse(decision.shouldShow)
        assertEquals(SupportReminderKind.NONE, decision.kind)
    }

    @Test
    fun `second reminder at 90 days from first use includes the checkbox`() {
        val decision = evaluate(
            nowMs = firstUse + 90L * dayMs,
            stage = 1,
            lastShownMs = firstUse + 2L * dayMs,
        )
        assertTrue(decision.shouldShow)
        assertEquals(SupportReminderKind.THREE_MONTH_REMINDER, decision.kind)
        assertTrue(decision.showNeverShowAgain)
        assertEquals(2, decision.targetStage)
    }

    @Test
    fun `unchecked dismissal repeats quarterly every 90 days`() {
        val lastShown = firstUse + 90L * dayMs
        val tooSoon = evaluate(
            nowMs = lastShown + 90L * dayMs - 1L,
            stage = 2,
            lastShownMs = lastShown,
            neverShowAgain = false,
        )
        assertFalse(tooSoon.shouldShow)

        val quarterly = evaluate(
            nowMs = lastShown + 90L * dayMs,
            stage = 2,
            lastShownMs = lastShown,
            neverShowAgain = false,
        )
        assertTrue(quarterly.shouldShow)
        assertEquals(SupportReminderKind.QUARTERLY_REMINDER, quarterly.kind)
        assertTrue(quarterly.showNeverShowAgain)
        assertEquals(2, quarterly.targetStage)

        val nextQuarter = evaluate(
            nowMs = lastShown + 180L * dayMs,
            stage = 2,
            lastShownMs = lastShown + 90L * dayMs,
            neverShowAgain = false,
        )
        assertTrue(nextQuarter.shouldShow)
        assertEquals(SupportReminderKind.QUARTERLY_REMINDER, nextQuarter.kind)
    }

    @Test
    fun `never show again suppresses all future reminders even after a year`() {
        val afterYear = firstUse + 365L * dayMs
        listOf(0, 1, 2).forEach { stage ->
            val decision = evaluate(
                nowMs = afterYear,
                stage = stage,
                lastShownMs = firstUse,
                neverShowAgain = true,
            )
            assertFalse("Stage $stage must stay suppressed", decision.shouldShow)
            assertEquals(SupportReminderKind.NONE, decision.kind)
        }
    }

    @Test
    fun `missing timestamp or clock rollback never triggers`() {
        assertFalse(evaluate(nowMs = firstUse + 10L * dayMs, firstUseMs = 0L).shouldShow)
        assertFalse(evaluate(nowMs = firstUse - dayMs).shouldShow)
    }
}
