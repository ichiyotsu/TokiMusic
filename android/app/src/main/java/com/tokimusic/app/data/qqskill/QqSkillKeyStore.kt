package com.tokimusic.app.data.qqskill

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal interface QqSkillKeyStore {
    fun exists(): Boolean
    fun load(): String?
    fun save(key: String)
    fun clear()
}

/** The AES key lives in AndroidKeyStore; ciphertext is outside auto-backup/sync preferences. */
internal class AndroidQqSkillKeyStore(context: Context) : QqSkillKeyStore {
    private val file = AtomicFile(File(context.noBackupFilesDir, "qq-skill-key-v1"))
    private val alias = "tokimusic.qq.skill.daily.v1"
    private fun keystore() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    override fun exists(): Boolean = file.baseFile.exists()

    private fun encryptKey(): SecretKey {
        val store = keystore()
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(256).build())
        }.generateKey()
    }

    override fun load(): String? {
        if (!exists()) return null
        val blob = file.readFully()
        check(blob.size in 29..1024 && blob[0] == 1.toByte())
        val key = keystore().getKey(alias, null) as? SecretKey ?: error("Unavailable key")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, blob.copyOfRange(1, 13)))
        val clear = cipher.doFinal(blob.copyOfRange(13, blob.size))
        return try {
            clear.toString(Charsets.UTF_8).also { check(validQqSkillKey(it)) }
        } finally { clear.fill(0) }
    }

    override fun save(key: String) {
        require(validQqSkillKey(key))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, encryptKey())
        check(cipher.iv.size == 12)
        val plain = key.toByteArray(Charsets.UTF_8)
        val encrypted = try { cipher.doFinal(plain) } finally { plain.fill(0) }
        val output = file.startWrite()
        try {
            output.write(byteArrayOf(1) + cipher.iv + encrypted)
            file.finishWrite(output)
        } catch (e: Exception) {
            file.failWrite(output)
            throw e
        }
    }

    override fun clear() {
        // Delete ciphertext and cryptographic key, even if one of the two actions fails.
        val result = runCatching { file.delete(); check(!exists()) }
        val keyResult = runCatching { keystore().deleteEntry(alias) }
        if (result.isFailure && keyResult.isFailure) error("Unable to remove credential")
    }
}
