package io.github.moseszz007.kokaremote.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import io.github.moseszz007.kokaremote.data.ZapretBackupItem
import io.github.moseszz007.kokaremote.data.ZapretMaintenanceState
import io.github.moseszz007.kokaremote.data.ZapretVersionItem
import io.github.moseszz007.kokaremote.ui.components.ConfirmDialog
import io.github.moseszz007.kokaremote.ui.components.KokaCard
import io.github.moseszz007.kokaremote.ui.components.LabelValue
import io.github.moseszz007.kokaremote.ui.components.LoadingState
import io.github.moseszz007.kokaremote.ui.components.SectionTitle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class MaintenanceConfirm(
	val title: String,
	val text: String,
	val danger: Boolean,
	val action: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZapretMaintenanceScreen(vm: MainViewModel, onBack: () -> Unit) {
	val data by vm.zapretMaintenance.collectAsStateWithLifecycle()
	val busy by vm.zapretMaintenanceBusy.collectAsStateWithLifecycle()
	var confirm by remember { mutableStateOf<MaintenanceConfirm?>(null) }

	LaunchedEffect(Unit) {
		if (vm.zapretMaintenance.value == null) vm.refreshZapretMaintenance()
	}

	Scaffold(
		topBar = {
			TopAppBar(
				title = { Text("Обслуживание Zapret") },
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
					IconButton(onClick = { vm.refreshZapretMaintenance() }, enabled = !busy) {
						Icon(Icons.Outlined.Refresh, contentDescription = "Обновить")
					}
				}
			)
		}
	) { padding ->
		val state = data
		if (state == null) {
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
					UpdatesCard(
						state = state,
						busy = busy,
						onRefresh = { vm.refreshVersions() },
						onUpdate = {
							confirm = MaintenanceConfirm(
								title = "Запустить обновление?",
								text = "Zapret Manager обновит компоненты, у которых есть новые версии. " +
									"Это может занять несколько минут и кратко прервать работу сервисов.",
								danger = false,
								action = { vm.runAutoUpdate() }
							)
						}
					)
				}

				item {
					BackupsCard(
						items = state.backups,
						busy = busy,
						onCreate = {
							confirm = MaintenanceConfirm(
								title = "Создать резервную копию?",
								text = "Будет сохранена копия настроек панели и модулей.",
								danger = false,
								action = { vm.createBackup() }
							)
						},
						onRestore = { id ->
							confirm = MaintenanceConfirm(
								title = "Восстановить копию?",
								text = "Текущие настройки панели и модулей будут заменены копией $id.",
								danger = true,
								action = { vm.restoreBackup(id) }
							)
						},
						onDelete = { id ->
							confirm = MaintenanceConfirm(
								title = "Удалить копию?",
								text = "Резервная копия $id будет удалена.",
								danger = true,
								action = { vm.deleteBackup(id) }
							)
						}
					)
				}

				item {
					CleanupCard(
						state = state,
						busy = busy,
						onClean = {
							confirm = MaintenanceConfirm(
								title = "Очистить мусор?",
								text = "Будут удалены временные файлы и старые данные панели.",
								danger = false,
								action = { vm.runCleanup() }
							)
						}
					)
				}

				item {
					EventsCard(
						state = state,
						busy = busy,
						onClear = {
							confirm = MaintenanceConfirm(
								title = "Очистить журнал событий?",
								text = "Все записи журнала Zapret Manager будут удалены.",
								danger = true,
								action = { vm.clearEvents() }
							)
						}
					)
				}

				item {
					Text(
						"Монитор процессов, OpenWrt-настройки и Tailscale намеренно не переносились.",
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
private fun UpdatesCard(
	state: ZapretMaintenanceState,
	busy: Boolean,
	onRefresh: () -> Unit,
	onUpdate: () -> Unit
) {
	val versions = state.versions
	KokaCard {
		SectionTitle("Версии и обновления")
		Spacer(Modifier.size(6.dp))
		if (versions == null) {
			Text(
				"Роутер не вернул список версий.",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
			return@KokaCard
		}
		versions.testedAt?.let { LabelValue("Проверено", it) }
		versions.next?.let { LabelValue("Следующая проверка", it) }
		Spacer(Modifier.size(4.dp))
		versions.items.forEach { item -> VersionRow(item) }
		Spacer(Modifier.size(6.dp))
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			OutlinedButton(onClick = onRefresh, enabled = !busy) {
				Text(if (versions.pending) "Проверяем…" else "Проверить сейчас")
			}
			TextButton(onClick = onUpdate, enabled = !busy) {
				Text("Обновить всё")
			}
		}
	}
}

@Composable
private fun VersionRow(item: ZapretVersionItem) {
	val outdated = item.latest.isNotBlank() && item.latest != item.installed
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(vertical = 2.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Text(
			item.name,
			style = MaterialTheme.typography.bodyMedium,
			modifier = Modifier.weight(1f)
		)
		Text(
			if (outdated) "${item.installed} → ${item.latest}" else item.installed,
			style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
			color = if (outdated) MaterialTheme.colorScheme.primary
			else MaterialTheme.colorScheme.onSurfaceVariant
		)
	}
}

@Composable
private fun BackupsCard(
	items: List<ZapretBackupItem>,
	busy: Boolean,
	onCreate: () -> Unit,
	onRestore: (String) -> Unit,
	onDelete: (String) -> Unit
) {
	KokaCard {
		SectionTitle("Резервные копии")
		Spacer(Modifier.size(6.dp))
		if (items.isEmpty()) {
			Text(
				"Копий пока нет.",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		} else {
			items.take(5).forEach { item ->
				Column(
					modifier = Modifier
						.fillMaxWidth()
						.padding(vertical = 4.dp)
				) {
					Text(
						item.reason ?: item.name ?: item.id,
						style = MaterialTheme.typography.bodyMedium
					)
					Text(
						buildString {
							append(formatDate(item.at))
							append(" · ")
							append(formatSize(item.size))
							item.panel?.let { append(" · панель $it") }
						},
						style = MaterialTheme.typography.labelSmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
					Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
						TextButton(onClick = { onRestore(item.id) }, enabled = !busy) {
							Text("Восстановить")
						}
						TextButton(onClick = { onDelete(item.id) }, enabled = !busy) {
							Text("Удалить")
						}
					}
				}
			}
		}
		Spacer(Modifier.size(4.dp))
		OutlinedButton(onClick = onCreate, enabled = !busy) {
			Text("Создать копию")
		}
	}
}

@Composable
private fun CleanupCard(
	state: ZapretMaintenanceState,
	busy: Boolean,
	onClean: () -> Unit
) {
	KokaCard {
		SectionTitle("Очистка")
		Spacer(Modifier.size(6.dp))
		val cleanup = state.cleanup
		if (cleanup != null) {
			LabelValue(
				"Автоочистка",
				if (cleanup.hours <= 0) "выключена" else "каждые ${cleanup.hours} ч"
			)
			if (cleanup.last > 0) {
				LabelValue(
					"Последняя",
					"${formatDate(cleanup.last)} · удалено ${cleanup.lastRemoved}, " +
						"освобождено ${formatSize(cleanup.lastFreedKb * 1024)}"
				)
			}
		}
		Spacer(Modifier.size(6.dp))
		OutlinedButton(onClick = onClean, enabled = !busy) {
			Text("Очистить мусор")
		}
	}
}

@Composable
private fun EventsCard(
	state: ZapretMaintenanceState,
	busy: Boolean,
	onClear: () -> Unit
) {
	KokaCard {
		SectionTitle("События")
		Spacer(Modifier.size(6.dp))
		if (state.events.isEmpty()) {
			Text(
				"Записей нет.",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		} else {
			state.events.take(10).forEach { event ->
				Column(
					modifier = Modifier
						.fillMaxWidth()
						.padding(vertical = 3.dp)
				) {
					Text(
						event.message,
						style = MaterialTheme.typography.bodySmall
					)
					Text(
						"${formatDate(event.time)} · ${event.level}",
						style = MaterialTheme.typography.labelSmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
			}
		}
		Spacer(Modifier.size(4.dp))
		TextButton(onClick = onClear, enabled = !busy) {
			Text("Очистить журнал")
		}
	}
}

private fun formatDate(epochSeconds: Long): String {
	if (epochSeconds <= 0) return "—"
	val millis = if (epochSeconds < 10_000_000_000L) epochSeconds * 1000 else epochSeconds
	return SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(millis))
}

private fun formatSize(bytes: Long): String {
	if (bytes <= 0) return "0 Б"
	val units = listOf("Б", "КБ", "МБ", "ГБ")
	var value = bytes.toDouble()
	var index = 0
	while (value >= 1024 && index < units.lastIndex) {
		value /= 1024
		index++
	}
	return if (index == 0) "${bytes} ${units[index]}"
	else "%.1f %s".format(Locale.US, value, units[index])
}
