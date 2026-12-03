package io.github.moseszz007.kokaremote.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import io.github.moseszz007.kokaremote.data.ZapretSteerState
import io.github.moseszz007.kokaremote.ui.components.ConfirmDialog
import io.github.moseszz007.kokaremote.ui.components.KokaCard
import io.github.moseszz007.kokaremote.ui.components.LabelValue
import io.github.moseszz007.kokaremote.ui.components.LoadingState
import io.github.moseszz007.kokaremote.ui.components.SectionTitle
import io.github.moseszz007.kokaremote.ui.components.StatusPill

private data class SteerConfirm(
	val title: String,
	val text: String,
	val danger: Boolean,
	val action: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZapretSteerScreen(vm: MainViewModel, onBack: () -> Unit) {
	val state by vm.zapretSteer.collectAsStateWithLifecycle()
	val busy by vm.zapretSteerBusy.collectAsStateWithLifecycle()
	var confirm by remember { mutableStateOf<SteerConfirm?>(null) }

	LaunchedEffect(Unit) {
		if (vm.zapretSteer.value == null) vm.refreshZapretSteer()
	}

	Scaffold(
		topBar = {
			TopAppBar(
				title = { Text("Steer") },
				navigationIcon = {
					IconButton(onClick = onBack) {
						Icon(Icons.Outlined.ArrowBack, contentDescription = "Назад")
					}
				},
				actions = {
					if (busy) {
						CircularProgressIndicator(
							modifier = Modifier.size(20.dp),
							strokeWidth = 2.dp
						)
					}
					IconButton(onClick = { vm.refreshZapretSteer() }, enabled = !busy) {
						Icon(Icons.Outlined.Refresh, contentDescription = "Обновить")
					}
				}
			)
		}
	) { padding ->
		val s = state
		if (s == null) {
			LoadingState(Modifier.padding(padding))
		} else {
			LazyColumn(
				modifier = Modifier
					.padding(padding)
					.fillMaxSize(),
				contentPadding = PaddingValues(16.dp),
				verticalArrangement = Arrangement.spacedBy(12.dp)
			) {
				item {
					SteerMainCard(
						state = s,
						busy = busy,
						onInstall = {
							confirm = SteerConfirm(
								title = "Установить Steer?",
								text = "Будет установлено ядро steer. Это займёт пару минут.",
								danger = false,
								action = { vm.steerInstall() }
							)
						},
						onStart = { vm.steerStart() },
						onStop = {
							confirm = SteerConfirm(
								title = "Выключить Steer?",
								text = "Туннели и правила будут остановлены.",
								danger = true,
								action = { vm.steerStop() }
							)
						},
						onRestart = {
							confirm = SteerConfirm(
								title = "Перезапустить Steer?",
								text = "Туннели и правила будут перезапущены, связь может кратко прерваться.",
								danger = false,
								action = { vm.steerRestart() }
							)
						},
						onRemove = {
							confirm = SteerConfirm(
								title = "Удалить Steer?",
								text = "Туннели WARP, списки и выбор сервисов панели удалятся.",
								danger = true,
								action = { vm.steerRemove() }
							)
						}
					)
				}

				item {
					SteerWarpCard(
						state = s,
						busy = busy,
						onSetup = {
							confirm = SteerConfirm(
								title = "Подключить WARP?",
								text = "Поиск и настройка туннелей займут 5–10 минут.",
								danger = false,
								action = { vm.steerWarpSetup() }
							)
						},
						onRestart = { vm.steerWarpRestart() },
						onEndpoint = {
							confirm = SteerConfirm(
								title = "Сменить точки входа WARP?",
								text = "Проверка точек входа займёт 5–10 минут. Туннели могут переподключаться.",
								danger = false,
								action = { vm.steerWarpEndpoint() }
							)
						},
						onRecreate = {
							confirm = SteerConfirm(
								title = "Создать новые ключи WARP?",
								text = "Туннели переподключатся с новыми ключами Cloudflare.",
								danger = true,
								action = { vm.steerWarpRecreate() }
							)
						}
					)
				}

				item {
					SteerSettingsCard(
						state = s,
						busy = busy,
						onFail = { vm.setSteerOnFail(it) },
						onDns = { vm.setSteerDnsMode(it) },
						onRealIp = { vm.setSteerRealIp(it) },
						onTorrent = { vm.setSteerTorrent(it) },
						onQuic = { vm.setSteerQuic(it) },
						onNopq = { vm.setSteerNopq(it) }
					)
				}

				item {
					Text(
						"Секции, выбор сервисов и устройств, подписки VPN и диагностика " +
							"пока остаются в LuCI.",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
			}
		}
	}

	confirm?.let { pending ->
		ConfirmDialog(
			title = pending.title,
			text = pending.text,
			confirmLabel = "Выполнить",
			danger = pending.danger,
			onConfirm = { pending.action() },
			onDismiss = { confirm = null }
		)
	}
}

@Composable
private fun SteerMainCard(
	state: ZapretSteerState,
	busy: Boolean,
	onInstall: () -> Unit,
	onStart: () -> Unit,
	onStop: () -> Unit,
	onRestart: () -> Unit,
	onRemove: () -> Unit
) {
	KokaCard {
		Row(verticalAlignment = Alignment.CenterVertically) {
			SectionTitle("Steer", modifier = Modifier.weight(1f))
			StatusPill(
				online = state.running,
				textOn = "работает",
				textOff = if (state.installed) "остановлен" else "не установлен"
			)
		}
		Spacer(Modifier.size(6.dp))
		LabelValue("Версия", state.version ?: "—")
		if (!state.latest.isNullOrBlank() && state.latest != state.version) {
			LabelValue("Доступна", state.latest)
		}
		LabelValue("Каналов", state.channels.toString())
		state.exit?.let { LabelValue("Выход", it) }

		Spacer(Modifier.size(8.dp))
		if (!state.installed) {
			OutlinedButton(onClick = onInstall, enabled = !busy) { Text("Установить") }
		} else {
			Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
				if (state.stopped || !state.running) {
					TextButton(onClick = onStart, enabled = !busy) { Text("Включить") }
				} else {
					TextButton(onClick = onStop, enabled = !busy) { Text("Выключить") }
				}
				TextButton(onClick = onRestart, enabled = !busy) { Text("Перезапустить") }
				TextButton(onClick = onRemove, enabled = !busy) { Text("Удалить") }
			}
		}
	}
}

@Composable
private fun SteerWarpCard(
	state: ZapretSteerState,
	busy: Boolean,
	onSetup: () -> Unit,
	onRestart: () -> Unit,
	onEndpoint: () -> Unit,
	onRecreate: () -> Unit
) {
	KokaCard {
		Row(verticalAlignment = Alignment.CenterVertically) {
			SectionTitle("WARP", modifier = Modifier.weight(1f))
			StatusPill(
				online = state.warpUp,
				textOn = "подключён",
				textOff = if (state.warpOn) "не поднят" else "выключен"
			)
		}
		Spacer(Modifier.size(6.dp))
		LabelValue("Режим", state.warpMode ?: "—")
		if (state.warpHost != null) {
			LabelValue("Точка входа", "${state.warpHost}:${state.warpPort ?: "—"}")
		}
		state.warpColo?.let { LabelValue("Colo", it) }
		state.warpActive?.let { LabelValue("Активный", it) }

		Spacer(Modifier.size(8.dp))
		Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
			if (!state.warpOn) {
				TextButton(onClick = onSetup, enabled = !busy) { Text("Подключить WARP") }
			} else {
				TextButton(onClick = onRestart, enabled = !busy) { Text("Перезапустить") }
				TextButton(onClick = onEndpoint, enabled = !busy) { Text("Точки входа") }
				TextButton(onClick = onRecreate, enabled = !busy) { Text("Новые ключи") }
			}
		}
	}
}

@Composable
private fun SteerSettingsCard(
	state: ZapretSteerState,
	busy: Boolean,
	onFail: (String) -> Unit,
	onDns: (String) -> Unit,
	onRealIp: (Boolean) -> Unit,
	onTorrent: (String) -> Unit,
	onQuic: (String) -> Unit,
	onNopq: (String) -> Unit
) {
	KokaCard {
		SectionTitle("Настройки")
		Spacer(Modifier.size(6.dp))
		SteerChoice(
			title = "Если туннель упал",
			options = listOf("direct" to "Напрямую", "drop" to "Остановить"),
			current = state.onFail,
			busy = busy,
			onPick = onFail
		)
		SteerChoice(
			title = "DNS сервисов",
			options = listOf("tun" to "Через туннель", "router" to "Через роутер"),
			current = state.dnsMode,
			busy = busy,
			onPick = onDns
		)
		SteerChoice(
			title = "Точно по IP",
			options = listOf("on" to "Включено", "off" to "Выключено"),
			current = state.realIp,
			busy = busy,
			onPick = { onRealIp(it == "on") }
		)
		SteerChoice(
			title = "Торренты",
			options = listOf(
				"allow" to "Как весь трафик",
				"direct" to "Напрямую",
				"block" to "Не пускать"
			),
			current = state.torrent,
			busy = busy,
			onPick = onTorrent
		)
		SteerChoice(
			title = "QUIC в туннелях",
			options = listOf("allow" to "Разрешить", "block" to "Запретить"),
			current = state.quic,
			busy = busy,
			onPick = onQuic
		)
		SteerChoice(
			title = "ClientHello",
			options = listOf("auto" to "Авто", "on" to "Короткий", "off" to "Обычный"),
			current = state.nopqMode,
			busy = busy,
			onPick = onNopq
		)
	}
}

@Composable
private fun SteerChoice(
	title: String,
	options: List<Pair<String, String>>,
	current: String?,
	busy: Boolean,
	onPick: (String) -> Unit
) {
	Column(modifier = Modifier.padding(vertical = 4.dp)) {
		Text(
			title,
			style = MaterialTheme.typography.bodyMedium
		)
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.horizontalScroll(rememberScrollState()),
			horizontalArrangement = Arrangement.spacedBy(8.dp)
		) {
			options.forEach { (value, label) ->
				FilterChip(
					selected = current == value,
					onClick = { if (!busy) onPick(value) },
					label = { Text(label) }
				)
			}
		}
	}
}
