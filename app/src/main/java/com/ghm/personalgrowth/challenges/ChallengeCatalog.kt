package com.ghm.personalgrowth.challenges

import com.ghm.personalgrowth.Database.ChallengeDao
import com.ghm.personalgrowth.Database.ChallengeTemplate

/** Built-in challenge templates. Seeded with insert-if-missing semantics. */
object ChallengeCatalog {

    const val CATEGORY_NUTRITION = "nutrition"
    const val CATEGORY_FITNESS = "fitness"
    const val CATEGORY_MINDFULNESS = "mindfulness"
    const val CATEGORY_PRODUCTIVITY = "productivity"
    const val CATEGORY_DISCIPLINE = "discipline"

    val categories = listOf(
        CATEGORY_NUTRITION,
        CATEGORY_FITNESS,
        CATEGORY_MINDFULNESS,
        CATEGORY_PRODUCTIVITY,
        CATEGORY_DISCIPLINE
    )

    const val INTEGRATION_WATER = "water"
    const val INTEGRATION_HABIT = "habit"
    const val INTEGRATION_WORKOUT = "workout"
    const val INTEGRATION_MANUAL = "manual"
    const val INTEGRATION_JOURNAL = "journal"

    const val ID_REDUCE_SUGAR = "reduce_sugar"
    const val ID_HYDRATION = "hydration"
    const val ID_DAILY_MEDITATION = "daily_meditation"
    const val ID_COLD_EXPOSURE = "cold_exposure"
    const val ID_WEEKLY_DEEP_WORK = "weekly_deep_work"
    const val ID_JOURNALING = "journaling"

    val templates: List<ChallengeTemplate> = listOf(
        ChallengeTemplate(
            id = ID_REDUCE_SUGAR,
            title = "Reduce Added Sugar",
            description = "Cut back on sugary drinks, sweets and hidden sugars for 30 days.",
            category = CATEGORY_NUTRITION,
            durationDays = 30,
            difficulty = "medium",
            instructions = "Skip sugary drinks, desserts and sweetened snacks. Read labels and " +
                "choose unsweetened options. Fruit is fine. Check in each day you stayed within " +
                "your limit.",
            safetyNotes = "If you have diabetes or take medication affecting blood sugar, talk to " +
                "your doctor before changing your diet.",
            defaultTargetValue = null,
            targetUnit = null,
            checkInPrompt = "Did you avoid added sugar today?",
            integrationKey = INTEGRATION_MANUAL,
            benefits = "Steadier energy, better dental health and fewer cravings over time."
        ),
        ChallengeTemplate(
            id = ID_HYDRATION,
            title = "Hydration Challenge",
            description = "Reach your daily water goal for 21 days. Progress is tracked automatically.",
            category = CATEGORY_NUTRITION,
            durationDays = 21,
            difficulty = "easy",
            instructions = "Set your own daily target in millilitres. Log water in the Water tracker " +
                "and the day is checked in automatically once you reach your target.",
            safetyNotes = "Do not force yourself to drink far beyond thirst. If you have kidney, " +
                "heart or other medical conditions, follow your doctor's fluid advice.",
            defaultTargetValue = 2000.0,
            targetUnit = "ml",
            checkInPrompt = "Did you reach your water goal today?",
            integrationKey = INTEGRATION_WATER,
            benefits = "Better focus, digestion and energy through the day."
        ),
        ChallengeTemplate(
            id = ID_DAILY_MEDITATION,
            title = "Daily Meditation",
            description = "Meditate every day for 21 days to build a calm, consistent routine.",
            category = CATEGORY_MINDFULNESS,
            durationDays = 21,
            difficulty = "easy",
            instructions = "Find a quiet spot, set a timer and focus on your breath. Start with the " +
                "target minutes below and increase slowly. Add it as a habit to tick it off in the " +
                "Habits tab.",
            safetyNotes = "If meditation brings up distressing thoughts, stop and consider talking " +
                "to a health professional.",
            defaultTargetValue = 10.0,
            targetUnit = "min",
            checkInPrompt = "Did you meditate today?",
            integrationKey = INTEGRATION_HABIT,
            benefits = "Lower stress, better sleep and improved attention."
        ),
        ChallengeTemplate(
            id = ID_COLD_EXPOSURE,
            title = "Cold Exposure",
            description = "Optional: end your shower with short cold exposure for 30 days.",
            category = CATEGORY_DISCIPLINE,
            durationDays = 30,
            difficulty = "hard",
            instructions = "Finish your normal shower with 15 to 60 seconds of cool water. Build up " +
                "gradually, breathe slowly and stop if you feel unwell. Never skip warming up " +
                "afterwards.",
            safetyNotes = "OPTIONAL and not suitable for everyone. Do NOT attempt if you have heart " +
                "or blood pressure problems, Raynaud's, are pregnant, or feel unwell. Never do " +
                "cold exposure alone in open water or while driving, and stop at once if you feel " +
                "dizzy, numb or short of breath. Consult a doctor first if unsure.",
            defaultTargetValue = null,
            targetUnit = null,
            checkInPrompt = "Did you complete your cold exposure safely today?",
            integrationKey = INTEGRATION_MANUAL,
            benefits = "Builds mental resilience and discipline."
        ),
        ChallengeTemplate(
            id = ID_WEEKLY_DEEP_WORK,
            title = "Weekly Deep Work",
            description = "Protect a daily block of distraction-free focus. Pick your own duration.",
            category = CATEGORY_PRODUCTIVITY,
            durationDays = 7,
            difficulty = "medium",
            instructions = "Choose one important task, silence notifications and work without " +
                "interruption for your target hours. Repeat the 7-day cycle or choose a longer " +
                "duration when starting.",
            safetyNotes = "Take short breaks, stay hydrated and do not sacrifice sleep for focus time.",
            defaultTargetValue = 2.0,
            targetUnit = "hours",
            checkInPrompt = "Did you finish your deep work block today?",
            integrationKey = INTEGRATION_MANUAL,
            benefits = "More meaningful output in less time."
        ),
        ChallengeTemplate(
            id = ID_JOURNALING,
            title = "Daily Journaling",
            description = "Write a short journal entry every day for 30 days.",
            category = CATEGORY_MINDFULNESS,
            durationDays = 30,
            difficulty = "easy",
            instructions = "Spend a few minutes writing about your day, gratitude or goals. Any " +
                "format works - paper or digital. Optionally add a daily habit reminder.",
            safetyNotes = "",
            defaultTargetValue = null,
            targetUnit = null,
            checkInPrompt = "Did you write in your journal today?",
            integrationKey = INTEGRATION_JOURNAL,
            benefits = "Clearer thinking, emotional awareness and a record of progress."
        )
    )

    /** Insert-if-missing; existing rows are never overwritten. */
    suspend fun seed(dao: ChallengeDao) {
        dao.insertTemplates(templates)
    }

    fun requiresSafetyAcknowledgement(templateId: String): Boolean =
        templateId == ID_COLD_EXPOSURE

    fun isDurationEditable(templateId: String): Boolean =
        templateId == ID_WEEKLY_DEEP_WORK

    fun isTargetEditable(template: ChallengeTemplate): Boolean =
        template.targetUnit != null

    fun supportsLinkedHabit(integrationKey: String): Boolean =
        integrationKey == INTEGRATION_HABIT || integrationKey == INTEGRATION_JOURNAL
}
