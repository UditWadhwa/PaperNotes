package com.uditw.papernotes.sync

import com.uditw.papernotes.data.prefs.SecurePrefs
import java.io.ByteArrayOutputStream
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.util.Base64

/**
 * Generates a fresh ed25519 keypair and persists the private half encrypted in
 * `SecurePrefs`. Returns the public half in OpenSSH `ssh-ed25519 ...` format so it
 * can be added as a GitHub deploy key.
 *
 * Implementation note: BouncyCastle is not bundled — we rely on the JDK provider
 * (`Ed25519`, available on Android 13+ via the Conscrypt provider). The private key
 * is stored in PKCS#8 PEM form so JGit's Apache MINA SSHD transport can load it
 * via `SecurityUtils.loadKeyPairIdentities`.
 */
class SshKeyManager(private val prefs: SecurePrefs) {

    /** True if a keypair has already been provisioned. */
    fun hasKey(): Boolean = !prefs.sshPrivateKey.isNullOrBlank()

    /** Generate + persist a fresh keypair. Returns the public half in OpenSSH format. */
    fun generate(label: String = "papernotes@android"): String {
        val gen = KeyPairGenerator.getInstance("Ed25519")
        gen.initialize(255, SecureRandom())
        val pair = gen.generateKeyPair()

        prefs.sshPrivateKey = privateKeyToPkcs8Pem(pair)
        val pub = publicKeyToOpenSsh(pair, label)
        prefs.sshPublicKey = pub
        return pub
    }

    fun publicKey(): String? = prefs.sshPublicKey
    fun privateKeyPem(): String? = prefs.sshPrivateKey

    private fun privateKeyToPkcs8Pem(pair: KeyPair): String {
        val der = pair.private.encoded
        val b64 = Base64.getMimeEncoder(64, byteArrayOf('\n'.code.toByte())).encodeToString(der)
        return "-----BEGIN PRIVATE KEY-----\n$b64\n-----END PRIVATE KEY-----\n"
    }

    /**
     * OpenSSH ed25519 public key wire format:
     *   string "ssh-ed25519"
     *   string <32 raw public bytes>
     * encoded base64, with type prefix and label suffix.
     */
    private fun publicKeyToOpenSsh(pair: KeyPair, label: String): String {
        val raw = ed25519RawPublicKey(pair)
        val baos = ByteArrayOutputStream()
        writeSshString(baos, "ssh-ed25519".toByteArray(Charsets.UTF_8))
        writeSshString(baos, raw)
        val payload = Base64.getEncoder().encodeToString(baos.toByteArray())
        return "ssh-ed25519 $payload $label"
    }

    private fun writeSshString(out: ByteArrayOutputStream, bytes: ByteArray) {
        val len = bytes.size
        out.write((len ushr 24) and 0xFF)
        out.write((len ushr 16) and 0xFF)
        out.write((len ushr 8) and 0xFF)
        out.write(len and 0xFF)
        out.write(bytes)
    }

    /**
     * The X.509 SubjectPublicKeyInfo for ed25519 is:
     *   SEQUENCE { AlgorithmIdentifier(1.3.101.112), BIT STRING (raw 32 bytes) }
     * The raw 32-byte public key sits at the tail. This helper extracts it.
     */
    private fun ed25519RawPublicKey(pair: KeyPair): ByteArray {
        val encoded = pair.public.encoded
        // Find the BIT STRING tag (0x03), skip its length + the unused-bits byte.
        var i = 0
        while (i < encoded.size - 2) {
            if (encoded[i] == 0x03.toByte()) {
                val len = encoded[i + 1].toInt() and 0xFF
                // ed25519 raw public is always 32 bytes; +1 for unused-bits byte.
                if (len == 33) {
                    val out = ByteArray(32)
                    System.arraycopy(encoded, i + 3, out, 0, 32)
                    return out
                }
            }
            i++
        }
        // Fallback: assume the last 32 bytes.
        return encoded.copyOfRange(encoded.size - 32, encoded.size)
    }
}
