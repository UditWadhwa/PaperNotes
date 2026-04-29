package com.uditw.papernotes.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uditw.papernotes.data.prefs.SecurePrefs
import com.uditw.papernotes.sync.SshKeyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class SettingsViewModel(
    private val appCtx: Context,
    private val prefs: SecurePrefs,
    private val sshKeys: SshKeyManager,
) : ViewModel() {

    data class State(
        val remoteUrl: String = "git@github-personal:UditWadhwa/cuddly-octo-train.git",
        val branch: String = "main",
        val authorName: String = "",
        val authorEmail: String = "",
        val publicKey: String? = null,
        val testResult: String? = null,
        val saving: Boolean = false,
    )

    private val _state = MutableStateFlow(
        State(
            remoteUrl = prefs.remoteUrl ?: "git@github-personal:UditWadhwa/cuddly-octo-train.git",
            branch = prefs.branch,
            authorName = prefs.authorName ?: "",
            authorEmail = prefs.authorEmail ?: "",
            publicKey = sshKeys.publicKey()
        )
    )
    val state: StateFlow<State> = _state.asStateFlow()

    fun setRemoteUrl(v: String) { _state.value = _state.value.copy(remoteUrl = v) }
    fun setBranch(v: String) { _state.value = _state.value.copy(branch = v) }
    fun setAuthorName(v: String) { _state.value = _state.value.copy(authorName = v) }
    fun setAuthorEmail(v: String) { _state.value = _state.value.copy(authorEmail = v) }

    fun generateKey() {
        val pub = sshKeys.generate()
        _state.value = _state.value.copy(publicKey = pub)
    }

    fun copyPublicKey() {
        val pub = _state.value.publicKey ?: return
        val cm = appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("PaperNotes SSH public key", pub))
    }

    fun save() {
        val s = _state.value
        prefs.remoteUrl = s.remoteUrl.trim()
        prefs.branch = s.branch.trim().ifEmpty { "main" }
        prefs.authorName = s.authorName.trim()
        prefs.authorEmail = s.authorEmail.trim()
    }

    fun testConnection() {
        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, testResult = "Testing…")
            val ok = withContext(Dispatchers.IO) {
                save()
                val workTree = File(appCtx.filesDir, "git/repo")
                val sshHome = File(appCtx.filesDir, "git/sshhome")
                com.uditw.papernotes.sync.GitClient(workTree, prefs, sshHome).lsRemote()
            }
            _state.value = _state.value.copy(saving = false, testResult = if (ok) "✓ Connected" else "✗ Failed — check key & URL")
        }
    }
}
