package io.github.moseszz007.kokaremote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moseszz007.kokaremote.data.IfaceInfo
import io.github.moseszz007.kokaremote.data.RadioInfo
import io.github.moseszz007.kokaremote.data.ServiceInfo
import io.github.moseszz007.kokaremote.data.UiState
import io.github.moseszz007.kokaremote.data.ZapretStatus
import io.github.moseszz007.kokaremote.ui.components.ConfirmDialog
import io.github.moseszz007.kokaremote.ui.components.EmptyState
import io.github.moseszz007.kokaremote.ui.components.ErrorState
import io.github.moseszz007.kokaremote.ui.components.KokaCard
import io.github.moseszz007.kokaremote.ui.components.KokaSwitch
import io.github.moseszz007.kokaremote.ui.components.LabelValue
import io.github.moseszz007.kokaremote.ui.components.LoadingState
import io.github.moseszz007.kokaremote.ui.components.SectionTitle
import io.github.moseszz007.kokaremote.ui.components.StatusPill
import io.github.moseszz007.kokaremote.ui.components.formatBytes
import io.github.moseszz007.kokaremote.ui.components.formatUptime

@Composable
fun InterfacesScreen(vm: MainViewModel) {
	val state by vm.interfaces.collectAsStateWithLifecycle()
	var restart by remember { mutableStateOf<IfaceInfo?>(null) }
	var toggle by remember { mutableStateOf<IfaceInfo?>(null) }

	when (val s = state) {
		UiState.Idle, UiState.Loading -> LoadingState()
		is UiState.Error -> ErrorState(s.message, onRetry = { vm.refreshInterfaces() })
		is UiState.Data -> {
			if (s.value.isEmpty()) {
				EmptyState("Интерфейсы не найдены", "Роутер не вернул список network.interface")
			} else {
				LazyColumn(
					modifier = Modifier.fillMaxSize(),
					contentPadding = PaddingValues(16.dp),
					verticalArrangement = Arrangement.spacedBy(12.dp)
				) {
					items(s.value, key = { it.name }) { iface ->
						InterfaceCard(
							iface = iface,
							onRestart = { restart = iface },
							onToggle = { toggle = iface }
						)
					}
				}
			}
		}
	}

	restart?.let { iface ->
		ConfirmDialog(
			title = "Перезапустить ${iface.name}?",
			text = "Интерфейс кратковременно отключится. Если через него идёт ваш доступ к роутеру, связь прервётся.",
			confirmLabel = "Перезапустить",
			danger = true,
			onConfirm = { vm.restartInterface(iface.name) },
			onDismiss = { restart = null }
		)
	}

	toggle?.let { iface ->
		ConfirmDialog(
			title = if (iface.up) "Выключить ${iface.name}?" else "Включить ${iface.name}?",
			text = if (iface.up) {
				"Интерфейс будет выключен. Если через него идёт ваш доступ к роутеру, связь прервётся."
			} else {
				"Интерфейс будет включён на роутере."
			},
			confirmLabel = if (iface.up) "Выключить" else "Включить",
			danger = iface.up,
			onConfirm = { vm.setInterface(iface.name, !iface.up) },
			onDismiss = { toggle = null }
		)
	}
}

@Composable
private fun InterfaceCard(iface: IfaceInfo, onRestart: () -> Unit, onToggle: () -> Unit) {
	KokaCard {
		Row(verticalAlignment = Alignment.CenterVertically) {
			Icon(
				Icons.Outlined.Lan,
				contentDescription = null,
				tint = MaterialTheme.colorScheme.primary
			)
			Spacer(Modifier.width(10.dp))
			Column(modifier = Modifier.weight(1f)) {
				Text(iface.name, style = MaterialTheme.typography.titleMedium)
				Text(
					iface.proto ?: "интерфейс",
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
			StatusPill(online = iface.up, textOn = "поднят", textOff = "опущен")
		}

		Spacer(Modifier.height(8.dp))
		LabelValue("IPv4", iface.ipv4 ?: "—")
		LabelValue("Устройство", iface.device ?: "—")
		LabelValue("RX", formatBytes(iface.rxBytes))
		LabelValue("TX", formatBytes(iface.txBytes))
		LabelValue("Аптайм", formatUptime(iface.uptime))

		Spacer(Modifier.height(10.dp))
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			OutlinedButton(onClick = onRestart) { Text("Перезапустить") }
			TextButton(onClick = onToggle) {
				Text(if (iface.up) "Выключить" else "Включить")
			}
		}
	}
}

@Composable
fun WifiScreen(vm: MainViewModel) {
	val state by vm.radios.collectAsStateWithLifecycle()
	var edit by remember { mutableStateOf<RadioInfo?>(null) }

	when (val s = state) {
		UiState.Idle, UiState.Loading -> LoadingState()
		is UiState.Error -> ErrorState(s.message, onRetry = { vm.refreshRadios() })
		is UiState.Data -> {
			if (s.value.isEmpty()) {
				EmptyState("Wi-Fi не найден", "На этом роутере нет беспроводных интерфейсов или iwinfo недоступен")
			} else {
				LazyColumn(
					modifier = Modifier.fillMaxSize(),
					contentPadding = PaddingValues(16.dp),
					verticalArrangement = Arrangement.spacedBy(12.dp)
				) {
					items(s.value, key = { it.device }) { radio ->
						RadioCard(
							radio = radio,
							onEdit = { edit = radio },
							onGuest = { enabled ->
								radio.guestSectionId?.let { vm.setGuest(it, enabled) }
							}
						)
					}
				}
			}
		}
	}

	edit?.let { radio ->
		WifiEditDialog(
			radio = radio,
			onSave = { ssid, password ->
				radio.sectionId?.let { vm.setWifi(it, ssid, password) }
			},
			onDismiss = { edit = null }
		)
	}
}

@Composable
private fun RadioCard(radio: RadioInfo, onEdit: () -> Unit, onGuest: (Boolean) -> Unit) {
	KokaCard {
		Row(verticalAlignment = Alignment.CenterVertically) {
			Icon(
				Icons.Outlined.Wifi,
				contentDescription = null,
				tint = MaterialTheme.colorScheme.primary
			)
			Spacer(Modifier.width(10.dp))
			Column(modifier = Modifier.weight(1f)) {
				Text(radio.ssid.ifBlank { "скрытая сеть" }, style = MaterialTheme.typography.titleMedium)
				Text(
					radio.device,
					style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
			StatusPill(online = true, textOn = "активна", textOff = "активна")
		}

		Spacer(Modifier.height(8.dp))
		LabelValue("Канал", radio.channel?.toString() ?: "—")
		LabelValue("Сигнал", radio.signal?.let { "$it dBm" } ?: "—")
		LabelValue("Режим", radio.mode ?: "—")

		Spacer(Modifier.height(10.dp))
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			OutlinedButton(onClick = onEdit, enabled = radio.sectionId != null) {
				Text("Изменить SSID/пароль")
			}
		}

		if (radio.guest && radio.guestSectionId != null) {
			Spacer(Modifier.height(8.dp))
			Row(verticalAlignment = Alignment.CenterVertically) {
				KokaSwitch(
					checked = radio.guestEnabled,
					onCheckedChange = onGuest
				)
				Spacer(Modifier.width(8.dp))
				Text("Гостевая сеть", style = MaterialTheme.typography.bodyMedium)
			}
		}
	}
}

@Composable
private fun WifiEditDialog(
	radio: RadioInfo,
	onSave: (String, String?) -> Unit,
	onDismiss: () -> Unit
) {
	var ssid by remember(radio) { mutableStateOf(radio.ssid) }
	var password by remember(radio) { mutableStateOf("") }

	AlertDialog(
		onDismissRequest = onDismiss,
		title = { Text("Wi-Fi: ${radio.device}") },
		text = {
			Column {
				OutlinedTextField(
					value = ssid,
					onValueChange = { ssid = it },
					label = { Text("SSID") },
					singleLine = true,
					modifier = Modifier.fillMaxWidth()
				)
				Spacer(Modifier.height(8.dp))
				OutlinedTextField(
					value = password,
					onValueChange = { password = it },
					label = { Text("Новый пароль (необязательно)") },
					singleLine = true,
					modifier = Modifier.fillMaxWidth()
				)
				Spacer(Modifier.height(8.dp))
				Text(
					"Если менять только SSID, пароль оставьте пустым. Смена применится через wifi reload.",
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
		},
		confirmButton = {
			Button(onClick = {
				onSave(ssid.trim(), password.ifBlank { null })
				onDismiss()
			}) { Text("Применить") }
		},
		dismissButton = {
			TextButton(onClick = onDismiss) { Text("Отмена") }
		}
	)
}

@Composable
fun ServicesScreen(vm: MainViewModel, onOpenZapret: () -> Unit) {
	val state by vm.services.collectAsStateWithLifecycle()
	val zapret by vm.zapret.collectAsStateWithLifecycle()
	var restart by remember { mutableStateOf<ServiceInfo?>(null) }
	var toggle by remember { mutableStateOf<ServiceInfo?>(null) }
	var query by remember { mutableStateOf("") }

	val critical = remember {
		setOf("dnsmasq", "network", "firewall", "dropbear", "uhttpd")
	}

	LaunchedEffect(Unit) { vm.refreshZapret() }

	when (val s = state) {
		UiState.Idle, UiState.Loading -> LoadingState()
		is UiState.Error -> ErrorState(s.message, onRetry = { vm.refreshServices() })
		is UiState.Data -> {
			if (s.value.isEmpty()) {
				EmptyState("Службы не найдены", "service list вернул пустой список")
			} else {
				val filtered = s.value.filter { it.name.contains(query, ignoreCase = true) }

				LazyColumn(
					modifier = Modifier.fillMaxSize(),
					contentPadding = PaddingValues(16.dp),
					verticalArrangement = Arrangement.spacedBy(10.dp)
				) {
					val z = zapret
					if (z != null && z.installed) {
						item {
							ZapretCard(
								status = z,
								onRestart = {
									vm.serviceAction("zapret", "restart")
									vm.refreshZapret()
								},
								onOpen = onOpenZapret
							)
						}
					}
					item {
						SectionTitle("Службы procd")
					}
					item {
						OutlinedTextField(
							value = query,
							onValueChange = { query = it },
							label = { Text("Поиск службы") },
							singleLine = true,
							modifier = Modifier.fillMaxWidth()
						)
					}
					if (filtered.isEmpty()) {
						item {
							EmptyState("Ничего не найдено", "Измените запрос")
						}
					}
					items(filtered, key = { it.name }) { service ->
						ServiceCard(
							service = service,
							onRestart = { restart = service },
							onStartStop = {
								if (critical.contains(service.name)) {
									toggle = service
								} else {
									vm.serviceAction(service.name, if (service.running) "stop" else "start")
								}
							}
						)
					}
					item {
						Text(
							"Показаны все службы procd. Перезапуск и запуск выполняются через " +
								"/etc/init.d/<имя>. Некоторым командам нужны расширенные ACL.",
							style = MaterialTheme.typography.bodySmall,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
					}
				}
			}
		}
	}

	restart?.let { service ->
		ConfirmDialog(
			title = "Перезапустить ${service.name}?",
			text = if (critical.contains(service.name)) {
				"Это критичная служба. Кратковременный обрыв связи или DNS возможен."
			} else {
				"Служба будет перезапущена на роутере."
			},
			confirmLabel = "Перезапустить",
			danger = critical.contains(service.name),
			onConfirm = { vm.restartService(service.name) },
			onDismiss = { restart = null }
		)
	}

	toggle?.let { service ->
		ConfirmDialog(
			title = if (service.running) "Остановить ${service.name}?" else "Запустить ${service.name}?",
			text = if (service.running) {
				"Критичная служба будет остановлена — связь, DNS или доступ к LuCI могут прерваться."
			} else {
				"Служба будет запущена на роутере."
			},
			confirmLabel = if (service.running) "Остановить" else "Запустить",
			danger = service.running,
			onConfirm = {
				vm.serviceAction(service.name, if (service.running) "stop" else "start")
			},
			onDismiss = { toggle = null }
		)
	}
}

@Composable
private fun ZapretCard(status: ZapretStatus, onRestart: () -> Unit, onOpen: () -> Unit) {
	KokaCard {
		Row(verticalAlignment = Alignment.CenterVertically) {
			SectionTitle("Zapret", modifier = Modifier.weight(1f))
			StatusPill(
				online = status.running,
				textOn = "работает",
				textOff = "остановлен"
			)
		}
		Spacer(Modifier.height(6.dp))
		LabelValue("Версия", status.version ?: "—")
		LabelValue("Стратегия", status.strategy ?: status.flowseal ?: "—")
		LabelValue("Пакеты", status.packageManager ?: "—")
		Spacer(Modifier.height(6.dp))
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			TextButton(onClick = onOpen) { Text("Управление") }
			TextButton(onClick = onRestart) { Text("Перезапустить") }
		}
	}
}

@Composable
private fun ServiceCard(service: ServiceInfo, onRestart: () -> Unit, onStartStop: () -> Unit) {
	KokaCard {
		Row(verticalAlignment = Alignment.CenterVertically) {
			Icon(
				Icons.Outlined.Dns,
				contentDescription = null,
				tint = MaterialTheme.colorScheme.primary
			)
			Spacer(Modifier.width(10.dp))
			Column(modifier = Modifier.weight(1f)) {
				Text(
					service.name,
					style = MaterialTheme.typography.titleMedium
				)
				if (service.instances > 0) {
					Text(
						"${service.instances} экз.",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
			}
			StatusPill(online = service.running, textOn = "работает", textOff = "остановлена")
		}
		Spacer(Modifier.height(8.dp))
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			TextButton(onClick = onRestart) { Text("Перезапустить") }
			TextButton(onClick = onStartStop) {
				Text(if (service.running) "Остановить" else "Запустить")
			}
		}
	}
}
