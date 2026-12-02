package com.ghm.personalgrowth.challenges

import android.content.Context
import com.ghm.personalgrowth.R

/** Localized display text for challenge keys stored in the database. */
object ChallengeLabels {

    fun category(context: Context, key: String): String = when (key) {
        ChallengeCatalog.CATEGORY_NUTRITION -> context.getString(R.string.challenge_cat_nutrition)
        ChallengeCatalog.CATEGORY_FITNESS -> context.getString(R.string.challenge_cat_fitness)
        ChallengeCatalog.CATEGORY_MINDFULNESS -> context.getString(R.string.challenge_cat_mindfulness)
        ChallengeCatalog.CATEGORY_PRODUCTIVITY -> context.getString(R.string.challenge_cat_productivity)
        ChallengeCatalog.CATEGORY_DISCIPLINE -> context.getString(R.string.challenge_cat_discipline)
        else -> key.replaceFirstChar { it.uppercase() }
    }

    fun difficulty(context: Context, key: String): String = when (key) {
        "easy" -> context.getString(R.string.challenge_difficulty_easy)
        "medium" -> context.getString(R.string.challenge_difficulty_medium)
        "hard" -> context.getString(R.string.challenge_difficulty_hard)
        else -> key.replaceFirstChar { it.uppercase() }
    }

    fun meta(context: Context, category: String, durationDays: Int, difficulty: String): String =
        context.getString(
            R.string.challenge_meta_format,
            category(context, category),
            context.getString(R.string.challenge_duration_days, durationDays),
            difficulty(context, difficulty)
        )

    /** Whole numbers without a trailing ".0" (2000.0 -> "2000", 2.5 -> "2.5"). */
    fun number(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}
