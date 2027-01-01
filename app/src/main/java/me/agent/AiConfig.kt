package me.agent

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object AiConfig {
    private const val ALIAS = "musaedi_api_key_v1"
    @Volatile private var appContext: Context? = null

    @JvmStatic fun init(context: Context) { appContext = context.applicationContext }
    private fun prefs() = (appContext ?: throw IllegalStateException("إعدادات التطبيق غير جاهزة"))
        .getSharedPreferences("ai_config", Context.MODE_PRIVATE)

    @JvmStatic fun getProvider(): String = prefs().getString("provider", "gemini") ?: "gemini"
    @JvmStatic fun getModel(): String = prefs().getString("model", "") ?: ""
    @JvmStatic fun isScreenContextEnabled(): Boolean = prefs().getBoolean("share_screen_context", false)
    @JvmStatic fun hasApiKey(): Boolean = getApiKey().isNotEmpty()

    @JvmStatic fun saveSettings(provider: String, model: String, shareScreen: Boolean) {
        prefs().edit().putString("provider", if (provider == "openrouter") "openrouter" else "gemini")
            .putString("model", model.trim()).putBoolean("share_screen_context", shareScreen).apply()
    }

    @JvmStatic fun saveApiKey(value: String) {
        val keyText = value.trim()
        if (keyText.isEmpty()) return
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(keyText.toByteArray(Charsets.UTF_8))
        prefs().edit().putString("api_key_enc", Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)).apply()
    }

    @JvmStatic fun clearApiKey() { prefs().edit().remove("api_key_enc").apply() }

    @JvmStatic fun getApiKey(): String {
        val encoded = prefs().getString("api_key_enc", null) ?: return ""
        return try {
            val packed = Base64.decode(encoded, Base64.NO_WRAP)
            require(packed.size > 12)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, packed.copyOfRange(0, 12)))
            String(cipher.doFinal(packed.copyOfRange(12, packed.size)), Charsets.UTF_8)
        } catch (_: Exception) { "" }
    }

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore")
        store.load(null)
        val existing = store.getKey(ALIAS, null)
        if (existing is SecretKey) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }
}
