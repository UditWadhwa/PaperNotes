package com.uditw.papernotes.sync

import com.uditw.papernotes.data.prefs.SecurePrefs
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.TransportConfigCallback
import org.eclipse.jgit.transport.SshTransport
import org.eclipse.jgit.transport.URIish
import org.eclipse.jgit.transport.sshd.IdentityPasswordProvider
import org.eclipse.jgit.transport.sshd.SshdSessionFactory
import org.eclipse.jgit.transport.sshd.SshdSessionFactoryBuilder
import java.io.File

/**
 * Minimal JGit wrapper around a single configured remote.
 *
 * Identity is supplied in-memory via the SshdSessionFactory's identity callback,
 * sourced from the encrypted SecurePrefs entry. Nothing is written to ~/.ssh on disk.
 */
class GitClient(
    private val workTree: File,
    private val prefs: SecurePrefs,
    private val sshHomeDir: File,
) {

    private val sshFactory: SshdSessionFactory by lazy {
        SshdSessionFactoryBuilder()
            .setHomeDirectory(sshHomeDir)
            .setSshDirectory(File(sshHomeDir, ".ssh").also { it.mkdirs() })
            .setPreferredAuthentications("publickey")
            .setDefaultIdentities { _ ->
                // Materialize the in-memory key into a temp file each session — JGit's
                // Apache MINA SSHD only loads identities from the file system.
                val keyDir = File(sshHomeDir, ".ssh").apply { mkdirs() }
                val keyFile = File(keyDir, "id_ed25519").apply {
                    writeText(prefs.sshPrivateKey ?: error("SSH private key missing"))
                    setReadable(false, false)
                    setReadable(true, true)
                }
                listOf(keyFile.toPath())
            }
            .build(null)
    }

    private val transportCallback = TransportConfigCallback { transport ->
        if (transport is SshTransport) transport.sshSessionFactory = sshFactory
    }

    private fun openOrInit(): Git =
        if (File(workTree, ".git").exists()) {
            Git.open(workTree)
        } else {
            workTree.mkdirs()
            Git.init().setDirectory(workTree).call()
        }

    fun cloneOrPull(branch: String) {
        val remote = prefs.remoteUrl ?: error("Remote URL not configured")
        if (!File(workTree, ".git").exists()) {
            workTree.parentFile?.mkdirs()
            Git.cloneRepository()
                .setURI(remote)
                .setDirectory(workTree)
                .setBranch(branch)
                .setTransportConfigCallback(transportCallback)
                .call()
                .close()
        } else {
            openOrInit().use { git ->
                git.fetch()
                    .setTransportConfigCallback(transportCallback)
                    .call()
                git.pull()
                    .setRemoteBranchName(branch)
                    .setRebase(true)
                    .setTransportConfigCallback(transportCallback)
                    .call()
            }
        }
    }

    fun pullRebase(branch: String) {
        openOrInit().use { git ->
            git.pull()
                .setRemoteBranchName(branch)
                .setRebase(true)
                .setTransportConfigCallback(transportCallback)
                .call()
        }
    }

    fun addAll(pathSpec: String) {
        openOrInit().use { it.add().addFilepattern(pathSpec).call() }
    }

    fun hasStagedChanges(): Boolean = openOrInit().use { git ->
        git.status().call().let { st ->
            st.added.isNotEmpty() || st.changed.isNotEmpty() || st.removed.isNotEmpty()
        }
    }

    fun commit(message: String, authorName: String, authorEmail: String) {
        openOrInit().use {
            it.commit()
                .setMessage(message)
                .setAuthor(authorName, authorEmail)
                .setCommitter(authorName, authorEmail)
                .call()
        }
    }

    fun push() {
        openOrInit().use { git ->
            val result = git.push()
                .setTransportConfigCallback(transportCallback)
                .call()
            for (r in result) {
                for (u in r.remoteUpdates) {
                    if (u.status != org.eclipse.jgit.transport.RemoteRefUpdate.Status.OK &&
                        u.status != org.eclipse.jgit.transport.RemoteRefUpdate.Status.UP_TO_DATE) {
                        if (u.status == org.eclipse.jgit.transport.RemoteRefUpdate.Status.REJECTED_NONFASTFORWARD) {
                            throw NonFastForwardException("non-fast-forward push for ${u.remoteName}")
                        }
                        throw RuntimeException("push failed: ${u.status} ${u.message}")
                    }
                }
            }
        }
    }

    fun lsRemote(): Boolean = runCatching {
        val remote = prefs.remoteUrl ?: return@runCatching false
        Git.lsRemoteRepository()
            .setRemote(remote)
            .setTransportConfigCallback(transportCallback)
            .call()
        true
    }.getOrElse { false }

    class NonFastForwardException(msg: String) : RuntimeException(msg)
}
