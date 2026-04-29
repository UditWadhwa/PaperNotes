package com.uditw.papernotes.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.uditw.papernotes.di.AppContainer
import com.uditw.papernotes.ui.capture.CaptureViewModel
import com.uditw.papernotes.ui.day.DayViewModel
import com.uditw.papernotes.ui.home.HomeViewModel
import com.uditw.papernotes.ui.month.MonthViewModel
import com.uditw.papernotes.ui.settings.SettingsViewModel

/**
 * Single ViewModel factory wired to the manual DI graph in [AppContainer].
 */
class ViewModelFactory(ctx: Context) : ViewModelProvider.Factory {

    private val appCtx: Context = ctx.applicationContext
    private val container = AppContainer.get(appCtx)

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(HomeViewModel::class.java) ->
            HomeViewModel(appCtx, container.noteRepo, container.securePrefs) as T
        modelClass.isAssignableFrom(CaptureViewModel::class.java) ->
            CaptureViewModel(appCtx, container.noteRepo, container.ocr) as T
        modelClass.isAssignableFrom(MonthViewModel::class.java) ->
            MonthViewModel(container.noteRepo) as T
        modelClass.isAssignableFrom(DayViewModel::class.java) ->
            DayViewModel(container.noteRepo) as T
        modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
            SettingsViewModel(appCtx, container.securePrefs, container.sshKeys) as T
        else -> throw IllegalArgumentException("Unknown VM: $modelClass")
    }
}
