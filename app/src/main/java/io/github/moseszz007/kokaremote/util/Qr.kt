package io.github.moseszz007.kokaremote.util

import android.net.Uri

data class QrRouter(
	val name: String,
	val host: String,
	val port: Int,
	val https: Boolean
)

object QrPayload {

	/**
	 * Поддерживаются:
	 *  - koka://router?host=192.168.1.1&port=80&https=0&name=Kitchen
	 *  - http://192.168.1.1 / https://router.local:443
	 *  - 192.168.1.1:80
	 */
	fun parse(raw: String): QrRouter? {
		val text = raw.trim()
		if (text.isBlank()) return null

		val uri = runCatching { Uri.parse(text) }.getOrNull() ?: return null

		if (uri.scheme.equals("koka", true)) {
			val host = uri.getQueryParameter("host")?.trim().orEmpty()
			if (host.isBlank()) return null
			val https = uri.getQueryParameter("https")?.let {
				it == "1" || it.equals("true", true)
			} ?: false
			val port = uri.getQueryParameter("port")?.toIntOrNull()
				?: if (https) 443 else 80
			val name = uri.getQueryParameter("name")?.trim().takeUnless { it.isNullOrBlank() }
				?: host
			return QrRouter(name, host, port, https)
		}

		if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) {
			val https = uri.scheme.equals("https", true)
			val host = uri.host ?: return null
			val port = if (uri.port > 0) uri.port else if (https) 443 else 80
			return QrRouter(host, host, port, https)
		}

		val asUrl = runCatching { Uri.parse("http://$text") }.getOrNull() ?: return null
		val host = asUrl.host ?: return null
		val port = if (asUrl.port > 0) asUrl.port else 80
		return QrRouter(host, host, port, false)
	}
}
