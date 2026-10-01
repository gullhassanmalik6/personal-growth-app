package com.ghm.personalgrowth.Database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [TimeTable::class], version = 2)
abstract class TimeTableDatabase : RoomDatabase() {

    abstract fun timeTableDao(): TimeTableDao

    companion object {
        @Volatile
        private var INSTANCE: TimeTableDatabase? = null

        fun getInstance(context: Context): TimeTableDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TimeTableDatabase::class.java,
                    "timetable_database"
                )
                    .fallbackToDestructiveMigration()  // This will rebuild the database if a migration is missing
                    .build()
                INSTANCE = instance
                instance
            }
        }

    }
}
