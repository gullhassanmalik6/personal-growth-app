package com.ghm.personalgrowth.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.ghm.personalgrowth.Database.TimeTable
import com.ghm.personalgrowth.Database.TimeTableDatabase
import com.ghm.personalgrowth.model.TimetableEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TimetableViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "TimetableViewModel"
    private val dao = TimeTableDatabase.getInstance(application).timeTableDao()
    private val _events = MutableLiveData<List<TimetableEvent>>()
    val events: LiveData<List<TimetableEvent>> get() = _events

    fun loadEventsForWeek() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val allEvents = dao.getAllEvents().map { it.toTimetableEvent() }
                Log.d(TAG, "loadEventsForWeek: Loaded ${allEvents.size} events from database: $allEvents")
                _events.postValue(allEvents)
            } catch (e: Exception) {
                Log.e(TAG, "loadEventsForWeek: Error loading events", e)
                _events.postValue(emptyList())
            }
        }
    }

    fun getEventsForDay(day: String): List<TimetableEvent> {
        var events: List<TimetableEvent> = emptyList()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                events = dao.getEventsForDay(day).map { it.toTimetableEvent() }.sortedBy { it.rowIndex }
                Log.d(TAG, "getEventsForDay: Loaded ${events.size} events for $day: $events")
            } catch (e: Exception) {
                Log.e(TAG, "getEventsForDay: Error loading events for $day", e)
            }
        }
        return events
    }

    fun insertEvent(event: TimetableEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val id = dao.insert(event.toTimeTableEntity())
                Log.d(TAG, "insertEvent: Inserted event with ID: $id, event: $event")
                loadEventsForWeek()
            } catch (e: Exception) {
                Log.e(TAG, "insertEvent: Error inserting event: $event", e)
            }
        }
    }

    fun updateEvent(event: TimetableEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                dao.update(event.toTimeTableEntity())
                Log.d(TAG, "updateEvent: Updated event: ${event.title}")
                loadEventsForWeek()
            } catch (e: Exception) {
                Log.e(TAG, "updateEvent: Error updating event: ${event.title}", e)
            }
        }
    }

    fun deleteEvent(event: TimetableEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                dao.delete(event.toTimeTableEntity())
                Log.d(TAG, "deleteEvent: Deleted event: ${event.title}")
                loadEventsForWeek()
            } catch (e: Exception) {
                Log.e(TAG, "deleteEvent: Error deleting event: ${event.title}", e)
            }
        }
    }

    fun deleteAllEvents() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                dao.deleteAll()
                Log.d(TAG, "deleteAllEvents: Deleted all events")
                loadEventsForWeek()
            } catch (e: Exception) {
                Log.e(TAG, "deleteAllEvents: Error deleting all events", e)
            }
        }
    }
}

// Extension functions for mapping
fun TimeTable.toTimetableEvent() = TimetableEvent(
    id = id,
    title = title,
    startTime = startTime,
    day = day,
    rowIndex = rowIndex,
    color = color,
    notificationsEnabled = notificationsEnabled
)

fun TimetableEvent.toTimeTableEntity() = TimeTable(
    id = id,
    title = title,
    startTime = startTime,
    day = day,
    rowIndex = rowIndex,
    color = color,
    notificationsEnabled = notificationsEnabled
)