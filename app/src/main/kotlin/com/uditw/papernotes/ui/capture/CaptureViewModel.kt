package com.uditw.papernotes.ui.capture

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uditw.papernotes.data.repo.NoteRepository
import com.uditw.papernotes.ocr.OcrEngine
import com.uditw.papernotes.parse.DateParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

class CaptureViewModel(
    private val appCtx: Context,
    private val repo: NoteRepository,
    private val ocrLazy: OcrEngine,
) : ViewModel() {

    data class State(
        val running: Boolean = false,
        val rawOcr: String = "",
        val date: LocalDate? = null,
        val bodyText: String = "",
        val sourceImagePath: String? = null,
        val saved: Boolean = false,
        val error: String? = null,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    fun runOcr(uri: Uri) {
        viewModelScope.launch {
            _state.value = _state.value.copy(running = true, error = null)
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    appCtx.contentResolver.openInputStream(uri).use {
                        BitmapFactory.decodeStream(it) ?: error("Cannot decode image")
                    }
                }
                val cached = persistToCache(bitmap)
                val text = ocrLazy.recognize(bitmap)
                val parsed = DateParser.parse(text)
                _state.value = State(
                    running = false,
                    rawOcr = text,
                    date = parsed.date,
                    bodyText = parsed.bodyLines.joinToString("\n"),
                    sourceImagePath = cached.absolutePath,
                )
            } catch (t: Throwable) {
                _state.value = _state.value.copy(running = false, error = t.message ?: t.javaClass.simpleName)
            }
        }
    }

    fun setDate(d: LocalDate) {
        _state.value = _state.value.copy(date = d)
    }

    fun setBody(text: String) {
        _state.value = _state.value.copy(bodyText = text)
    }

    fun save() {
        val current = _state.value
        val date = current.date ?: return
        val lines = current.bodyText.split('\n').filter { it.isNotBlank() }.map { it.trim() }
        viewModelScope.launch {
            repo.appendOrCreate(date, lines, current.sourceImagePath)
            _state.value = current.copy(saved = true)
        }
    }

    private fun persistToCache(bm: Bitmap): File {
        val dir = File(appCtx.cacheDir, "captures").apply { mkdirs() }
        val out = File(dir, "capture-${System.currentTimeMillis()}.jpg")
        out.outputStream().use { bm.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        return out
    }
}
