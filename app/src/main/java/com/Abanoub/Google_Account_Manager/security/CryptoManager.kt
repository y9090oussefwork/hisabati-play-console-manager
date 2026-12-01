package com.Abanoub.Google_Account_Manager.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Handles AES-256-GCM encryption via Android Keystore for stored passwords/sensitive fields,
 * PBKDF2 + AES-256-GCM for encrypted backups, and salted SHA-256 for PIN verification.
 */
object CryptoManager {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "hisabati_master_key_v1"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH_BITS = 128
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val PREFIX_ENC = "ENC_V1:"

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existingKey != null) return existingKey

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return ""
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteBuffer.allocate(1 + iv.size + cipherBytes.size)
            .put(iv.size.toByte())
            .put(iv)
            .put(cipherBytes)
            .array()
        return PREFIX_ENC + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decrypt(encryptedText: String): String {
        if (encryptedText.isEmpty()) return ""
        if (!encryptedText.startsWith(PREFIX_ENC)) return encryptedText
        return try {
            val raw = Base64.decode(encryptedText.removePrefix(PREFIX_ENC), Base64.NO_WRAP)
            val buffer = ByteBuffer.wrap(raw)
            val ivLength = buffer.get().toInt() and 0xFF
            val iv = ByteArray(ivLength)
            buffer.get(iv)
            val cipherBytes = ByteArray(buffer.remaining())
            buffer.get(cipherBytes)

            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(),
                GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            )
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    fun generateSalt(): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        return salt.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = (salt + ":" + pin).toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, salt: String, expectedHash: String): Boolean {
        if (pin.isEmpty() || salt.isEmpty() || expectedHash.isEmpty()) return false
        return hashPin(pin, salt) == expectedHash
    }

    fun encryptWithPassphrase(plainBytes: ByteArray, passphrase: String): ByteArray {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(GCM_IV_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val cipherBytes = cipher.doFinal(plainBytes)

        return ByteBuffer.allocate(4 + salt.size + iv.size + cipherBytes.size)
            .put("GAM1".toByteArray(Charsets.US_ASCII))
            .put(salt)
            .put(iv)
            .put(cipherBytes)
            .array()
    }

    fun decryptWithPassphrase(encryptedBytes: ByteArray, passphrase: String): ByteArray {
        val buffer = ByteBuffer.wrap(encryptedBytes)
        val header = ByteArray(4)
        buffer.get(header)
        require(String(header, Charsets.US_ASCII) == "GAM1") { "صيغة ملف النسخة الاحتياطية غير صالحة" }

        val salt = ByteArray(16)
        buffer.get(salt)
        val iv = ByteArray(GCM_IV_LENGTH_BYTES)
        buffer.get(iv)
        val cipherBytes = ByteArray(buffer.remaining())
        buffer.get(cipherBytes)

        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        return cipher.doFinal(cipherBytes)
    }

    private const val STREAM_CHUNK_SIZE = 256 * 1024

    /**
     * Streams plaintext written to the inner [OutputStream] as authenticated 256KB AES-256-GCM chunks
     * prefixed with "GAM2" + 16-byte PBKDF2 salt + 8-byte IV prefix.
     */
    fun encryptStreamWithPassphrase(
        output: OutputStream,
        passphrase: String,
        writer: (OutputStream) -> Unit
    ) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val ivPrefix = ByteArray(8).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(passphrase, salt)

        val dataOut = DataOutputStream(output)
        dataOut.write("GAM2".toByteArray(Charsets.US_ASCII))
        dataOut.write(salt)
        dataOut.write(ivPrefix)

        val chunkOut = ChunkedGcmOutputStream(dataOut, key, ivPrefix)
        writer(chunkOut)
        chunkOut.finish()
        dataOut.flush()
    }

    /**
     * Streams and authenticates "GAM2" chunked AES-256-GCM data into the [reader] callback.
     */
    fun decryptStreamWithPassphrase(
        input: InputStream,
        passphrase: String,
        reader: (InputStream) -> Unit
    ) {
        val dataIn = DataInputStream(input)
        val header = ByteArray(4)
        dataIn.readFully(header)
        require(String(header, Charsets.US_ASCII) == "GAM2") { "صيغة ملف النسخة الاحتياطية غير صالحة" }

        val salt = ByteArray(16)
        dataIn.readFully(salt)
        val ivPrefix = ByteArray(8)
        dataIn.readFully(ivPrefix)
        val key = deriveKey(passphrase, salt)

        val chunkIn = ChunkedGcmInputStream(dataIn, key, ivPrefix)
        reader(chunkIn)
    }

    private fun buildChunkIv(ivPrefix: ByteArray, chunkIndex: Int): ByteArray =
        ByteBuffer.allocate(GCM_IV_LENGTH_BYTES).put(ivPrefix).putInt(chunkIndex).array()

    private fun buildChunkAad(chunkIndex: Int, isFinal: Boolean): ByteArray =
        ByteBuffer.allocate(5).putInt(chunkIndex).put(if (isFinal) 1.toByte() else 0.toByte()).array()

    private class ChunkedGcmOutputStream(
        private val out: DataOutputStream,
        private val key: SecretKeySpec,
        private val ivPrefix: ByteArray
    ) : OutputStream() {
        private val buffer = ByteArray(STREAM_CHUNK_SIZE)
        private var pos = 0
        private var chunkIndex = 0
        private var finished = false

        override fun write(b: Int) {
            buffer[pos++] = b.toByte()
            if (pos == buffer.size) flushChunk(isFinal = false)
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            var offset = off
            var remaining = len
            while (remaining > 0) {
                val space = buffer.size - pos
                val toCopy = minOf(space, remaining)
                System.arraycopy(b, offset, buffer, pos, toCopy)
                pos += toCopy
                offset += toCopy
                remaining -= toCopy
                if (pos == buffer.size) {
                    flushChunk(isFinal = false)
                }
            }
        }

        private fun flushChunk(isFinal: Boolean) {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(
                Cipher.ENCRYPT_MODE,
                key,
                GCMParameterSpec(GCM_TAG_LENGTH_BITS, buildChunkIv(ivPrefix, chunkIndex))
            )
            cipher.updateAAD(buildChunkAad(chunkIndex, isFinal))
            val encrypted = cipher.doFinal(buffer, 0, pos)
            out.writeBoolean(isFinal)
            out.writeInt(encrypted.size)
            out.write(encrypted)
            pos = 0
            chunkIndex++
        }

        fun finish() {
            if (!finished) {
                flushChunk(isFinal = true)
                finished = true
            }
        }

        override fun close() {
            finish()
        }
    }

    private class ChunkedGcmInputStream(
        private val input: DataInputStream,
        private val key: SecretKeySpec,
        private val ivPrefix: ByteArray
    ) : InputStream() {
        private var currentPlain: ByteArray = ByteArray(0)
        private var pos = 0
        private var chunkIndex = 0
        private var reachedFinal = false

        override fun read(): Int {
            val single = ByteArray(1)
            val n = read(single, 0, 1)
            return if (n == -1) -1 else single[0].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            while (pos >= currentPlain.size) {
                if (reachedFinal) return -1
                if (!readNextChunk()) return -1
            }
            val avail = currentPlain.size - pos
            val toRead = minOf(avail, len)
            System.arraycopy(currentPlain, pos, b, off, toRead)
            pos += toRead
            return toRead
        }

        private fun readNextChunk(): Boolean {
            val isFinal = try {
                input.readBoolean()
            } catch (_: EOFException) {
                error("ملف النسخة الاحتياطية غير مكتمل أو تالف")
            }
            val encLen = input.readInt()
            require(encLen in 16..(STREAM_CHUNK_SIZE + 64)) { "حجم كتلة التشفير غير صالح" }
            val encBytes = ByteArray(encLen)
            input.readFully(encBytes)

            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                key,
                GCMParameterSpec(GCM_TAG_LENGTH_BITS, buildChunkIv(ivPrefix, chunkIndex))
            )
            cipher.updateAAD(buildChunkAad(chunkIndex, isFinal))
            currentPlain = cipher.doFinal(encBytes)
            pos = 0
            chunkIndex++
            reachedFinal = isFinal
            return true
        }
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 65536, 256)
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }
}
