package io.github.moseszz007.kokaremote.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moseszz007.kokaremote.data.Dashboard
import io.github.moseszz007.kokaremote.data.UiState
import io.github.moseszz007.kokaremote.ui.components.ConfirmDialog
import io.github.moseszz007.kokaremote.ui.components.ErrorState
import io.github.moseszz007.kokaremote.ui.components.KokaCard
import io.github.moseszz007.kokaremote.ui.components.LabelValue
import io.github.moseszz007.kokaremote.ui.components.LoadingState
import io.github.moseszz007.kokaremote.ui.components.SectionTitle
import io.github.moseszz007.kokaremote.ui.components.StatusPill
import io.github.moseszz007.kokaremote.ui.components.formatUptime
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(vm: MainViewModel, onOpenWeb: () -> Unit, onLogin: () -> Unit) {
	val state by vm.dashboard.collectAsStateWithLifecycle()
	var confirmReboot by remember { mutableStateOf(false) }
	var confirmUpdate by remember { mutableStateOf(false) }

	val backupLauncher = rememberLauncherForActivityResult(
		ActivityResultContracts.CreateDocument("application/gzip")
	) { uri ->
		if (uri != null) vm.backup(uri)
	}

	when (val s = state) {
		UiState.Idle, UiState.Loading -> LoadingState()

		is UiState.Error -> Column(
			modifier = Modifier
				.fillMaxSize()
				.padding(16.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.Center
		) {
			ErrorState(s.message, onRetry = { vm.refreshDashboard() })
			if (vm.needsLogin()) {
				Button(onClick = onLogin) { Text("Войти заново") }
			}
		}

		is UiState.Data -> DashboardContent(
			data = s.value,
			onReboot = { confirmReboot = true },
			onBackup = { backupLauncher.launch("koka-backup.tar.gz") },
			onUpdate = { confirmUpdate = true },
			onOpenWeb = onOpenWeb
		)
	}

	if (confirmReboot) {
		ConfirmDialog(
			title = "Перезагрузить роутер?",
			text = "Соединение прервётся на 40–90 секунд. Интернет и Wi-Fi отключатся.",
			confirmLabel = "Перезагрузить",
			danger = true,
			onConfirm = { vm.reboot() },
			onDismiss = { confirmReboot = false }
		)
	}

	if (confirmUpdate) {
		ConfirmDialog(
			title = "Обновить списки и правила?",
			text = "Будет выполнена команда обновления на роутере. Это может занять до минуты.",
			confirmLabel = "Обновить",
			onConfirm = { vm.updateLists() },
			onDismiss = { confirmUpdate = false }
		)
	}
}

@Composable
private fun DashboardContent(
	data: Dashboard,
	onReboot: () -> Unit,
	onBackup: () -> Unit,
	onUpdate: () -> Unit,
	onOpenWeb: () -> Unit
) {
	Column(
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(16.dp),
		verticalArrangement = Arrangement.spacedBy(12.dp)
	) {
		KokaCard {
			Row(verticalAlignment = Alignment.CenterVertically) {
				Column(modifier = Modifier.weight(1f)) {
					Text(
						text = data.hostname,
						style = MaterialTheme.typography.headlineSmall
					)
					Text(
						text = data.model ?: "OpenWrt",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
				StatusPill(online = data.wanUp)
			}
			Spacer(Modifier.height(10.dp))
			LabelValue("Аптайм", formatUptime(data.uptime))
			LabelValue("Обновлено", SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(data.updatedAt)))
		}

		KokaCard {
			SectionTitle("Интернет")
			Spacer(Modifier.height(8.dp))
			Row(verticalAlignment = Alignment.CenterVertically) {
				Text("WAN", style = MaterialTheme.typography.titleMedium)
				Spacer(Modifier.width(8.dp))
				StatusPill(online = data.wanUp)
			}
			Spacer(Modifier.height(6.dp))
			LabelValue("IP-адрес", data.wanIp ?: "—")
			LabelValue("Протокол", data.wanProto ?: "—")
			LabelValue("Устройство", data.wanDevice ?: "—")
		}

		KokaCard {
			Row(verticalAlignment = Alignment.CenterVertically) {
				Text("Локальная сеть", style = MaterialTheme.typography.titleMedium)
				Spacer(Modifier.width(8.dp))
				StatusPill(online = !data.lanIp.isNullOrBlank(), textOn = "есть", textOff = "нет")
			}
			Spacer(Modifier.height(6.dp))
			LabelValue("LAN IP", data.lanIp ?: "—")
		}

		KokaCard {
			SectionTitle("Ресурсы")
			Spacer(Modifier.height(10.dp))
			Text("CPU load", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			Text(
				text = "%.2f".format(Locale.US, data.cpuLoad),
				style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace)
			)
			Spacer(Modifier.height(10.dp))
			Text("Память", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			LinearProgressIndicator(
				progress = { data.memUsedRatio },
				modifier = Modifier
					.fillMaxWidth()
					.padding(vertical = 4.dp)
			)
			LabelValue(
				"Использовано",
				"${data.memUsed / 1024 / 1024} МБ из ${data.memTotal / 1024 / 1024} МБ"
			)
			Spacer(Modifier.height(8.dp))
			LabelValue("Температура", data.temperature?.let { "%.1f °C".format(Locale.US, it) } ?: "—")
			LabelValue("Клиенты", data.clients?.toString() ?: "—")
		}

		KokaCard {
			SectionTitle("Быстрые действия")
			Spacer(Modifier.height(10.dp))
			Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
				OutlinedButton(onClick = onOpenWeb, modifier = Modifier.fillMaxWidth()) {
					Icon(Icons.Outlined.Language, contentDescription = null)
					Spacer(Modifier.width(8.dp))
					Text("Все настройки LuCI")
				}
				OutlinedButton(onClick = onBackup, modifier = Modifier.fillMaxWidth()) {
					Icon(Icons.Outlined.CloudDownload, contentDescription = null)
					Spacer(Modifier.width(8.dp))
					Text("Скачать бэкап")
				}
				OutlinedButton(onClick = onUpdate, modifier = Modifier.fillMaxWidth()) {
					Icon(Icons.Outlined.Sync, contentDescription = null)
					Spacer(Modifier.width(8.dp))
					Text("Обновить списки и правила")
				}
				Button(onClick = onReboot, modifier = Modifier.fillMaxWidth()) {
					Icon(Icons.Outlined.PowerSettingsNew, contentDescription = null)
					Spacer(Modifier.width(8.dp))
					Text("Перезагрузить роутер")
				}
			}
		}
	}
}
