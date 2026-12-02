package com.ghm.personalgrowth.Database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ghm.personalgrowth.BuildConfig

/**
 * Unified app database: fitness/wellness/water + tasks + timetable.
 */
@Database(
    entities = [
        UserProfile::class,
        DailyNutrition::class,
        BMIRecord::class,
        SleepRecord::class,
        Habit::class,
        HabitLog::class,
        Workout::class,
        StepsRecord::class,
        WaterIntake::class,
        WaterIntakeSettings::class,
        Task::class,
        TimeTable::class,
        ChallengeTemplate::class,
        UserChallenge::class,
        ChallengeCheckIn::class
    ],
    version = 9,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class FitnessDatabase : RoomDatabase() {
    abstract fun fitnessDao(): FitnessDao
    abstract fun waterIntakeDao(): WaterIntakeDao
    abstract fun waterIntakeSettingsDao(): WaterIntakeSettingsDao
    abstract fun taskDao(): TaskDao
    abstract fun timeTableDao(): TimeTableDao
    abstract fun challengeDao(): ChallengeDao

    companion object {
        @Volatile
        private var INSTANCE: FitnessDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS water_intake (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        amount REAL NOT NULL,
                        timestamp INTEGER NOT NULL,
                        dateString TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS water_intake_settings (
                        id INTEGER NOT NULL,
                        dailyGoal REAL NOT NULL,
                        startTime TEXT NOT NULL,
                        endTime TEXT NOT NULL,
                        intervalMinutes INTEGER NOT NULL,
                        enabled INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tasks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL,
                        startTime INTEGER,
                        endTime INTEGER,
                        alertEnabled INTEGER NOT NULL,
                        selectedDate INTEGER,
                        reminderTime INTEGER,
                        reminderDuration INTEGER NOT NULL,
                        reminderType TEXT,
                        isCompleted INTEGER NOT NULL,
                        category TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS timetable (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        startMinute INTEGER NOT NULL,
                        endMinute INTEGER NOT NULL,
                        dayKey TEXT NOT NULL,
                        category TEXT NOT NULL,
                        note TEXT NOT NULL,
                        done INTEGER NOT NULL,
                        color INTEGER NOT NULL,
                        notificationsEnabled INTEGER NOT NULL,
                        startTime TEXT NOT NULL,
                        day TEXT NOT NULL,
                        rowIndex INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE timetable ADD COLUMN repeatsWeekly INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE timetable ADD COLUMN doneOn TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS mood_records")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE tasks ADD COLUMN onTimetable INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS challenge_templates (
                        id TEXT NOT NULL,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        category TEXT NOT NULL,
                        durationDays INTEGER NOT NULL,
                        difficulty TEXT NOT NULL,
                        instructions TEXT NOT NULL,
                        safetyNotes TEXT NOT NULL,
                        defaultTargetValue REAL,
                        targetUnit TEXT,
                        checkInPrompt TEXT NOT NULL,
                        integrationKey TEXT NOT NULL,
                        benefits TEXT NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_challenges (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        templateId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        status TEXT NOT NULL,
                        startDate TEXT NOT NULL,
                        endDate TEXT NOT NULL,
                        durationDays INTEGER NOT NULL,
                        targetValue REAL,
                        linkedHabitId INTEGER,
                        createLinkedHabit INTEGER NOT NULL,
                        note TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS challenge_checkins (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userChallengeId INTEGER NOT NULL,
                        dateString TEXT NOT NULL,
                        completed INTEGER NOT NULL,
                        value REAL,
                        note TEXT,
                        source TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "index_challenge_checkins_userChallengeId_dateString " +
                        "ON challenge_checkins (userChallengeId, dateString)"
                )
            }
        }

        fun getDatabase(context: Context): FitnessDatabase {
            return INSTANCE ?: synchronized(this) {
                val builder = Room.databaseBuilder(
                    context.applicationContext,
                    FitnessDatabase::class.java,
                    "fitness_database"
                ).addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                if (BuildConfig.DEBUG) {
                    builder.fallbackToDestructiveMigration()
                }
                val instance = builder.build()
                INSTANCE = instance
                instance
            }
        }
    }
}
