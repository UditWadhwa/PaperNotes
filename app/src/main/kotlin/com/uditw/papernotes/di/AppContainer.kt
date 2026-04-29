package com.uditw.papernotes.di

import android.content.Context
import com.uditw.papernotes.data.db.AppDatabase
import com.uditw.papernotes.data.prefs.SecurePrefs
import com.uditw.papernotes.data.repo.NoteRepository
import com.uditw.papernotes.ocr.OcrEngine
import com.uditw.papernotes.sync.SshKeyManager

/**
 * Manual DI graph. Single instance per process.
 */
class AppContainer private constructor(appCtx: Context) {

    val securePrefs: SecurePrefs = SecurePrefs(appCtx)
    val noteRepo: NoteRepository = NoteRepository(AppDatabase.get(appCtx).noteDao())
    val sshKeys: SshKeyManager = SshKeyManager(securePrefs)

    /**
     * OCR is heavy to construct (loads two ONNX sessions). Keep it lazy so the
     * Application class doesn't pay for it at process start.
     */
    private val ocrLazy: Lazy<OcrEngine> = lazy { OcrEngine(appCtx) }
    val ocr: OcrEngine get() = ocrLazy.value

    companion object {
        @Volatile private var instance: AppContainer? = null

        fun get(ctx: Context): AppContainer = instance ?: synchronized(this) {
            instance ?: AppContainer(ctx.applicationContext).also { instance = it }
        }
    }
}
