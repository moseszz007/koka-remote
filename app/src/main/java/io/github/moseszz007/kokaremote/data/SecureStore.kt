package io.github.moseszz007.kokaremote.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Зашифрованное хранилище: профили роутеров, сессии и отпечатки сертификатов.
 * Пароль пользователя здесь не хранится — только cookie/session/CSRF.
 */
class SecureStore(context: Context) {

	private val json = Json {
		ignoreUnknownKeys = true
		encodeDefaults = true
	}

	private val prefs = EncryptedSharedPreferences.create(
		context,
		"koka_secure",
		MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
		EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
		EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
	)

	fun routers(): List<RouterProfile> {
		val raw = prefs.getString(KEY_ROUTERS, null) ?: return emptyList()
		return runCatching { json.decodeFromString<List<RouterProfile>>(raw) }.getOrDefault(emptyList())
	}

	fun saveRouters(routers: List<RouterProfile>) {
		prefs.edit().putString(KEY_ROUTERS, json.encodeToString(routers)).apply()
	}

	fun activeId(): String? = prefs.getString(KEY_ACTIVE, null)

	fun setActiveId(id: String?) {
		prefs.edit().apply {
			if (id == null) remove(KEY_ACTIVE) else putString(KEY_ACTIVE, id)
		}.apply()
	}

	fun session(routerId: String): SessionData? {
		val raw = prefs.getString("session_$routerId", null) ?: return null
		return runCatching { json.decodeFromString<SessionData>(raw) }.getOrNull()
	}

	fun saveSession(routerId: String, session: SessionData) {
		prefs.edit().putString("session_$routerId", json.encodeToString(session)).apply()
	}

	fun clearSession(routerId: String) {
		prefs.edit().remove("session_$routerId").apply()
	}

	fun pin(host: String): String? = prefs.getString("pin_$host", null)

	fun savePin(host: String, fingerprint: String) {
		prefs.edit().putString("pin_$host", fingerprint).apply()
	}

	fun clearPin(host: String) {
		prefs.edit().remove("pin_$host").apply()
	}

	companion object {
		private const val KEY_ROUTERS = "routers"
		private const val KEY_ACTIVE = "active_router"
	}
}

/** Настройки приложения, не требующие шифрования. */
class SettingsStore(context: Context) {

	private val prefs = context.getSharedPreferences("koka_settings", Context.MODE_PRIVATE)

	var biometricEnabled: Boolean
		get() = prefs.getBoolean("biometric", false)
		set(value) = prefs.edit().putBoolean("biometric", value).apply()

	/** system | dark | light */
	var themeMode: String
		get() = prefs.getString("theme", "system") ?: "system"
		set(value) = prefs.edit().putString("theme", value).apply()

	var monitorEnabled: Boolean
		get() = prefs.getBoolean("monitor", false)
		set(value) = prefs.edit().putBoolean("monitor", value).apply()

	/** Интервал автообновления дашборда в секундах. */
	var refreshSeconds: Int
		get() = prefs.getInt("refresh_seconds", 30).coerceIn(10, 300)
		set(value) = prefs.edit().putInt("refresh_seconds", value.coerceIn(10, 300)).apply()
}
