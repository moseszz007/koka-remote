package io.github.moseszz007.kokaremote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moseszz007.kokaremote.data.MonitorProcess
import io.github.moseszz007.kokaremote.data.MonitorSnapshot
import io.github.moseszz007.kokaremote.ui.components.ConfirmDialog
import io.github.moseszz007.kokaremote.ui.components.KokaCard
import io.github.moseszz007.kokaremote.ui.components.LabelValue
import io.github.moseszz007.kokaremote.ui.components.LoadingState
import io.github.moseszz007.kokaremote.ui.components.SectionTitle
import io.github.moseszz007.kokaremote.ui.components.formatBytes
import io.github.moseszz007.kokaremote.ui.components.formatUptime
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZapretMonitorScreen(vm: MainViewModel, onBack: () -> Unit) {
	val snapshot by vm.zapretMonitor.collectAsStateWithLifecycle()
	val busy by vm.zapretMonitorBusy.collectAsStateWithLifecycle()
	var kill by remember { mutableStateOf<MonitorProcess?>(null) }

	LaunchedEffect(Unit) {
		if (vm.zapretMonitor.value == null) vm.refreshZapretMonitor()
		while (isActive) {
			delay(2500)
			vm.refreshZapretMonitor()
		}
	}

	Scaffold(
		topBar = {
			TopAppBar(
				title = { Text("Монитор") },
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
					IconButton(onClick = { vm.refreshZapretMonitor() }, enabled = !busy) {
						Icon(Icons.Outlined.Refresh, contentDescription = "Обновить")
					}
				}
			)
		}
	) { padding ->
		val s = snapshot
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
				item { MonitorOverview(s) }
				item { MonitorSystem(s) }
				item {
					KokaCard {
						SectionTitle("Процессы")
						Spacer(Modifier.size(6.dp))
						Text(
							"Сортировка по нагрузке CPU, затем по памяти. Нажмите «Завершить», чтобы убить процесс.",
							style = MaterialTheme.typography.labelSmall,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
					}
				}
				items(s.processes.take(30), key = { it.pid }) { process ->
					ProcessCard(process, onKill = { kill = process })
				}
			}
		}
	}

	kill?.let { process ->
		ConfirmDialog(
			title = "Завершить ${process.name}?",
			text = "PID ${process.pid}, пользователь ${process.user}. Если это системный процесс, " +
				"сервис может перезапуститься или временно пропасть.",
			confirmLabel = "Завершить",
			danger = true,
			onConfirm = { vm.killZapretProcess(process.pid, process.name) },
			onDismiss = { kill = null }
		)
	}
}

@Composable
private fun MonitorOverview(s: MonitorSnapshot) {
	val memUsedKb = (s.memTotalKb - s.memAvailableKb).coerceAtLeast(0)
	KokaCard {
		SectionTitle("Нагрузка")
		Spacer(Modifier.size(8.dp))
		Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
			MonitorMetric("CPU", "${s.cpuPercent}%", Modifier.weight(1f))
			MonitorMetric("RAM", formatBytes(memUsedKb * 1024), Modifier.weight(1f))
			MonitorMetric(
				"Темп.",
				s.temps.firstOrNull()?.let { "%.1f°".format(Locale.US, it.second) } ?: "—",
				Modifier.weight(1f)
			)
		}
		Spacer(Modifier.size(8.dp))
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.height(8.dp)
				.background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
		) {
			Box(
				modifier = Modifier
					.fillMaxWidth((s.cpuPercent / 100f).coerceIn(0f, 1f))
					.height(8.dp)
					.background(MaterialTheme.colorScheme.primary, CircleShape)
			)
		}
		Spacer(Modifier.size(8.dp))
		val load = s.load.take(3).joinToString(" / ") { "%.2f".format(Locale.US, it) }
		LabelValue("Load 1/5/15", load.ifBlank { "—" })
		LabelValue("Память", "${formatBytes(memUsedKb * 1024)} из ${formatBytes(s.memTotalKb * 1024)}")
		LabelValue("Аптайм", formatUptime(s.uptime))
		LabelValue("Задач", s.tasks.toString())
		LabelValue("Соединений", "${s.connectionsUsed ?: "—"} / ${s.connectionsMax ?: "—"}")
	}
}

@Composable
private fun MonitorMetric(label: String, value: String, modifier: Modifier = Modifier) {
	Column(modifier = modifier) {
		Text(
			label,
			style = MaterialTheme.typography.labelSmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
		Text(
			value,
			style = MaterialTheme.typography.titleMedium.copy(
				fontFamily = FontFamily.Monospace,
				fontWeight = FontWeight.Bold
			),
			maxLines = 1
		)
	}
}

@Composable
private fun MonitorSystem(s: MonitorSnapshot) {
	KokaCard {
		SectionTitle("Система")
		Spacer(Modifier.size(6.dp))
		LabelValue("Модель", s.model ?: "—")
		LabelValue("SoC", s.soc ?: "—")
		LabelValue("CPU", "${s.cpuModel ?: "—"} · ${s.cores} ядер")
		LabelValue("Частота", s.frequencyMhz?.let { "$it МГц" } ?: "—")
		LabelValue("OpenWrt", s.openWrt ?: "—")
		LabelValue("Ядро", s.kernel ?: "—")
		if (s.temps.size > 1) {
			LabelValue(
				"Температуры",
				s.temps.joinToString(", ") { "${it.first}: %.1f°".format(Locale.US, it.second) }
			)
		}
		s.leases?.let { LabelValue("Аренд DHCP", it.toString()) }
		LabelValue("WAN", "${formatRate(s.wanRxSpeed)} ↓ · ${formatRate(s.wanTxSpeed)} ↑")
		val flashTotal = s.flashTotal
		val flashUsed = s.flashUsed
		if (flashTotal != null && flashUsed != null) {
			LabelValue("Flash", "${formatBytes(flashUsed)} из ${formatBytes(flashTotal)}")
		}
		val tmpTotal = s.tmpTotal
		val tmpUsed = s.tmpUsed
		if (tmpTotal != null && tmpUsed != null) {
			LabelValue("TMP", "${formatBytes(tmpUsed)} из ${formatBytes(tmpTotal)}")
		}
	}
}

@Composable
private fun ProcessCard(process: MonitorProcess, onKill: () -> Unit) {
	KokaCard {
		Row(verticalAlignment = Alignment.CenterVertically) {
			Box(
				modifier = Modifier
					.size(8.dp)
					.background(
						if (process.cpuPercent > 0) MaterialTheme.colorScheme.primary
						else MaterialTheme.colorScheme.outline,
						CircleShape
					)
			)
			Spacer(Modifier.width(8.dp))
			Column(modifier = Modifier.weight(1f)) {
				Text(
					process.name,
					style = MaterialTheme.typography.titleMedium,
					maxLines = 1
				)
				Text(
					"PID ${process.pid} · ${process.user} · ${process.state}",
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
			Column(horizontalAlignment = Alignment.End) {
				Text(
					"${process.cpuPercent}%",
					style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
					color = if (process.cpuPercent > 0) MaterialTheme.colorScheme.primary
					else MaterialTheme.colorScheme.onSurfaceVariant
				)
				Text(
					formatBytes(process.rssKb * 1024),
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
		}
		Spacer(Modifier.size(4.dp))
		Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
			TextButton(onClick = onKill) { Text("Завершить") }
		}
	}
}

private fun formatRate(bytesPerSecond: Long): String {
	if (bytesPerSecond <= 0) return "0 Б/с"
	val units = listOf("Б/с", "КБ/с", "МБ/с", "ГБ/с")
	var value = bytesPerSecond.toDouble()
	var index = 0
	while (value >= 1024 && index < units.lastIndex) {
		value /= 1024
		index++
	}
	return if (index == 0) "${bytesPerSecond} ${units[index]}"
	else "%.1f %s".format(Locale.US, value, units[index])
}
