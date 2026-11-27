package com.ghm.personalgrowth.Database

import androidx.room.*

@Dao
interface TaskDao {


    @Query("SELECT * FROM tasks WHERE isCompleted = 0")
    suspend fun getIncompleteTasks(): List<Task>

    @Query("SELECT * FROM tasks WHERE isCompleted = 1")
    suspend fun getCompletedTasks(): List<Task>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task): Long

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasks(): List<Task>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: Int): Task?

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Int)

    @Update
    suspend fun updateTask(task: Task)

    /////


    @Delete
    suspend fun deleteTask(task: Task)

}
