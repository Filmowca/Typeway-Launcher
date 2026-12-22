package com.typeway.launcher.data

/** Which voluntary support reminder should be shown, if any. */
enum class SupportReminderKind {
    NONE,
    FIRST_AFTER_TWO_DAYS,
    THREE_MONTH_REMINDER,
    QUARTERLY_REMINDER,
}

/** Result of evaluating the local voluntary support reminder schedule. */
data class SupportReminderDecision(
    val shouldShow: Boolean,
    val kind: SupportReminderKind,
    val showNeverShowAgain: Boolean,
    val targetStage: Int,
) {
    companion object {
        fun none(currentStage: Int): SupportReminderDecision = SupportReminderDecision(
            shouldShow = false,
            kind = SupportReminderKind.NONE,
            showNeverShowAgain = false,
            targetStage = currentStage.coerceAtLeast(0),
        )
    }
}

/**
 * Pure schedule logic for the gentle, voluntary support reminder:
 *
 * - Stage 0: nothing shown yet. First warm reminder after 2 days of use (no checkbox).
 * - Stage 1: first reminder shown. Second reminder after 90 days from first use (with checkbox).
 * - Stage 2: second reminder shown. Repeats every 90 days only if the user did not opt out.
 * - "Never show again" always suppresses every future reminder.
 */
object SupportReminderManager {

    const val FIRST_REMINDER_DELAY_MS: Long = 2L * 24L * 60L * 60L * 1000L
    const val THREE_MONTHS_MS: Long = 90L * 24L * 60L * 60L * 1000L
    const val QUARTERLY_INTERVAL_MS: Long = 90L * 24L * 60L * 60L * 1000L

    fun evaluateSupportReminder(
        nowMs: Long,
        firstInstallOrUseTimestampMs: Long,
        supportReminderStage: Int,
        lastSupportReminderShownMs: Long,
        neverShowAgain: Boolean,
    ): SupportReminderDecision {
        val stage = supportReminderStage.coerceAtLeast(0)
        if (neverShowAgain) return SupportReminderDecision.none(stage)
        if (firstInstallOrUseTimestampMs <= 0L) return SupportReminderDecision.none(stage)

        val elapsedSinceFirstUse = nowMs - firstInstallOrUseTimestampMs
        if (elapsedSinceFirstUse < 0L) return SupportReminderDecision.none(stage)

        return when {
            stage == 0 && elapsedSinceFirstUse >= FIRST_REMINDER_DELAY_MS -> SupportReminderDecision(
                shouldShow = true,
                kind = SupportReminderKind.FIRST_AFTER_TWO_DAYS,
                showNeverShowAgain = false,
                targetStage = 1,
            )

            stage == 1 && elapsedSinceFirstUse >= THREE_MONTHS_MS -> SupportReminderDecision(
                shouldShow = true,
                kind = SupportReminderKind.THREE_MONTH_REMINDER,
                showNeverShowAgain = true,
                targetStage = 2,
            )

            stage >= 2 && (nowMs - lastSupportReminderShownMs) >= QUARTERLY_INTERVAL_MS -> SupportReminderDecision(
                shouldShow = true,
                kind = SupportReminderKind.QUARTERLY_REMINDER,
                showNeverShowAgain = true,
                targetStage = 2,
            )

            else -> SupportReminderDecision.none(stage)
        }
    }
}
