package io.github.moseszz007.kokaremote.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moseszz007.kokaremote.data.Dashboard
import io.github.moseszz007.kokaremote.data.RouterProfile
import io.github.moseszz007.kokaremote.data.UiState
import io.github.moseszz007.kokaremote.ui.components.KokaCard
import io.github.moseszz007.kokaremote.ui.components.LabelValue
import io.github.moseszz007.kokaremote.ui.components.SectionTitle
import io.github.moseszz007.kokaremote.ui.components.StatusPill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.Socket

private data class PhoneNetwork(
	val wifi: Boolean,
	val ssid: String?,
	val phoneIp: String?,
	val gateway: String?,
	val dns: List<String>,
	val signal: Int?,
	val frequency: Int?,
	val linkMbps: Int?
)

private data class PingResult(
	val title: String,
	val target: String,
	val minMs: Long?,
	val avgMs: Long?
) {
	val online: Boolean get() = minMs != null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
	vm: MainViewModel,
	profile: RouterProfile,
	onBack: () -> Unit
) {
	val context = LocalContext.current
	val dashboardState by vm.dashboard.collectAsStateWithLifecycle()
	val dashboard = (dashboardState as? UiState.Data)?.value

	var phone by remember { mutableStateOf<PhoneNetwork?>(null) }
	var pings by remember { mutableStateOf<List<PingResult>>(emptyList()) }
	var pingRunning by remember { mutableStateOf(false) }
	var pingRound by remember { mutableIntStateOf(0) }

	LaunchedEffect(profile.id) {
		phone = withContext(Dispatchers.IO) { readPhoneNetwork(context) }
	}

	LaunchedEffect(profile.id, pingRound) {
		pingRunning = true
		pings = withContext(Dispatchers.IO) {
			listOf(
				ping("Роутер", profile.host, profile.port),
				ping("Интернет", "1.1.1.1", 443)
			)
		}
		pingRunning = false
	}

	Scaffold(
		topBar = {
			TopAppBar(
				title = { Text("Диагностика") },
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
				.verticalScroll(rememberScrollState())
				.padding(16.dp),
			verticalArrangement = Arrangement.spacedBy(12.dp)
		) {
			KokaCard {
				Row(verticalAlignment = Alignment.CenterVertically) {
					Icon(
						Icons.Outlined.Wifi,
						contentDescription = null,
						tint = MaterialTheme.colorScheme.primary,
						modifier = Modifier.size(20.dp)
					)
					Spacer(Modifier.width(8.dp))
					SectionTitle("Wi-Fi телефона", modifier = Modifier.weight(1f))
				}
				Spacer(Modifier.height(6.dp))
				val p = phone
				if (p == null) {
					Text(
						"Читаю параметры сети…",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				} else {
					Row(verticalAlignment = Alignment.CenterVertically) {
						Text(
							if (p.wifi) "Подключено по Wi-Fi" else "Wi-Fi не активно",
							style = MaterialTheme.typography.titleMedium,
							modifier = Modifier.weight(1f)
						)
						StatusPill(
							online = p.wifi,
							textOn = "Wi-Fi",
							textOff = "нет Wi-Fi"
						)
					}
					Spacer(Modifier.height(6.dp))
					LabelValue("SSID", p.ssid ?: "недоступен без разрешения")
					LabelValue("IP телефона", p.phoneIp ?: "—")
					LabelValue("Шлюз", p.gateway ?: "—")
					if (p.dns.isNotEmpty()) {
						LabelValue("DNS", p.dns.joinToString(", "))
					}
					LabelValue(
						"Сигнал",
						p.signal?.let { "$it dBm · ${signalLabel(it)}" } ?: "—"
					)
					LabelValue(
						"Канал",
						p.frequency?.let { freq ->
							channelOf(freq)?.let { "$it · $freq МГц" } ?: "$freq МГц"
						} ?: "—"
					)
					LabelValue("Линк", p.linkMbps?.let { "$it Мбит/с" } ?: "—")
				}
			}

			KokaCard {
				Row(verticalAlignment = Alignment.CenterVertically) {
					Icon(
						Icons.Outlined.Speed,
						contentDescription = null,
						tint = MaterialTheme.colorScheme.tertiary,
						modifier = Modifier.size(20.dp)
					)
					Spacer(Modifier.width(8.dp))
					SectionTitle("Задержка (TCP)", modifier = Modifier.weight(1f))
					if (pingRunning) {
						CircularProgressIndicator(
							modifier = Modifier.size(18.dp),
							strokeWidth = 2.dp
						)
					}
				}
				Spacer(Modifier.height(8.dp))
				if (pings.isEmpty() && pingRunning) {
					Text(
						"Проверяю роутер и интернет…",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
				pings.forEach { result ->
					Row(
						modifier = Modifier
							.fillMaxWidth()
							.padding(vertical = 4.dp),
						verticalAlignment = Alignment.CenterVertically
					) {
						Column(modifier = Modifier.weight(1f)) {
							Text(result.title, style = MaterialTheme.typography.bodyMedium)
							Text(
								result.target,
								style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
								color = MaterialTheme.colorScheme.onSurfaceVariant
							)
						}
						Text(
							result.minMs?.let { min ->
								val avg = result.avgMs ?: min
								if (avg > min) "$min мс · ср. $avg мс" else "$min мс"
							} ?: "нет ответа",
							style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
							color = if (result.online) MaterialTheme.colorScheme.onSurface
							else MaterialTheme.colorScheme.error
						)
					}
				}
				Spacer(Modifier.height(6.dp))
				OutlinedButton(
					onClick = { pingRound++ },
					enabled = !pingRunning
				) {
					Icon(Icons.Outlined.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
					Spacer(Modifier.width(8.dp))
					Text("Проверить снова")
				}
			}

			KokaCard {
				Row(verticalAlignment = Alignment.CenterVertically) {
					SectionTitle("WAN роутера", modifier = Modifier.weight(1f))
					dashboard?.let { StatusPill(online = it.wanUp) }
				}
				Spacer(Modifier.height(6.dp))
				if (dashboard == null) {
					Text(
						"Нет данных: откройте дашборд и обновите.",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				} else {
					LabelValue("IP", dashboard.wanIp ?: "—")
					LabelValue("Протокол", dashboard.wanProto ?: "—")
					LabelValue("Устройство", dashboard.wanDevice ?: "—")
					LabelValue("Шлюз", dashboard.gateway ?: "—")
					if (dashboard.dns.isNotEmpty()) {
						LabelValue("DNS", dashboard.dns.joinToString(", "))
					}
					LabelValue("OpenWrt", dashboard.openWrtRelease ?: "—")
					LabelValue("Ядро", dashboard.kernel ?: "—")
				}
			}

			Text(
				"Задержка измеряется TCP-подключением с телефона, а не ICMP с роутера. " +
					"SSID может быть скрыт системой без разрешения на геолокацию.",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
	}
}

private fun ping(title: String, host: String, port: Int, attempts: Int = 3): PingResult {
	val samples = ArrayList<Long>(attempts)
	repeat(attempts) {
		runCatching {
			val started = System.nanoTime()
			Socket().use { socket ->
				socket.connect(InetSocketAddress(host, port), 2500)
			}
			samples.add((System.nanoTime() - started) / 1_000_000)
		}
	}
	return PingResult(
		title = title,
		target = "$host:$port",
		minMs = samples.minOrNull(),
		avgMs = samples.takeIf { it.isNotEmpty() }?.average()?.toLong()
	)
}

@Suppress("DEPRECATION")
private fun readPhoneNetwork(context: Context): PhoneNetwork {
	val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
	val network = cm?.activeNetwork
	val caps = network?.let { cm.getNetworkCapabilities(it) }
	val link = network?.let { cm.getLinkProperties(it) }
	val onWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

	val phoneIp = link?.linkAddresses
		?.firstOrNull { it.address is Inet4Address && !it.address.isLoopbackAddress }
		?.address?.hostAddress
	val gateway = link?.routes
		?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
		?.gateway?.hostAddress
	val dns = link?.dnsServers.orEmpty().mapNotNull { it.hostAddress }

	val wifiManager = context.applicationContext
		.getSystemService(Context.WIFI_SERVICE) as? WifiManager
	val info = runCatching { wifiManager?.connectionInfo }.getOrNull()
	val ssid = info?.ssid
		?.removeSurrounding("\"")
		?.takeIf { it.isNotBlank() && !it.contains("unknown", ignoreCase = true) }

	return PhoneNetwork(
		wifi = onWifi,
		ssid = ssid,
		phoneIp = phoneIp,
		gateway = gateway,
		dns = dns,
		signal = info?.rssi?.takeIf { onWifi && it != 0 },
		frequency = info?.frequency?.takeIf { onWifi && it > 0 },
		linkMbps = info?.linkSpeed?.takeIf { onWifi && it > 0 }
	)
}

private fun signalLabel(dbm: Int): String = when {
	dbm >= -50 -> "отличный"
	dbm >= -60 -> "хороший"
	dbm >= -70 -> "средний"
	else -> "слабый"
}

private fun channelOf(frequency: Int): String? = when {
	frequency in 2412..2472 -> "канал ${(frequency - 2407) / 5}"
	frequency in 5180..5825 -> "канал ${(frequency - 5000) / 5}"
	else -> null
}
