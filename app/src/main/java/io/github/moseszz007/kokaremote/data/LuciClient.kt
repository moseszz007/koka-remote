package io.github.moseszz007.kokaremote.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Клиент LuCI: вход, cookie-сессия, ubus JSON-RPC, чтение файлов и команды.
 * Пароль используется только в login() и нигде не сохраняется.
 */
class LuciClient(
	private val profile: RouterProfile,
	private val store: SecureStore,
	restored: SessionData? = null
) {

	private val json = Json {
		ignoreUnknownKeys = true
		isLenient = true
	}

	private val cookieJar = SessionCookieJar()

	private val ssl = Tofu.sslFor(profile, store)

	private val client: OkHttpClient = OkHttpClient.Builder()
		.connectTimeout(12, TimeUnit.SECONDS)
		.readTimeout(25, TimeUnit.SECONDS)
		.writeTimeout(25, TimeUnit.SECONDS)
		.cookieJar(cookieJar)
		.apply {
			if (profile.https) {
				sslSocketFactory(ssl.first, ssl.second)
				if (profile.allowSelfSigned)
					hostnameVerifier { _, _ -> true }
			}
		}
		.build()

	var session: SessionData? = restored
		private set

	init {
		restored?.let { cookieJar.load(it.cookie, profile.host) }
	}

	val cookieHeader: String get() = cookieJar.header()

	fun baseUrl(): String = profile.baseUrl

	suspend fun login(password: String): SessionData = withContext(Dispatchers.IO) {
		val form = FormBody.Builder()
			.add("luci_username", profile.username)
			.add("luci_password", password)
			.build()

		val request = Request.Builder()
			.url(profile.baseUrl + "/cgi-bin/luci")
			.post(form)
			.build()

		client.newCall(request).execute().use { response ->
			if (!response.isSuccessful) {
				throw IOException("Вход: HTTP ${response.code}")
			}

			val body = response.body?.string().orEmpty()
			if (body.contains("name=\"luci_password\"") || body.contains("luci_password_confirmation")) {
				throw IOException("Неверный логин или пароль")
			}
		}

		val overview = fetchHtml("/cgi-bin/luci/admin/status/overview")
		if (overview.contains("name=\"luci_password\"")) {
			throw IOException("Неверный логин или пароль")
		}

		val sessionId = SESSION_RE.find(overview)?.groupValues?.getOrNull(1)
			?: cookieJar.value("ubus_rpc_session")
			?: cookieJar.value("sysauth_http")
			?: cookieJar.value("sysauth_https")
			?: ""

		val token = TOKEN_RE.find(overview)?.groupValues?.getOrNull(1).orEmpty()

		val data = SessionData(cookieJar.header(), sessionId, token)
		session = data
		data
	}

	suspend fun ubus(
		obj: String,
		method: String,
		args: JsonObject = JsonObject(emptyMap())
	): JsonElement = withContext(Dispatchers.IO) {
		val current = session ?: throw SessionExpiredException()
		if (current.sessionId.isBlank() && current.cookie.isBlank()) {
			throw SessionExpiredException()
		}

		val payload = buildJsonObject {
			put("jsonrpc", "2.0")
			put("id", 1)
			put("method", "call")
			putJsonArray("params") {
				add(JsonPrimitive(current.sessionId.ifBlank { cookieJar.value("ubus_rpc_session") ?: "" }))
				add(JsonPrimitive(obj))
				add(JsonPrimitive(method))
				add(args)
			}
		}

		val request = Request.Builder()
			.url(profile.baseUrl + "/cgi-bin/luci/admin/ubus")
			.post(payload.toString().toRequestBody(JSON_MEDIA))
			.header("Accept", "application/json")
			.apply { if (current.csrf.isNotBlank()) header("X-CSRF-Token", current.csrf) }
			.build()

		client.newCall(request).execute().use { response ->
			if (response.code == 401 || response.code == 403) {
				session = null
				store.clearSession(profile.id)
				throw SessionExpiredException()
			}
			if (!response.isSuccessful) {
				throw IOException("ubus: HTTP ${response.code}")
			}

			val text = response.body?.string().orEmpty()
			val root = runCatching { json.parseToJsonElement(text).jsonObject }
				.getOrElse { throw IOException("ubus: неверный ответ") }

			root["error"]?.let { err ->
				val msg = err.jsonObject["message"]?.jsonPrimitive?.contentOrNull ?: "ошибка ubus"
				if (obj == "log" && msg.contains("Access denied", ignoreCase = true)) {
					throw IOException(
						"Журнал недоступен: ACL LuCI не разрешает log.read. " +
							"Установите на роутер файл koka-remote-log.json и перезапустите rpcd."
					)
				}
				val sessionCritical = obj in setOf("system", "service", "session", "luci", "uci")
				if (sessionCritical && msg.contains("Access denied", ignoreCase = true)) {
					// Чаще всего это протухшая сессия после перезапуска rpcd/обновления
					// темы, а не реальный ACL. Сбрасываем и просим войти заново.
					session = null
					store.clearSession(profile.id)
					throw SessionExpiredException("Сессия устарела — войдите заново")
				}
				throw IOException(msg)
			}

			val result = root["result"] as? JsonArray ?: throw IOException("ubus: пустой ответ")
			val status = result.getOrNull(0)?.jsonPrimitive?.intOrNull ?: -1
			if (status != 0) {
				throw IOException("ubus $obj.$method: код $status")
			}
			result.getOrNull(1) ?: JsonNull
		}
	}

	suspend fun exec(vararg command: String): ExecResult = withContext(Dispatchers.IO) {
		runCatching {
			val data = ubus(
				"file",
				"exec",
				buildJsonObject {
					putJsonArray("command") {
						command.forEach { add(JsonPrimitive(it)) }
					}
				}
			).jsonObject

			ExecResult(
				code = data["code"]?.jsonPrimitive?.intOrNull ?: -1,
				stdout = data["stdout"]?.jsonPrimitive?.contentOrNull.orEmpty(),
				stderr = data["stderr"]?.jsonPrimitive?.contentOrNull.orEmpty()
			)
		}.getOrElse { ExecResult(-1, "", it.message.orEmpty()) }
	}

	suspend fun readFile(path: String): ByteArray? = withContext(Dispatchers.IO) {
		runCatching {
			val data = ubus(
				"file",
				"read",
				buildJsonObject { put("path", path) }
			).jsonObject

			// LuCI отдаёт текстовые файлы как есть, без base64.
			val text = data["data"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
			text.toByteArray(Charsets.UTF_8)
		}.getOrNull()
	}

	private suspend fun fetchHtml(path: String): String = withContext(Dispatchers.IO) {
		val request = Request.Builder()
			.url(profile.baseUrl + path)
			.get()
			.build()

		client.newCall(request).execute().use { response ->
			if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
			response.body?.string().orEmpty()
		}
	}

	private class SessionCookieJar : CookieJar {
		private val cookies = mutableListOf<Cookie>()

		override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
			cookies.forEach { incoming ->
				this.cookies.removeAll { it.name == incoming.name && it.domain == incoming.domain }
				this.cookies.add(incoming)
			}
		}

		override fun loadForRequest(url: HttpUrl): List<Cookie> =
			cookies.filter { it.matches(url) }

		fun value(name: String): String? =
			cookies.firstOrNull { it.name == name }?.value

		fun header(): String =
			cookies.joinToString("; ") { "${it.name}=${it.value}" }

		fun load(header: String, host: String) {
			if (header.isBlank()) return
			header.split(";").forEach { part ->
				val pair = part.trim()
				val eq = pair.indexOf('=')
				if (eq <= 0) return@forEach
				val name = pair.substring(0, eq).trim()
				val value = pair.substring(eq + 1).trim()
				if (name.isBlank()) return@forEach
				runCatching {
					cookies.add(
						Cookie.Builder()
							.domain(host)
							.path("/")
							.name(name)
							.value(value)
							.build()
					)
				}
			}
		}
	}

	companion object {
		private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
		private val SESSION_RE = Regex("""sessionid['"]?\s*[:=]\s*['"]([^'"]+)""")
		private val TOKEN_RE = Regex("""token['"]?\s*[:=]\s*['"]([^'"]+)""")
	}
}
