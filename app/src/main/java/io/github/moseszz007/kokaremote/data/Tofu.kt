package io.github.moseszz007.kokaremote.data

import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManager
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

object Tofu {

	fun fingerprint(cert: X509Certificate): String {
		val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
		return digest.joinToString("") { "%02x".format(it) }
	}

	/**
	 * Проверка по отпечатку: первый сертификат запоминается, последующие
	 * должны совпадать. Это защищает от подмены, но первый контакт
	 * доверяет сертификату — пользователь предупреждён в интерфейсе.
	 */
	fun check(store: SecureStore, host: String, cert: X509Certificate): Boolean {
		val fp = fingerprint(cert)
		val saved = store.pin(host)
		if (saved == null) {
			store.savePin(host, fp)
			return true
		}
		return saved == fp
	}

	fun sslFor(profile: RouterProfile, store: SecureStore): Pair<SSLSocketFactory, X509TrustManager> {
		val trust = if (profile.allowSelfSigned) {
			TofuTrustManager(store, profile.host)
		} else {
			defaultTrustManager()
		}

		val context = SSLContext.getInstance("TLS")
		context.init(null, arrayOf<TrustManager>(trust), SecureRandom())
		return context.socketFactory to trust
	}

	private fun defaultTrustManager(): X509TrustManager {
		val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
		factory.init(null as java.security.KeyStore?)
		return factory.trustManagers.filterIsInstance<X509TrustManager>().first()
	}
}

class TofuTrustManager(
	private val store: SecureStore,
	private val host: String
) : X509TrustManager {

	override fun checkClientTrusted(chain: Array<out X509Certificate>, authType: String) = Unit

	override fun checkServerTrusted(chain: Array<out X509Certificate>, authType: String) {
		val cert = chain.firstOrNull() ?: throw CertificateException("Пустая цепочка сертификатов")
		if (!Tofu.check(store, host, cert)) {
			throw CertificateException("Сертификат роутера изменился. Подключение остановлено.")
		}
	}

	override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
}
