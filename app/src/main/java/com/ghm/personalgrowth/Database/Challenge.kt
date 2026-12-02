package com.ghm.personalgrowth.Database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update

/** Static catalog entry (seeded on first use). */
@Entity(tableName = "challenge_templates")
data class ChallengeTemplate(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String, // nutrition|fitness|mindfulness|productivity|discipline
    val durationDays: Int,
    val difficulty: String, // easy|medium|hard
    val instructions: String,
    val safetyNotes: String,
    val defaultTargetValue: Double?,
    val targetUnit: String?,
    val checkInPrompt: String,
    val integrationKey: String, // water|habit|workout|manual|journal
    val benefits: String
)

/** A challenge the user started. "available" is never stored. */
@Entity(tableName = "user_challenges")
data class UserChallenge(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: String,
    val title: String,
    val category: String,
    val status: String, // active|paused|completed|abandoned
    val startDate: String, // YYYY-MM-DD
    val endDate: String, // YYYY-MM-DD, inclusive
    val durationDays: Int,
    val targetValue: Double?,
    val linkedHabitId: Long? = null,
    val createLinkedHabit: Boolean = false,
    val note: String? = null
)

@Entity(
    tableName = "challenge_checkins",
    indices = [Index(value = ["userChallengeId", "dateString"], unique = true)]
)
data class ChallengeCheckIn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userChallengeId: Long,
    val dateString: String,
    val completed: Boolean,
    val value: Double? = null,
    val note: String? = null,
    val source: String = "manual" // manual|water|habit|workout|journal
)

object ChallengeStatus {
    const val ACTIVE = "active"
    const val PAUSED = "paused"
    const val COMPLETED = "completed"
    const val ABANDONED = "abandoned"
}

object ChallengeSource {
    const val MANUAL = "manual"
    const val WATER = "water"
    const val HABIT = "habit"
    const val WORKOUT = "workout"
    const val JOURNAL = "journal"
}

@Dao
interface ChallengeDao {
    // Templates
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTemplates(templates: List<ChallengeTemplate>)

    @Query("SELECT * FROM challenge_templates ORDER BY title ASC")
    suspend fun getTemplates(): List<ChallengeTemplate>

    @Query("SELECT * FROM challenge_templates WHERE id = :id")
    suspend fun getTemplate(id: String): ChallengeTemplate?

    @Query("SELECT COUNT(*) FROM challenge_templates")
    suspend fun getTemplateCount(): Int

    // User challenges
    @Insert
    suspend fun insertUserChallenge(challenge: UserChallenge): Long

    @Update
    suspend fun updateUserChallenge(challenge: UserChallenge)

    @Delete
    suspend fun deleteUserChallenge(challenge: UserChallenge)

    @Query("SELECT * FROM user_challenges WHERE id = :id")
    suspend fun getById(id: Long): UserChallenge?

    @Query("SELECT * FROM user_challenges WHERE status = 'active' ORDER BY startDate DESC, id DESC")
    suspend fun getActive(): List<UserChallenge>

    @Query("SELECT * FROM user_challenges WHERE status IN ('active', 'paused') ORDER BY startDate DESC, id DESC")
    suspend fun getActiveAndPaused(): List<UserChallenge>

    @Query("SELECT * FROM user_challenges WHERE status = :status ORDER BY startDate DESC, id DESC")
    suspend fun getByStatus(status: String): List<UserChallenge>

    @Query(
        "SELECT * FROM user_challenges WHERE templateId = :templateId " +
            "AND status IN ('active', 'paused') ORDER BY id DESC LIMIT 1"
    )
    suspend fun getOngoingForTemplate(templateId: String): UserChallenge?

    @Query("SELECT * FROM user_challenges WHERE status = 'active' AND linkedHabitId = :habitId")
    suspend fun getActiveByLinkedHabit(habitId: Long): List<UserChallenge>

    // Check-ins
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheckIn(checkIn: ChallengeCheckIn): Long

    @Query("SELECT * FROM challenge_checkins WHERE userChallengeId = :userChallengeId ORDER BY dateString ASC")
    suspend fun getCheckIns(userChallengeId: Long): List<ChallengeCheckIn>

    @Query(
        "SELECT * FROM challenge_checkins WHERE userChallengeId = :userChallengeId " +
            "AND dateString = :date LIMIT 1"
    )
    suspend fun getCheckInForDate(userChallengeId: Long, date: String): ChallengeCheckIn?

    @Query("DELETE FROM challenge_checkins WHERE userChallengeId = :userChallengeId AND dateString = :date")
    suspend fun deleteCheckInForDate(userChallengeId: Long, date: String)

    @Query("DELETE FROM challenge_checkins WHERE userChallengeId = :userChallengeId")
    suspend fun deleteCheckInsFor(userChallengeId: Long)

    @Query("SELECT COUNT(*) FROM challenge_checkins WHERE userChallengeId = :userChallengeId AND completed = 1")
    suspend fun countCompleted(userChallengeId: Long): Int
}
