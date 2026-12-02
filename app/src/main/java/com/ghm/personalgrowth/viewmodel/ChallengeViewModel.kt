package com.ghm.personalgrowth.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ghm.personalgrowth.Database.ChallengeCheckIn
import com.ghm.personalgrowth.Database.ChallengeTemplate
import com.ghm.personalgrowth.Database.FitnessDatabase
import com.ghm.personalgrowth.challenges.ChallengeLibraryItem
import com.ghm.personalgrowth.challenges.ChallengeRepository
import com.ghm.personalgrowth.challenges.ChallengeSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One-shot results the UI reacts to (navigation, toasts). */
sealed class ChallengeEvent {
    data class Started(val userChallengeId: Long) : ChallengeEvent()
    object StartFailed : ChallengeEvent()
    object CheckInSaved : ChallengeEvent()
    object CheckInRejected : ChallengeEvent()
    data class StatusChanged(val newStatusAction: String) : ChallengeEvent()
}

class ChallengeViewModel(database: FitnessDatabase) : ViewModel() {

    private val repository = ChallengeRepository.from(database)

    private val _library = MutableLiveData<List<ChallengeLibraryItem>>(emptyList())
    val library: LiveData<List<ChallengeLibraryItem>> = _library

    private val _ongoing = MutableLiveData<List<ChallengeSummary>>(emptyList())
    val ongoing: LiveData<List<ChallengeSummary>> = _ongoing

    private val _template = MutableLiveData<ChallengeTemplate?>()
    val template: LiveData<ChallengeTemplate?> = _template

    private val _summary = MutableLiveData<ChallengeSummary?>()
    val summary: LiveData<ChallengeSummary?> = _summary

    private val _checkIns = MutableLiveData<List<ChallengeCheckIn>>(emptyList())
    val checkIns: LiveData<List<ChallengeCheckIn>> = _checkIns

    private val _events = MutableLiveData<ChallengeEvent?>()
    val events: LiveData<ChallengeEvent?> = _events

    fun consumeEvent() {
        _events.value = null
    }

    fun loadLibrary() {
        viewModelScope.launch {
            _library.value = withContext(Dispatchers.IO) { repository.getLibrary() }
        }
    }

    fun loadOngoing() {
        viewModelScope.launch {
            _ongoing.value = withContext(Dispatchers.IO) {
                repository.syncToday()
                repository.getOngoingChallenges()
            }
        }
    }

    fun loadTemplate(templateId: String) {
        viewModelScope.launch {
            _template.value = withContext(Dispatchers.IO) { repository.getTemplate(templateId) }
        }
    }

    fun loadSummary(userChallengeId: Long) {
        viewModelScope.launch {
            val (summary, checkIns) = withContext(Dispatchers.IO) {
                repository.syncToday()
                repository.getSummary(userChallengeId) to repository.getCheckIns(userChallengeId)
            }
            _summary.value = summary
            _checkIns.value = checkIns
        }
    }

    fun start(templateId: String, targetValue: Double?, createHabit: Boolean, durationDays: Int?) {
        viewModelScope.launch {
            val id = withContext(Dispatchers.IO) {
                repository.startChallenge(templateId, targetValue, createHabit, durationDays)
            }
            _events.value = if (id != null) ChallengeEvent.Started(id) else ChallengeEvent.StartFailed
        }
    }

    fun checkIn(userChallengeId: Long, completed: Boolean, note: String?) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                repository.recordManualCheckIn(userChallengeId, completed, note)
            }
            _events.value = if (ok) ChallengeEvent.CheckInSaved else ChallengeEvent.CheckInRejected
            loadSummary(userChallengeId)
        }
    }

    fun pause(userChallengeId: Long) = changeStatus(userChallengeId, ACTION_PAUSE) {
        repository.pause(it)
    }

    fun resume(userChallengeId: Long) = changeStatus(userChallengeId, ACTION_RESUME) {
        repository.resume(it)
    }

    fun abandon(userChallengeId: Long) = changeStatus(userChallengeId, ACTION_ABANDON) {
        repository.abandon(it)
    }

    fun complete(userChallengeId: Long) = changeStatus(userChallengeId, ACTION_COMPLETE) {
        repository.complete(it)
    }

    private fun changeStatus(
        id: Long,
        action: String,
        block: suspend (Long) -> Boolean
    ) {
        viewModelScope.launch {
            val changed = withContext(Dispatchers.IO) { block(id) }
            if (changed) _events.value = ChallengeEvent.StatusChanged(action)
            loadSummary(id)
        }
    }

    companion object {
        const val ACTION_PAUSE = "pause"
        const val ACTION_RESUME = "resume"
        const val ACTION_ABANDON = "abandon"
        const val ACTION_COMPLETE = "complete"
    }
}

class ChallengeViewModelFactory(private val database: FitnessDatabase) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChallengeViewModel::class.java)) {
            return ChallengeViewModel(database) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
