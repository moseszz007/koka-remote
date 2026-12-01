package io.github.moseszz007.kokaremote.util

import android.os.Build
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager

/**
 * Поиск LuCI-роутера в текущей Wi-Fi сети.
 * Сначала проверяется шлюз и частые адреса, по кнопке — вся подсеть.
 * Пароли не отправляются: запрашивается только страница входа LuCI.
 */
object RouterDiscovery {

	data class Found(
		val host: String,
		val port: Int,
		val https: Boolean,
		val title: String?
	)

	private val COMMON_HOSTS = listOf(
		"192.168.1.1",
		"192.168.0.1",
		"192.168.31.1",
		"192.168.50.1",
		"10.0.0.1"
	)

	private val trustAll: SSLContext by lazy {
		val manager = object : X509TrustManager {
			override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
			override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
			override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
		}
		SSLContext.getInstance("TLS").apply { init(null, arrayOf(manager), SecureRandom()) }
	}

	/** Быстрый поиск: шлюз Wi-Fi и популярные адреса. */
	suspend fun quick(context: Context): List<Found> = withContext(Dispatchers.IO) {
		val info = wifiInfo(context) ?: return@withContext emptyList()
		val hosts = LinkedHashSet<String>()
		info.gateway?.let(hosts::add)
		hosts.addAll(COMMON_HOSTS)

		coroutineScope {
			hosts.map { host -> async { probeHost(host, 700) } }.awaitAll()
		}.flatten().distinctBy { it.host }
	}

	/** Глубокий поиск: перебор адресов подсети (только по кнопке). */
	suspend fun deep(
		context: Context,
		onProgress: (done: Int, total: Int) -> Unit
	): List<Found> = withContext(Dispatchers.IO) {
		val info = wifiInfo(context) ?: return@withContext emptyList()
		val hosts = subnetHosts(info)
		if (hosts.isEmpty()) return@withContext emptyList()

		val total = hosts.size
		var done = 0
		val found = java.util.Collections.synchronizedList(mutableListOf<Found>())
		val semaphore = Semaphore(24)

		coroutineScope {
			hosts.map { host ->
				async {
					semaphore.withPermit {
						if (hasOpenWebPort(host, 240)) {
							probeHost(host, 550).firstOrNull()?.let { hit ->
								if (found.none { it.host == hit.host }) found.add(hit)
							}
						}
					}
					synchronized(found) {
						done += 1
						onProgress(done, total)
					}
				}
			}.awaitAll()
		}

		found.toList().sortedBy { it.host }
	}

	/** Шлюз текущей Wi-Fi-сети (VPN игнорируется). */
	fun wifiGateway(context: Context): String? = wifiInfo(context)?.gateway

	private data class WifiInfo(
		val gateway: String?,
		val local: Inet4Address?,
		val prefix: Int
	)

	private fun wifiInfo(context: Context): WifiInfo? {
		val cm = context.getSystemService(ConnectivityManager::class.java) ?: return null
		val network = cm.allNetworks.firstOrNull { network ->
			val caps = cm.getNetworkCapabilities(network) ?: return@firstOrNull false
			caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
				!caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
		} ?: return null

		val lp = cm.getLinkProperties(network) ?: return null
		val gateway = lp.routes
			?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
			?.gateway?.hostAddress
			?: if (Build.VERSION.SDK_INT >= 30) lp.dhcpServerAddress?.hostAddress else null

		val link = lp.linkAddresses
			?.firstOrNull { it.address is Inet4Address && !it.address.isLoopbackAddress }
		val local = link?.address as? Inet4Address

		return WifiInfo(
			gateway = gateway,
			local = local,
			prefix = link?.prefixLength ?: 24
		)
	}

	private fun subnetHosts(info: WifiInfo): List<String> {
		val local = info.local ?: return emptyList()
		val prefix = info.prefix.coerceIn(24, 30)
		val own = ipToLong(local.address)
		val mask = (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
		val network = own and mask
		val size = (1L shl (32 - prefix)) - 1

		val hosts = mutableListOf<String>()
		var i = 1L
		while (i < size) {
			val value = network + i
			if (value != own) hosts.add(longToIp(value))
			i += 1
		}
		return hosts
	}

	private fun probeHost(host: String, timeoutMs: Int): List<Found> {
		val http = probe(host, 80, false, timeoutMs)
		if (http != null) return listOf(http)

		val https = probe(host, 443, true, timeoutMs)
		return if (https != null) listOf(https) else emptyList()
	}

	private fun probe(host: String, port: Int, https: Boolean, timeoutMs: Int): Found? {
		var connection: HttpURLConnection? = null
		return try {
			val scheme = if (https) "https" else "http"
			connection = URL("$scheme://$host:$port/cgi-bin/luci/").openConnection() as HttpURLConnection
			connection.connectTimeout = timeoutMs
			connection.readTimeout = timeoutMs
			connection.instanceFollowRedirects = true
			connection.requestMethod = "GET"
			connection.setRequestProperty("Accept", "text/html,application/xhtml+xml")
			connection.setRequestProperty("User-Agent", "WRT-Remote-discovery")

			if (connection is HttpsURLConnection) {
				connection.sslSocketFactory = trustAll.socketFactory
				connection.hostnameVerifier = HostnameVerifier { _, _ -> true }
			}

			val code = connection.responseCode
			val stream = if (code >= 400) connection.errorStream else connection.inputStream
			val body = stream?.bufferedReader()?.use { it.readText().take(16384) }.orEmpty()
			val server = connection.headerFields
				?.entries
				?.firstOrNull { it.key.equals("Server", ignoreCase = true) }
				?.value?.joinToString(" ").orEmpty()
			val loginRequired = connection.headerFields
				?.entries
				?.firstOrNull { it.key.equals("x-luci-login-required", ignoreCase = true) }
				?.value?.any { it.equals("yes", ignoreCase = true) } == true

			val looksLuci = loginRequired ||
				body.contains("luci_username", ignoreCase = true) ||
				body.contains("luci-static", ignoreCase = true) ||
				body.contains("luci", ignoreCase = true) ||
				server.contains("uhttpd", ignoreCase = true)

			// LuCI на неавторизованный запрос отвечает 403, а не 200/302.
			if ((code in 200..399 || code == 401 || code == 403) && looksLuci) {
				val title = TITLE_RE.find(body)?.groupValues?.getOrNull(1)
					?.trim()
					?.take(80)
					?.takeIf { it.isNotBlank() }
				Found(host, port, https, title)
			} else {
				null
			}
		} catch (_: Exception) {
			null
		} finally {
			runCatching { connection?.disconnect() }
		}
	}

	private fun hasOpenWebPort(host: String, timeoutMs: Int): Boolean {
		for (port in intArrayOf(80, 443)) {
			try {
				Socket().use { socket ->
					socket.connect(InetSocketAddress(host, port), timeoutMs)
				}
				return true
			} catch (_: Exception) {
				// пробуем следующий порт
			}
		}
		return false
	}

	private fun ipToLong(bytes: ByteArray): Long {
		var value = 0L
		for (i in 0 until 4) {
			value = (value shl 8) or (bytes[i].toLong() and 0xFF)
		}
		return value
	}

	private fun longToIp(value: Long): String =
		listOf(
			(value ushr 24) and 0xFF,
			(value ushr 16) and 0xFF,
			(value ushr 8) and 0xFF,
			value and 0xFF
		).joinToString(".")

	private val TITLE_RE = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
}
