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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moseszz007.kokaremote.data.ZapretExclusion
import io.github.moseszz007.kokaremote.data.ZapretProfilesState
import io.github.moseszz007.kokaremote.data.ZapretStatus
import io.github.moseszz007.kokaremote.data.ZapretStrategy
import io.github.moseszz007.kokaremote.ui.components.ConfirmDialog
import io.github.moseszz007.kokaremote.ui.components.KokaCard
import io.github.moseszz007.kokaremote.ui.components.KokaSwitch
import io.github.moseszz007.kokaremote.ui.components.LoadingState
import io.github.moseszz007.kokaremote.ui.components.SectionTitle

private data class PendingApply(
	val title: String,
	val text: String,
	val action: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZapretProfilesScreen(vm: MainViewModel, onBack: () -> Unit) {
	val state by vm.zapretProfiles.collectAsStateWithLifecycle()
	val busy by vm.zapretProfilesBusy.collectAsStateWithLifecycle()
	val zapret by vm.zapret.collectAsStateWithLifecycle()
	var confirm by remember { mutableStateOf<PendingApply?>(null) }

	LaunchedEffect(Unit) {
		if (vm.zapretProfiles.value == null) vm.refreshZapretProfiles()
	}

	Scaffold(
		topBar = {
			TopAppBar(
				title = { Text("Профили Zapret") },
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
					IconButton(onClick = { vm.refreshZapretProfiles() }, enabled = !busy) {
						Icon(Icons.Outlined.Refresh, contentDescription = "Обновить")
					}
				}
			)
		}
	) { padding ->
		val data = state
		if (data == null) {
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
					Text(
						"Дополнительные профили Zapret. Применение перезапускает Zapret — " +
							"соединения могут кратко прерваться.",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}

				item {
					FlowsealCard(
						items = data.flowseal,
						current = zapret?.flowseal,
						busy = busy,
						onLoad = { vm.refreshZapretProfiles() },
						onApply = { name ->
							confirm = PendingApply(
								title = "Применить Flowseal: $name?",
								text = "Текущая стратегия будет заменена. Zapret перезапустится.",
								action = { vm.setFlowsealStrategy(name) }
							)
						}
					)
				}

				item {
					YoutubeCard(
						items = data.youtube,
						quic = zapret?.youtubeQuic == true,
						busy = busy,
						onApply = { name ->
							confirm = PendingApply(
								title = "Применить YouTube: $name?",
								text = "Будет выбрана отдельная стратегия для YouTube. Zapret перезапустится.",
								action = { vm.setYoutubeStrategy(name) }
							)
						},
						onQuic = { vm.setYoutubeQuic(it) }
					)
				}

				item {
					DiscordCard(
						data = data,
						busy = busy,
						onApply = { num ->
							confirm = PendingApply(
								title = "Применить Discord: Dv$num?",
								text = "Будет выбрана стратегия для голосовых серверов Discord. Zapret перезапустится.",
								action = { vm.setDiscordProfile(num) }
							)
						}
					)
				}

				item {
					GameCard(
						data = data,
						busy = busy,
						onApply = { choice ->
							confirm = PendingApply(
								title = if (choice == "off") "Выключить игровую стратегию?"
								else "Применить игры: Gv$choice?",
								text = "Игровой профиль меняет обработку игрового трафика. Zapret перезапустится.",
								action = { vm.setGameProfile(choice) }
							)
						},
						onXtreme = { vm.toggleGameXtreme() }
					)
				}

				item {
					ExclusionsCard(
						devices = data.exclusions,
						busy = busy,
						onSave = { ips -> vm.setExclusions(ips) }
					)
				}

				item {
					Text(
						"Списки доменов, DoH, Telegram-прокси, обновления и бэкапы — " +
							"следующие партии переноса, пока они остаются в LuCI.",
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
			confirmLabel = "Применить",
			onConfirm = { pending.action() },
			onDismiss = { confirm = null }
		)
	}
}

@Composable
private fun FlowsealCard(
	items: List<ZapretStrategy>,
	current: String?,
	busy: Boolean,
	onLoad: () -> Unit,
	onApply: (String) -> Unit
) {
	KokaCard {
		SectionTitle("Flowseal")
		Spacer(Modifier.size(4.dp))
		Text(
			"Список стратегий Flowseal (${items.size}). Выберите подходящую.",
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
		if (items.isEmpty()) {
			Spacer(Modifier.size(6.dp))
			OutlinedButton(onClick = onLoad, enabled = !busy) { Text("Загрузить список") }
		} else {
			Spacer(Modifier.size(6.dp))
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.horizontalScroll(rememberScrollState()),
				horizontalArrangement = Arrangement.spacedBy(8.dp)
			) {
				items.forEach { item ->
					FilterChip(
						selected = current == item.id,
						onClick = { if (!busy) onApply(item.id) },
						label = { Text(item.label) }
					)
				}
			}
		}
	}
}

@Composable
private fun YoutubeCard(
	items: List<ZapretStrategy>,
	quic: Boolean,
	busy: Boolean,
	onApply: (String) -> Unit,
	onQuic: (Boolean) -> Unit
) {
	KokaCard {
		SectionTitle("YouTube")
		Spacer(Modifier.size(4.dp))
		Text(
			"Отдельная стратегия для YouTube (${items.size} вариантов).",
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
		if (items.isNotEmpty()) {
			Spacer(Modifier.size(6.dp))
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.horizontalScroll(rememberScrollState()),
				horizontalArrangement = Arrangement.spacedBy(8.dp)
			) {
				items.forEach { item ->
					FilterChip(
						selected = false,
						onClick = { if (!busy) onApply(item.id) },
						label = { Text(item.label) }
					)
				}
			}
		}
		Spacer(Modifier.size(6.dp))
		Row(verticalAlignment = Alignment.CenterVertically) {
			Column(modifier = Modifier.weight(1f)) {
				Text("QUIC для YouTube", style = MaterialTheme.typography.bodyMedium)
				Text(
					"Обрабатывать QUIC-трафик YouTube стратегией Zapret.",
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
			KokaSwitch(
				checked = quic,
				onCheckedChange = if (busy) null else onQuic
			)
		}
	}
}

@Composable
private fun DiscordCard(
	data: ZapretProfilesState,
	busy: Boolean,
	onApply: (String) -> Unit
) {
	val available = data.discord.available
	KokaCard {
		SectionTitle("Discord")
		Spacer(Modifier.size(4.dp))
		Text(
			if (data.discord.active) "Текущая: ${data.discord.current ?: "—"}"
			else "Стратегия Discord не активна",
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
		if (available.isNotEmpty()) {
			Spacer(Modifier.size(6.dp))
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.horizontalScroll(rememberScrollState()),
				horizontalArrangement = Arrangement.spacedBy(8.dp)
			) {
				available.forEach { id ->
					val num = id.removePrefix("Dv")
					FilterChip(
						selected = data.discord.current == id,
						onClick = { if (!busy) onApply(num) },
						label = { Text(id) }
					)
				}
			}
		}
		data.discord.fake?.let {
			Text(
				"Fake: $it",
				style = MaterialTheme.typography.labelSmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
	}
}

@Composable
private fun GameCard(
	data: ZapretProfilesState,
	busy: Boolean,
	onApply: (String) -> Unit,
	onXtreme: () -> Unit
) {
	val game = data.game
	KokaCard {
		SectionTitle("Игры")
		Spacer(Modifier.size(4.dp))
		Text(
			if (game.active) "Текущая: ${game.current ?: "—"}" else "Игровая стратегия выключена",
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
		Spacer(Modifier.size(6.dp))
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.horizontalScroll(rememberScrollState()),
			horizontalArrangement = Arrangement.spacedBy(8.dp)
		) {
			FilterChip(
				selected = !game.active,
				onClick = { if (!busy) onApply("off") },
				label = { Text("Выкл") }
			)
			(1..4).forEach { n ->
				FilterChip(
					selected = game.active && game.current == "Gv$n",
					onClick = { if (!busy) onApply(n.toString()) },
					label = { Text("Gv$n") }
				)
			}
		}
		Spacer(Modifier.size(6.dp))
		Row(verticalAlignment = Alignment.CenterVertically) {
			Column(modifier = Modifier.weight(1f)) {
				Text("Xtreme", style = MaterialTheme.typography.bodyMedium)
				Text(
					"Усиленный игровой режим.",
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
			KokaSwitch(
				checked = game.xtreme,
				onCheckedChange = if (busy) null else { _: Boolean -> onXtreme() }
			)
		}
		game.fake?.let {
			Text(
				"Fake: $it",
				style = MaterialTheme.typography.labelSmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
	}
}

@Composable
private fun ExclusionsCard(
	devices: List<ZapretExclusion>,
	busy: Boolean,
	onSave: (List<String>) -> Unit
) {
	var selected by remember(devices) {
		mutableStateOf(devices.filter { it.excluded }.map { it.ip }.toSet())
	}

	KokaCard {
		SectionTitle("Исключения устройств")
		Spacer(Modifier.size(4.dp))
		Text(
			"Отмеченные устройства полностью обходят Zapret.",
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
		Spacer(Modifier.size(4.dp))
		if (devices.isEmpty()) {
			Text(
				"Роутер не вернул список устройств.",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		} else {
			devices.forEach { device ->
				Row(
					modifier = Modifier.fillMaxWidth(),
					verticalAlignment = Alignment.CenterVertically
				) {
					Checkbox(
						checked = device.ip in selected,
						onCheckedChange = { checked ->
							selected = if (checked) selected + device.ip else selected - device.ip
						},
						enabled = !busy
					)
					Column(modifier = Modifier.weight(1f)) {
						Text(device.name, style = MaterialTheme.typography.bodyMedium)
						Text(
							device.ip,
							style = MaterialTheme.typography.labelSmall,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
					}
				}
			}
			Spacer(Modifier.size(6.dp))
			OutlinedButton(
				onClick = { onSave(selected.toList()) },
				enabled = !busy
			) {
				Text("Сохранить (${selected.size})")
			}
		}
	}
}
