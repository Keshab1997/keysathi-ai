package com.keshab1997.keysathi_ai

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Stores only the revocable Hub app credential, encrypted with an Android Keystore key. */
internal object HubCredentialStore {
    private const val STORE = "keysathi_hub_credentials"
    private const val PAYLOAD = "encrypted_payload"
    private const val KEY_ALIAS = "keysathi.ai.hub.credentials.v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12

    data class Config(val hubUrl: String, val appId: String, val appToken: String)

    fun save(context: Context, hubUrl: String, appId: String, appToken: String) {
        require(Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            "Secure Hub credentials require Android 6 or newer."
        }
        val normalizedUrl = hubUrl.trim().trimEnd('/')
        require(normalizedUrl.startsWith("https://")) { "Hub URL must use HTTPS." }
        require(appId.isNotBlank()) { "Hub app ID is required." }
        require(appToken.isNotBlank()) { "Hub app token is required." }

        val plain = JSONObject()
            .put("hubUrl", normalizedUrl)
            .put("appId", appId.trim())
            .put("appToken", appToken.trim())
            .toString()
            .toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(plain)
        val packed = cipher.iv + encrypted
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
            .edit()
            .putString(PAYLOAD, Base64.encodeToString(packed, Base64.NO_WRAP))
            .apply()
    }

    fun read(context: Context): Config? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return null
        val encoded = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
            .getString(PAYLOAD, null) ?: return null
        return try {
            val packed = Base64.decode(encoded, Base64.NO_WRAP)
            if (packed.size <= IV_BYTES) return null
            val iv = packed.copyOfRange(0, IV_BYTES)
            val encrypted = packed.copyOfRange(IV_BYTES, packed.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            val json = JSONObject(String(cipher.doFinal(encrypted), Charsets.UTF_8))
            Config(
                hubUrl = json.getString("hubUrl"),
                appId = json.getString("appId"),
                appToken = json.getString("appToken"),
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE).edit().clear().apply()
        runCatching {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS)
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }
}
