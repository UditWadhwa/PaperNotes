package com.uditw.papernotes.ui.day

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uditw.papernotes.data.repo.NoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class DayViewModel(private val repo: NoteRepository) : ViewModel() {

    data class State(
        val date: LocalDate? = null,
        val body: String = "",
        val sourceImagePath: String? = null,
        val saved: Boolean = false
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    fun load(date: LocalDate) {
        viewModelScope.launch {
            val n = repo.getByDate(date)
            _state.value = State(date = date, body = n?.body ?: "", sourceImagePath = n?.sourceImagePath)
        }
    }

    fun setBody(text: String) { _state.value = _state.value.copy(body = text, saved = false) }

    fun save() {
        val s = _state.value
        val d = s.date ?: return
        viewModelScope.launch {
            repo.replaceBody(d, s.body)
            _state.value = s.copy(saved = true)
        }
    }
}
