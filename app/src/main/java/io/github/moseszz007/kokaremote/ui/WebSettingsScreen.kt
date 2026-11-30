package io.github.moseszz007.kokaremote.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.net.http.SslError
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.moseszz007.kokaremote.KokaApp
import io.github.moseszz007.kokaremote.data.RouterProfile
import io.github.moseszz007.kokaremote.data.Tofu

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebSettingsScreen(vm: MainViewModel, profile: RouterProfile, onBack: () -> Unit) {
	val context = LocalContext.current
	val store = (context.applicationContext as KokaApp).container.secureStore
	val cookie = vm.webCookie()

	var progress by remember { mutableIntStateOf(0) }
	var error by remember { mutableStateOf<String?>(null) }
	var reloadKey by remember { mutableIntStateOf(0) }

	val webView = remember {
		WebView(context).apply {
			settings.javaScriptEnabled = true
			settings.domStorageEnabled = true
			settings.databaseEnabled = true
			settings.loadWithOverviewMode = true
			settings.useWideViewPort = true
			settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
			settings.userAgentString = settings.userAgentString + " WRT-Remote/0.2.2"

			CookieManager.getInstance().setAcceptCookie(true)

			webViewClient = object : WebViewClient() {
				override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
					error = null
					progress = 0
				}

				override fun onPageFinished(view: WebView?, url: String?) {
					progress = 100
				}

				override fun onReceivedError(
					view: WebView?,
					request: WebResourceRequest?,
					errorResponse: WebResourceError?
				) {
					if (request?.isForMainFrame == true) {
						error = "Не удалось загрузить страницу LuCI"
					}
				}

				override fun onReceivedSslError(
					view: WebView?,
					handler: SslErrorHandler?,
					sslError: SslError?
				) {
					val certificate = sslError?.certificate?.x509Certificate
					if (certificate != null && Tofu.check(store, profile.host, certificate)) {
						handler?.proceed()
					} else {
						handler?.cancel()
						error = "Сертификат роутера не совпадает с сохранённым отпечатком"
					}
				}
			}

			webChromeClient = object : WebChromeClient() {
				override fun onProgressChanged(view: WebView?, newProgress: Int) {
					progress = newProgress
				}
			}
		}
	}

	BackHandler {
		if (webView.canGoBack()) webView.goBack() else onBack()
	}

	LaunchedEffect(reloadKey, cookie) {
		cookie?.takeIf { it.isNotBlank() }?.let { value ->
			CookieManager.getInstance().setCookie(profile.baseUrl, value)
			CookieManager.getInstance().flush()
		}
		webView.loadUrl(profile.baseUrl + "/cgi-bin/luci/")
	}

	DisposableEffect(Unit) {
		onDispose {
			webView.stopLoading()
			webView.destroy()
		}
	}

	Scaffold(
		topBar = {
			TopAppBar(
				title = { Text("Все настройки") },
				navigationIcon = {
					IconButton(onClick = onBack) {
						Icon(Icons.Outlined.ArrowBack, contentDescription = "Назад")
					}
				}
			)
		}
	) { padding ->
		Column(
			modifier = Modifier
				.padding(padding)
				.fillMaxSize()
		) {
			if (progress in 1..99) {
				LinearProgressIndicator(
					progress = { progress / 100f },
					modifier = Modifier.fillMaxWidth()
				)
			}

			Box(modifier = Modifier.fillMaxSize()) {
				AndroidView(
					factory = { webView },
					modifier = Modifier.fillMaxSize()
				)

				if (error != null) {
					Column(
						modifier = Modifier
							.align(Alignment.Center)
							.padding(24.dp),
						horizontalAlignment = Alignment.CenterHorizontally
					) {
						Text(
							text = error ?: "",
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.error
						)
						Button(onClick = {
							error = null
							reloadKey++
						}) { Text("Повторить") }
					}
				}

				if (progress in 1..99) {
					CircularProgressIndicator(
						modifier = Modifier.align(Alignment.Center)
					)
				}
			}
		}
	}
}
