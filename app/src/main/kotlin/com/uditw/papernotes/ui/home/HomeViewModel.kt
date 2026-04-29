package com.uditw.papernotes.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.uditw.papernotes.data.prefs.SecurePrefs
import com.uditw.papernotes.data.repo.NoteRepository
import com.uditw.papernotes.di.AppContainer
import com.uditw.papernotes.sync.SyncWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.YearMonth

class HomeViewModel(
    appCtx: Context,
    private val repo: NoteRepository,
    private val prefs: SecurePrefs,
) : ViewModel() {

    data class State(
        val months: List<Pair<YearMonth, Int>> = emptyList(),
        val lastSyncAtMillis: Long = 0L,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val workManager = WorkManager.getInstance(appCtx)

    init {
        viewModelScope.launch {
            repo.observeMonthCounts().collect { rows ->
                _state.value = _state.value.copy(months = rows, lastSyncAtMillis = prefs.lastSyncAtMillis)
            }
        }
    }

    fun syncNow() {
        val req = OneTimeWorkRequestBuilder<SyncWorker>().build()
        workManager.enqueue(req)
    }
}
