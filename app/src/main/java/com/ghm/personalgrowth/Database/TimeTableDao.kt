package com.ghm.personalgrowth.Database

import androidx.room.*

@Dao
interface TimeTableDao {
    @Insert
    suspend fun insert(timeTable: TimeTable): Long

    @Query("SELECT * FROM timetable WHERE day = :day ORDER BY rowIndex ASC")
    suspend fun getEventsForDay(day: String): List<TimeTable>

    @Query("SELECT * FROM timetable")
    suspend fun getAllEvents(): List<TimeTable>

    @Update
    suspend fun update(timeTable: TimeTable)

    @Delete
    suspend fun delete(timeTable: TimeTable)

    @Query("DELETE FROM timetable")
    suspend fun deleteAll()
}