package com.uditw.papernotes.ui.month

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uditw.papernotes.data.db.NoteEntity
import com.uditw.papernotes.data.repo.NoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.YearMonth

class MonthViewModel(private val repo: NoteRepository) : ViewModel() {

    data class State(val notes: List<NoteEntity> = emptyList())

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    fun load(ym: YearMonth) {
        viewModelScope.launch {
            repo.observeMonth(ym).collect { _state.value = State(it) }
        }
    }
}
