package com.uditw.papernotes.data.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Encrypted key/value store for the SSH private key and the Git remote config.
 * AES-256, hardware-backed where available.
 */
class SecurePrefs(ctx: Context) {

    private val prefs: SharedPreferences = run {
        val masterKey = MasterKey.Builder(ctx)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            ctx,
            FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    var sshPrivateKey: String?
        get() = prefs.getString(KEY_SSH_PRIVATE, null)
        set(v) { prefs.edit().putString(KEY_SSH_PRIVATE, v).apply() }

    var sshPublicKey: String?
        get() = prefs.getString(KEY_SSH_PUBLIC, null)
        set(v) { prefs.edit().putString(KEY_SSH_PUBLIC, v).apply() }

    var remoteUrl: String?
        get() = prefs.getString(KEY_REMOTE_URL, null)
        set(v) { prefs.edit().putString(KEY_REMOTE_URL, v).apply() }

    var branch: String
        get() = prefs.getString(KEY_BRANCH, "main") ?: "main"
        set(v) { prefs.edit().putString(KEY_BRANCH, v).apply() }

    var authorName: String?
        get() = prefs.getString(KEY_AUTHOR_NAME, null)
        set(v) { prefs.edit().putString(KEY_AUTHOR_NAME, v).apply() }

    var authorEmail: String?
        get() = prefs.getString(KEY_AUTHOR_EMAIL, null)
        set(v) { prefs.edit().putString(KEY_AUTHOR_EMAIL, v).apply() }

    var ingestComplete: Boolean
        get() = prefs.getBoolean(KEY_INGEST_DONE, false)
        set(v) { prefs.edit().putBoolean(KEY_INGEST_DONE, v).apply() }

    var lastSyncAtMillis: Long
        get() = prefs.getLong(KEY_LAST_SYNC, 0L)
        set(v) { prefs.edit().putLong(KEY_LAST_SYNC, v).apply() }

    fun isConfigured(): Boolean =
        !sshPrivateKey.isNullOrBlank() &&
        !remoteUrl.isNullOrBlank() &&
        !authorName.isNullOrBlank() &&
        !authorEmail.isNullOrBlank()

    companion object {
        private const val FILE = "papernotes_secure_prefs"
        private const val KEY_SSH_PRIVATE = "ssh_private_key"
        private const val KEY_SSH_PUBLIC  = "ssh_public_key"
        private const val KEY_REMOTE_URL  = "remote_url"
        private const val KEY_BRANCH      = "branch"
        private const val KEY_AUTHOR_NAME = "author_name"
        private const val KEY_AUTHOR_EMAIL = "author_email"
        private const val KEY_INGEST_DONE = "ingest_complete"
        private const val KEY_LAST_SYNC   = "last_sync_at"
    }
}
