package com.ghm.personalgrowth.challenges

import com.ghm.personalgrowth.Database.ChallengeCheckIn
import com.ghm.personalgrowth.Database.ChallengeDao
import com.ghm.personalgrowth.Database.ChallengeSource
import com.ghm.personalgrowth.Database.ChallengeStatus
import com.ghm.personalgrowth.Database.ChallengeTemplate
import com.ghm.personalgrowth.Database.FitnessDao
import com.ghm.personalgrowth.Database.FitnessDatabase
import com.ghm.personalgrowth.Database.Habit
import com.ghm.personalgrowth.Database.UserChallenge
import com.ghm.personalgrowth.Database.WaterIntakeDao
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** A template plus whether the user already has it running. */
data class ChallengeLibraryItem(
    val template: ChallengeTemplate,
    val ongoingChallengeId: Long?
)

/** An in-progress challenge with derived progress numbers for the UI. */
data class ChallengeSummary(
    val challenge: UserChallenge,
    val template: ChallengeTemplate?,
    val completedCount: Int,
    val progressPercent: Int,
    val currentDay: Int,
    val daysRemaining: Int,
    val streak: Int,
    val todayCheckIn: ChallengeCheckIn?,
    val canCheckIn: Boolean
)

class ChallengeRepository(
    private val challengeDao: ChallengeDao,
    private val fitnessDao: FitnessDao,
    private val waterDao: WaterIntakeDao,
    private val todayProvider: () -> String = { ChallengeProgressRules.todayString() }
) {

    suspend fun ensureCatalogSeeded() {
        ChallengeCatalog.seed(challengeDao)
    }

    suspend fun getLibrary(): List<ChallengeLibraryItem> {
        ensureCatalogSeeded()
        val order = ChallengeCatalog.templates.map { it.id }
        return challengeDao.getTemplates()
            .sortedBy { order.indexOf(it.id).let { index -> if (index < 0) Int.MAX_VALUE else index } }
            .map { ChallengeLibraryItem(it, challengeDao.getOngoingForTemplate(it.id)?.id) }
    }

    suspend fun getTemplate(templateId: String): ChallengeTemplate? {
        ensureCatalogSeeded()
        return challengeDao.getTemplate(templateId)
    }

    /**
     * Starts a challenge. Returns the new id, the id of an already ongoing challenge for the
     * same template, or null when the template does not exist.
     */
    suspend fun startChallenge(
        templateId: String,
        targetValue: Double? = null,
        createHabit: Boolean = false,
        durationDays: Int? = null
    ): Long? {
        ensureCatalogSeeded()
        val template = challengeDao.getTemplate(templateId) ?: return null
        challengeDao.getOngoingForTemplate(templateId)?.let { return it.id }

        val duration = if (ChallengeCatalog.isDurationEditable(templateId) && durationDays != null) {
            durationDays.coerceIn(MIN_DURATION, MAX_DURATION)
        } else {
            template.durationDays
        }
        val start = todayProvider()
        val shouldCreateHabit = createHabit && ChallengeCatalog.supportsLinkedHabit(template.integrationKey)
        val habitId = if (shouldCreateHabit) createHabitFor(template, duration) else null

        val id = challengeDao.insertUserChallenge(
            UserChallenge(
                templateId = template.id,
                title = template.title,
                category = template.category,
                status = ChallengeStatus.ACTIVE,
                startDate = start,
                endDate = ChallengeProgressRules.endDateFrom(start, duration),
                durationDays = duration,
                targetValue = targetValue ?: template.defaultTargetValue,
                linkedHabitId = habitId,
                createLinkedHabit = shouldCreateHabit
            )
        )
        // Pick up progress that already happened today (water drunk, habit ticked).
        syncToday()
        return id
    }

    private suspend fun createHabitFor(template: ChallengeTemplate, duration: Int): Long {
        val detail = "Challenge · $duration days"
        val category = template.category.replaceFirstChar { it.uppercase() }
        return fitnessDao.insertHabit(
            Habit(
                name = template.title,
                // Same packed format as WellnessRoomStore: detail, time, category.
                icon = listOf(detail, "", category).joinToString("\u001f"),
                targetFrequency = 7,
                currentStreak = 0,
                bestStreak = 0,
                lastCompletedDate = null
            )
        )
    }

    suspend fun pause(userChallengeId: Long): Boolean =
        transition(userChallengeId, from = setOf(ChallengeStatus.ACTIVE), to = ChallengeStatus.PAUSED)

    suspend fun resume(userChallengeId: Long): Boolean =
        transition(userChallengeId, from = setOf(ChallengeStatus.PAUSED), to = ChallengeStatus.ACTIVE)

    suspend fun abandon(userChallengeId: Long): Boolean = transition(
        userChallengeId,
        from = setOf(ChallengeStatus.ACTIVE, ChallengeStatus.PAUSED),
        to = ChallengeStatus.ABANDONED
    )

    suspend fun complete(userChallengeId: Long): Boolean = transition(
        userChallengeId,
        from = setOf(ChallengeStatus.ACTIVE, ChallengeStatus.PAUSED),
        to = ChallengeStatus.COMPLETED
    )

    private suspend fun transition(id: Long, from: Set<String>, to: String): Boolean {
        val challenge = challengeDao.getById(id) ?: return false
        if (challenge.status !in from) return false
        challengeDao.updateUserChallenge(challenge.copy(status = to))
        return true
    }

    /** Manual yes/no for today. Returns false if the challenge cannot accept a check-in. */
    suspend fun recordManualCheckIn(
        userChallengeId: Long,
        completed: Boolean,
        note: String? = null
    ): Boolean {
        val challenge = challengeDao.getById(userChallengeId) ?: return false
        val today = todayProvider()
        if (!ChallengeProgressRules.canCheckInToday(
                challenge.status, challenge.startDate, challenge.endDate, today
            )
        ) return false
        val existing = challengeDao.getCheckInForDate(userChallengeId, today)
        challengeDao.insertCheckIn(
            ChallengeCheckIn(
                id = existing?.id ?: 0,
                userChallengeId = userChallengeId,
                dateString = today,
                completed = completed,
                value = existing?.value,
                note = note?.trim()?.ifEmpty { null } ?: existing?.note,
                source = ChallengeSource.MANUAL
            )
        )
        finishIfAllDaysDone(challenge)
        return true
    }

    /** Auto check-in for hydration challenges when [totalMl] reaches the target. */
    suspend fun syncWaterProgress(date: String, totalMl: Double) {
        for (challenge in challengeDao.getActive()) {
            val template = challengeDao.getTemplate(challenge.templateId) ?: continue
            if (template.integrationKey != ChallengeCatalog.INTEGRATION_WATER) continue
            if (!ChallengeProgressRules.isWithinWindow(challenge.startDate, challenge.endDate, date)) continue
            val target = challenge.targetValue ?: template.defaultTargetValue ?: continue
            applyAutoCheckIn(challenge, date, totalMl >= target, totalMl, ChallengeSource.WATER)
        }
    }

    /** Auto check-in for challenges linked to [habitId]. */
    suspend fun syncHabitProgress(habitId: Long, date: String, completed: Boolean) {
        for (challenge in challengeDao.getActiveByLinkedHabit(habitId)) {
            if (!ChallengeProgressRules.isWithinWindow(challenge.startDate, challenge.endDate, date)) continue
            applyAutoCheckIn(challenge, date, completed, null, ChallengeSource.HABIT)
        }
    }

    /** Re-reads today's water total and linked habit logs. Safe to call repeatedly. */
    suspend fun syncToday() {
        val today = todayProvider()
        // Water rows are keyed with the device-locale date string (see WaterIntakeViewModel).
        val waterDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val total = waterDao.getTotalWaterByDate(waterDate) ?: 0.0
        syncWaterProgress(today, total)
        for (challenge in challengeDao.getActive()) {
            val habitId = challenge.linkedHabitId ?: continue
            val log = fitnessDao.getLogByHabitAndDate(habitId, today)
            syncHabitProgress(habitId, today, log?.isCompleted == true)
        }
    }

    private suspend fun applyAutoCheckIn(
        challenge: UserChallenge,
        date: String,
        completed: Boolean,
        value: Double?,
        source: String
    ) {
        val existing = challengeDao.getCheckInForDate(challenge.id, date)
        if (completed) {
            challengeDao.insertCheckIn(
                ChallengeCheckIn(
                    id = existing?.id ?: 0,
                    userChallengeId = challenge.id,
                    dateString = date,
                    completed = true,
                    value = value ?: existing?.value,
                    note = existing?.note,
                    source = source
                )
            )
            finishIfAllDaysDone(challenge)
        } else if (existing != null && existing.source == source) {
            // Auto progress was undone (e.g. water entry removed); keep manual answers untouched.
            challengeDao.deleteCheckInForDate(challenge.id, date)
        }
    }

    private suspend fun finishIfAllDaysDone(challenge: UserChallenge) {
        val done = challengeDao.countCompleted(challenge.id)
        if (done >= challenge.durationDays) {
            challengeDao.getById(challenge.id)?.let {
                if (it.status == ChallengeStatus.ACTIVE) {
                    challengeDao.updateUserChallenge(it.copy(status = ChallengeStatus.COMPLETED))
                }
            }
        }
    }

    /** Active challenges whose end date has passed are closed as completed. */
    private suspend fun closeExpired() {
        val today = todayProvider()
        for (challenge in challengeDao.getActive()) {
            if (ChallengeProgressRules.isPastEnd(challenge.endDate, today)) {
                challengeDao.updateUserChallenge(challenge.copy(status = ChallengeStatus.COMPLETED))
            }
        }
    }

    /** Challenges currently running (status active). Simple helper for Home. */
    suspend fun getActiveChallenges(): List<ChallengeSummary> {
        ensureCatalogSeeded()
        closeExpired()
        return challengeDao.getActive().map { summarize(it) }
    }

    /** Active and paused challenges, for the Wellness tab so paused ones can be resumed. */
    suspend fun getOngoingChallenges(): List<ChallengeSummary> {
        ensureCatalogSeeded()
        closeExpired()
        return challengeDao.getActiveAndPaused().map { summarize(it) }
    }

    suspend fun getSummary(userChallengeId: Long): ChallengeSummary? {
        closeExpired()
        val challenge = challengeDao.getById(userChallengeId) ?: return null
        return summarize(challenge)
    }

    suspend fun getCheckIns(userChallengeId: Long): List<ChallengeCheckIn> =
        challengeDao.getCheckIns(userChallengeId)

    private suspend fun summarize(challenge: UserChallenge): ChallengeSummary {
        val today = todayProvider()
        val checkIns = challengeDao.getCheckIns(challenge.id)
        val completedDates = ChallengeProgressRules.completedDates(checkIns)
        return ChallengeSummary(
            challenge = challenge,
            template = challengeDao.getTemplate(challenge.templateId),
            completedCount = completedDates.size,
            progressPercent = ChallengeProgressRules.progressPercent(
                completedDates.size, challenge.durationDays
            ),
            currentDay = ChallengeProgressRules.currentDay(
                challenge.startDate, today, challenge.durationDays
            ),
            daysRemaining = ChallengeProgressRules.daysRemaining(challenge.endDate, today),
            streak = ChallengeProgressRules.currentStreak(completedDates, today),
            todayCheckIn = checkIns.firstOrNull { it.dateString == today },
            canCheckIn = ChallengeProgressRules.canCheckInToday(
                challenge.status, challenge.startDate, challenge.endDate, today
            )
        )
    }

    companion object {
        const val MIN_DURATION = 1
        const val MAX_DURATION = 365

        fun from(database: FitnessDatabase): ChallengeRepository = ChallengeRepository(
            database.challengeDao(),
            database.fitnessDao(),
            database.waterIntakeDao()
        )
    }
}
