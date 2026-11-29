package com.example.remote

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object WebRemoteCrypto {

    private const val CODE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val AES_GCM_TAG_BITS = 128
    private const val AES_GCM_IV_BYTES = 12
    private val secureRandom = SecureRandom()

    fun generatePairingCode(): String {
        val groups = (0 until 3).map {
            buildString(4) {
                repeat(4) {
                    append(CODE_ALPHABET[secureRandom.nextInt(CODE_ALPHABET.length)])
                }
            }
        }
        return "AUTO-${groups.joinToString("-")}"
    }

    fun normalizePairingCode(raw: String): String = raw.trim().uppercase()

    fun deriveTopic(pairingCode: String): String {
        val normalized = normalizePairingCode(pairingCode)
        val digest = sha256("auto-ai-lite-topic:$normalized".toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { byte -> "%02x".format(byte) }
        return "autoai_${hex.take(24)}"
    }

    fun deriveAesKeyBytes(pairingCode: String): ByteArray {
        val normalized = normalizePairingCode(pairingCode)
        return sha256("auto-ai-lite-e2ee:$normalized".toByteArray(Charsets.UTF_8))
    }

    fun encryptPacket(pairingCode: String, plaintextJson: String): String {
        val keyBytes = deriveAesKeyBytes(pairingCode)
        val iv = ByteArray(AES_GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(keyBytes, "AES"),
            GCMParameterSpec(AES_GCM_TAG_BITS, iv)
        )
        val cipherBytes = cipher.doFinal(plaintextJson.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + cipherBytes.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
        return encodeBase64(combined)
    }

    fun decryptPacket(pairingCode: String, base64Payload: String): String? {
        return try {
            val raw = decodeBase64(base64Payload.trim())
            if (raw.size <= AES_GCM_IV_BYTES + 16) return null
            val iv = raw.copyOfRange(0, AES_GCM_IV_BYTES)
            val cipherBytes = raw.copyOfRange(AES_GCM_IV_BYTES, raw.size)
            val keyBytes = deriveAesKeyBytes(pairingCode)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(keyBytes, "AES"),
                GCMParameterSpec(AES_GCM_TAG_BITS, iv)
            )
            val plainBytes = cipher.doFinal(cipherBytes)
            String(plainBytes, Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun sha256(input: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(input)

    internal fun encodeBase64(data: ByteArray): String {
        val table = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val out = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val b1 = if (i + 1 < data.size) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (i + 2 < data.size) data[i + 2].toInt() and 0xFF else 0

            out.append(table[b0 ushr 2])
            out.append(table[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            out.append(if (i + 1 < data.size) table[((b1 and 0x0F) shl 2) or (b2 ushr 6)] else '=')
            out.append(if (i + 2 < data.size) table[b2 and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    internal fun decodeBase64(input: String): ByteArray {
        val clean = input.replace("\n", "").replace("\r", "").trim()
        require(clean.length % 4 == 0) { "Invalid Base64 length" }
        if (clean.isEmpty()) return ByteArray(0)

        val padding = clean.takeLastWhile { it == '=' }.length
        val outLen = (clean.length / 4) * 3 - padding
        val out = ByteArray(outLen)
        var outIdx = 0
        var i = 0
        while (i < clean.length) {
            val c0 = base64Val(clean[i])
            val c1 = base64Val(clean[i + 1])
            val c2 = if (clean[i + 2] == '=') 0 else base64Val(clean[i + 2])
            val c3 = if (clean[i + 3] == '=') 0 else base64Val(clean[i + 3])

            val triple = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            if (outIdx < outLen) out[outIdx++] = ((triple ushr 16) and 0xFF).toByte()
            if (outIdx < outLen) out[outIdx++] = ((triple ushr 8) and 0xFF).toByte()
            if (outIdx < outLen) out[outIdx++] = (triple and 0xFF).toByte()
            i += 4
        }
        return out
    }

    private fun base64Val(ch: Char): Int = when (ch) {
        in 'A'..'Z' -> ch - 'A'
        in 'a'..'z' -> ch - 'a' + 26
        in '0'..'9' -> ch - '0' + 52
        '+' -> 62
        '/' -> 63
        else -> throw IllegalArgumentException("Invalid Base64 char: $ch")
    }
}
