package com.ghm.personalgrowth.Database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ghm.personalgrowth.BuildConfig

/** Legacy DB — open only from [com.ghm.personalgrowth.utils.AppDbMigrator]. */
@Database(entities = [TimeTable::class], version = 4, exportSchema = false)
abstract class TimeTableDatabase : RoomDatabase() {

    abstract fun timeTableDao(): TimeTableDao

    companion object {
        @Volatile
        private var INSTANCE: TimeTableDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE timetable ADD COLUMN repeatsWeekly INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE timetable ADD COLUMN doneOn TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun getInstance(context: Context): TimeTableDatabase {
            return INSTANCE ?: synchronized(this) {
                val builder = Room.databaseBuilder(
                    context.applicationContext,
                    TimeTableDatabase::class.java,
                    "timetable_database"
                )
                builder.addMigrations(MIGRATION_3_4)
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
