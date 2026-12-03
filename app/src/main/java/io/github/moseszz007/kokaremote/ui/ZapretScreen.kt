package io.github.moseszz007.kokaremote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moseszz007.kokaremote.data.StrategyTestResult
import io.github.moseszz007.kokaremote.data.StrategyTestRow
import io.github.moseszz007.kokaremote.data.ZapretCheck
import io.github.moseszz007.kokaremote.data.ZapretStatus
import io.github.moseszz007.kokaremote.data.ZapretStrategy
import io.github.moseszz007.kokaremote.data.ZapretTestStatus
import io.github.moseszz007.kokaremote.ui.components.ConfirmDialog
import io.github.moseszz007.kokaremote.ui.components.EmptyState
import io.github.moseszz007.kokaremote.ui.components.KokaCard
import io.github.moseszz007.kokaremote.ui.components.KokaSwitch
import io.github.moseszz007.kokaremote.ui.components.LabelValue
import io.github.moseszz007.kokaremote.ui.components.LoadingState
import io.github.moseszz007.kokaremote.ui.components.SectionTitle
import io.github.moseszz007.kokaremote.ui.components.StatusPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZapretScreen(
	vm: MainViewModel,
	onOpenProfiles: () -> Unit,
	onOpenLists: () -> Unit,
	onOpenServices: () -> Unit,
	onOpenModules: () -> Unit,
	onOpenMaintenance: () -> Unit,
	onOpenMonitor: () -> Unit,
	onOpenSteer: () -> Unit,
	onBack: () -> Unit
) {
	val status by vm.zapret.collectAsStateWithLifecycle()
	val busy by vm.zapretBusy.collectAsStateWithLifecycle()
	val check by vm.zapretCheck.collectAsStateWithLifecycle()
	val testStatus by vm.zapretTestStatus.collectAsStateWithLifecycle()
	val testResult by vm.zapretTestResult.collectAsStateWithLifecycle()
	val testProgress by vm.zapretTestProgress.collectAsStateWithLifecycle()
	val testBusy by vm.zapretTestBusy.collectAsStateWithLifecycle()

	var confirmStop by remember { mutableStateOf(false) }
	var confirmRestart by remember { mutableStateOf(false) }
	var confirmStrategy by remember { mutableStateOf<ZapretStrategy?>(null) }
	var confirmTest by remember { mutableStateOf<String?>(null) }

	val testRunning = testStatus?.running == true
	val locked = busy || testRunning

	LaunchedEffect(Unit) {
		if (vm.zapret.value == null) vm.refreshZapret()
		vm.refreshZapretTest()
	}

	Scaffold(
		topBar = {
			TopAppBar(
				title = { Text("Zapret Manager") },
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
					IconButton(
						onClick = {
							vm.refreshZapret()
							vm.refreshZapretTest()
						},
						enabled = !busy
					) {
						Icon(Icons.Outlined.Refresh, contentDescription = "Обновить")
					}
				}
			)
		}
	) { padding ->
		val s = status
		when {
			s == null -> LoadingState(Modifier.padding(padding))

			!s.installed -> EmptyState(
				title = "Zapret не установлен",
				text = "На этом роутере нет zapret или zapret2",
				modifier = Modifier.padding(padding)
			)

			else -> LazyColumn(
				modifier = Modifier
					.padding(padding)
					.fillMaxSize(),
				contentPadding = PaddingValues(16.dp),
				verticalArrangement = Arrangement.spacedBy(12.dp)
			) {
				item {
					ZapretServiceCard(
						status = s,
						busy = locked,
						onStart = { vm.zapretAction("start") },
						onStop = { confirmStop = true },
						onRestart = { confirmRestart = true },
						onBoot = { vm.zapretAction(if (it) "boot_on" else "boot_off") }
					)
				}

				item {
					ZapretStrategiesCard(
						status = s,
						testResult = testResult,
						busy = locked,
						onPick = { confirmStrategy = it },
						onOpenProfiles = onOpenProfiles
					)
				}

				item {
					ZapretTestCard(
						status = testStatus,
						result = testResult,
						progress = testProgress,
						busy = testBusy,
						onStart = { confirmTest = it },
						onStop = { vm.stopZapretTest() },
						onLoad = { vm.loadZapretTestResults(it) },
						onApply = { vm.setZapretStrategy(it) }
					)
				}

				item {
					ZapretSystemCard(
						status = s,
						busy = locked,
						onToggle = { method, enabled, label ->
							vm.setZapretSystem(method, enabled, label)
						}
					)
				}

				item {
					ZapretCheckCard(
						check = check,
						busy = locked,
						onCheck = { vm.checkZapretConnectivity() }
					)
				}

				item {
					KokaCard {
						SectionTitle("Дополнительно")
						Spacer(Modifier.size(4.dp))
						Text(
							"Списки доменов, DNS over HTTPS и Telegram-прокси вынесены " +
								"в отдельные экраны.",
							style = MaterialTheme.typography.bodySmall,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
						Spacer(Modifier.size(4.dp))
						Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
							TextButton(onClick = onOpenLists, enabled = !locked) {
								Text("Списки доменов")
							}
							TextButton(onClick = onOpenServices, enabled = !locked) {
								Text("DoH и Telegram")
							}
						}
						Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
							TextButton(onClick = onOpenModules, enabled = !locked) {
								Text("Модули Zapret")
							}
							TextButton(onClick = onOpenMaintenance, enabled = !locked) {
								Text("Обслуживание")
							}
							TextButton(onClick = onOpenMonitor, enabled = !locked) {
								Text("Монитор")
							}
							TextButton(onClick = onOpenSteer, enabled = !locked) {
								Text("Steer")
							}
						}
					}
				}

				item {
					Text(
						"Здесь основные функции Zapret Manager. Обновления, бэкапы, Telegram-прокси, " +
							"DoH и тонкие списки остаются в веб-интерфейсе LuCI.",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
			}
		}
	}

	if (confirmStop) {
		ConfirmDialog(
			title = "Остановить Zapret?",
			text = "Обход блокировок перестанет работать до следующего запуска.",
			confirmLabel = "Остановить",
			danger = true,
			onConfirm = { vm.zapretAction("stop") },
			onDismiss = { confirmStop = false }
		)
	}

	if (confirmRestart) {
		ConfirmDialog(
			title = "Перезапустить Zapret?",
			text = "Соединения на несколько секунд прервутся, затем Zapret запустится снова.",
			confirmLabel = "Перезапустить",
			onConfirm = { vm.zapretAction("restart") },
			onDismiss = { confirmRestart = false }
		)
	}

	confirmStrategy?.let { strategy ->
		ConfirmDialog(
			title = "Применить ${strategy.label}?",
			text = "Текущая стратегия будет заменена, Zapret перезапустится. " +
				"Если новая стратегия не подойдёт, верните прежнюю на этом экране.",
			confirmLabel = "Применить",
			onConfirm = { vm.setZapretStrategy(strategy.id) },
			onDismiss = { confirmStrategy = null }
		)
	}

	confirmTest?.let { mode ->
		ConfirmDialog(
			title = "Тест стратегий: ${testModeLabel(mode)}",
			text = "Роутер будет по очереди включать стратегии и проверять доступность сайтов. " +
				"Это занимает 5–10 минут; Zapret будет перезапускаться, интернет может кратко прерываться. " +
				"Можно уйти с экрана — тест продолжится на роутере.",
			confirmLabel = "Запустить тест",
			onConfirm = { vm.startZapretTest(mode) },
			onDismiss = { confirmTest = null }
		)
	}
}

@Composable
private fun ZapretServiceCard(
	status: ZapretStatus,
	busy: Boolean,
	onStart: () -> Unit,
	onStop: () -> Unit,
	onRestart: () -> Unit,
	onBoot: (Boolean) -> Unit
) {
	KokaCard {
		Row(verticalAlignment = Alignment.CenterVertically) {
			Icon(
				Icons.Outlined.Bolt,
				contentDescription = null,
				tint = MaterialTheme.colorScheme.primary,
				modifier = Modifier.size(22.dp)
			)
			Spacer(Modifier.width(8.dp))
			Column(modifier = Modifier.weight(1f)) {
				Text("Zapret", style = MaterialTheme.typography.titleMedium)
				Text(
					status.version ?: "версия неизвестна",
					style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
			StatusPill(
				online = status.running,
				textOn = "работает",
				textOff = "остановлен"
			)
		}

		Spacer(Modifier.size(8.dp))
		LabelValue("Стратегия", status.strategy ?: status.flowseal ?: "—")
		LabelValue("Пакеты", status.packageManager ?: "—")

		Spacer(Modifier.size(10.dp))
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			if (status.running) {
				OutlinedButton(onClick = onStop, enabled = !busy) { Text("Остановить") }
			} else {
				Button(onClick = onStart, enabled = !busy) { Text("Запустить") }
			}
			TextButton(onClick = onRestart, enabled = !busy) { Text("Перезапустить") }
		}

		Spacer(Modifier.size(6.dp))
		Row(verticalAlignment = Alignment.CenterVertically) {
			Column(modifier = Modifier.weight(1f)) {
				Text("Автозапуск", style = MaterialTheme.typography.bodyMedium)
				Text(
					"Запускать Zapret при загрузке роутера",
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
			KokaSwitch(
				checked = status.boot,
				onCheckedChange = if (busy) null else onBoot
			)
		}
	}
}

@Composable
private fun ZapretStrategiesCard(
	status: ZapretStatus,
	testResult: StrategyTestResult?,
	busy: Boolean,
	onPick: (ZapretStrategy) -> Unit,
	onOpenProfiles: () -> Unit
) {
	KokaCard {
		Row(verticalAlignment = Alignment.CenterVertically) {
			SectionTitle("Стратегии", modifier = Modifier.weight(1f))
			TextButton(onClick = onOpenProfiles) { Text("Профили") }
		}
		Spacer(Modifier.size(6.dp))
		if (status.strategies.isEmpty()) {
			Text(
				"Роутер не вернул список стратегий.",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		} else {
			Text(
				"Текущая: ${status.strategy ?: status.flowseal ?: "—"}",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
			Spacer(Modifier.size(4.dp))
			status.strategies.forEach { strategy ->
				val selected = isCurrentStrategy(status.strategy, strategy.id)
				val score = if (testResult?.mode == "v" || testResult?.mode == "v_flowseal") {
					testResult?.rows?.firstOrNull { it.name == strategy.id }
				} else {
					null
				}
				Row(
					modifier = Modifier
						.fillMaxWidth()
						.clickable(enabled = !busy) { onPick(strategy) }
						.padding(vertical = 2.dp),
					verticalAlignment = Alignment.CenterVertically
				) {
					RadioButton(
						selected = selected,
						onClick = { if (!busy) onPick(strategy) },
						enabled = !busy
					)
					Spacer(Modifier.width(4.dp))
					Text(
						strategy.label,
						style = MaterialTheme.typography.bodyMedium,
						modifier = Modifier.weight(1f)
					)
					if (score != null) {
						Text(
							"${score.ok}/${score.total}",
							style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
							color = if (score.ratio >= 1.0) MaterialTheme.colorScheme.primary
							else MaterialTheme.colorScheme.onSurfaceVariant
						)
						Spacer(Modifier.width(6.dp))
					}
					if (selected) {
						Text(
							"активна",
							style = MaterialTheme.typography.labelSmall,
							color = MaterialTheme.colorScheme.primary
						)
					}
				}
			}
		}
	}
}

@Composable
private fun ZapretTestCard(
	status: ZapretTestStatus?,
	result: StrategyTestResult?,
	progress: String?,
	busy: Boolean,
	onStart: (String) -> Unit,
	onStop: () -> Unit,
	onLoad: (String) -> Unit,
	onApply: (String) -> Unit
) {
	val running = status?.running == true
	KokaCard {
		SectionTitle("Подбор стратегии")
		Spacer(Modifier.size(4.dp))

		if (running) {
			Row(verticalAlignment = Alignment.CenterVertically) {
				CircularProgressIndicator(
					modifier = Modifier.size(18.dp),
					strokeWidth = 2.dp
				)
				Spacer(Modifier.width(8.dp))
				Text(
					progress ?: "Тест идёт…",
					style = MaterialTheme.typography.bodyMedium,
					modifier = Modifier.weight(1f)
				)
			}
			Spacer(Modifier.size(6.dp))
			OutlinedButton(onClick = onStop, enabled = true) {
				Text("Остановить тест")
			}
		} else {
			Text(
				"Автотест по очереди включает стратегии и проверяет доступность сайтов. " +
					"Занимает 5–10 минут, Zapret при этом перезапускается.",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
			Spacer(Modifier.size(8.dp))
			Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
				Button(onClick = { onStart("v") }, enabled = !busy) {
					Text("Тест v1–vN")
				}
				TextButton(onClick = { onStart("current") }, enabled = !busy) {
					Text("Текущая")
				}
			}

			val modes = status?.availableModes.orEmpty()
			if (modes.isNotEmpty()) {
				Spacer(Modifier.size(6.dp))
				Text(
					"Сохранённые результаты",
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
				Row(
					modifier = Modifier
						.fillMaxWidth()
						.horizontalScroll(rememberScrollState()),
					horizontalArrangement = Arrangement.spacedBy(8.dp)
				) {
					modes.forEach { mode ->
						FilterChip(
							selected = result?.mode == mode,
							onClick = { onLoad(mode) },
							label = { Text(testModeLabel(mode)) }
						)
					}
				}
			}

			val data = result
			if (data != null && data.rows.isNotEmpty()) {
				Spacer(Modifier.size(6.dp))
				Text(
					"Тест: ${data.testedAt ?: "—"} · сайтов: ${data.domains.size}",
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
				val best = data.rows.firstOrNull()?.takeIf { it.ratio > 0.0 }
				data.rows.forEach { row ->
					StrategyResultRow(
						row = row,
						best = best != null && row.name == best.name,
						canApply = V_STRATEGY_RE.matches(row.name),
						onApply = { onApply(row.name) }
					)
				}
				data.control?.let { control ->
					Text(
						"Без Zapret: ${control.ok}/${control.total}",
						style = MaterialTheme.typography.labelSmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
			} else if (modes.isNotEmpty()) {
				Text(
					"Выберите сохранённый тест выше.",
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			} else {
				Text(
					"Результатов пока нет — запустите тест.",
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
		}
	}
}

@Composable
private fun StrategyResultRow(
	row: StrategyTestRow,
	best: Boolean,
	canApply: Boolean,
	onApply: () -> Unit
) {
	Column(
		modifier = Modifier
			.fillMaxWidth()
			.padding(vertical = 4.dp)
	) {
		Row(verticalAlignment = Alignment.CenterVertically) {
			Text(
				row.name,
				style = MaterialTheme.typography.bodyMedium,
				modifier = Modifier.weight(1f)
			)
			if (best) {
				Text(
					"лучшая",
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.primary
				)
				Spacer(Modifier.width(6.dp))
			}
			Text(
				"${row.ok}/${row.total}",
				style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
				color = if (best) MaterialTheme.colorScheme.primary
				else MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
		Spacer(Modifier.size(3.dp))
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.height(6.dp)
				.clip(RoundedCornerShape(3.dp))
				.background(MaterialTheme.colorScheme.surfaceVariant)
		) {
			Box(
				modifier = Modifier
					.fillMaxWidth(row.ratio.toFloat().coerceIn(0f, 1f))
					.height(6.dp)
					.background(
						if (best) MaterialTheme.colorScheme.primary
						else MaterialTheme.colorScheme.tertiary
					)
			)
		}
		if (canApply) {
			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.End
			) {
				TextButton(onClick = onApply) { Text("Применить") }
			}
		}
	}
}

private val V_STRATEGY_RE = Regex("""^v\d+$""")

private fun testModeLabel(mode: String): String = when (mode) {
	"v" -> "v1–vN"
	"v_flowseal" -> "v + Flowseal"
	"current" -> "Текущая"
	"flowseal" -> "Flowseal"
	"youtube" -> "YouTube"
	else -> mode
}

@Composable
private fun ZapretSystemCard(
	status: ZapretStatus,
	busy: Boolean,
	onToggle: (String, Boolean, String) -> Unit
) {
	val system = status.system
	KokaCard {
		SectionTitle("Системные поправки")
		Spacer(Modifier.size(4.dp))
		ToggleRow(
			title = "Блокировка QUIC",
			hint = "Браузеры перейдут с HTTP/3 на обычный HTTPS.",
			checked = system.quicBlocked,
			enabled = !busy,
			onChange = { onToggle("system_toggle_quic", it, "Блокировка QUIC") }
		)
		ToggleRow(
			title = "IPv6 в Zapret",
			hint = "Нужно, только если провайдер выдаёт IPv6.",
			checked = system.ipv6Enabled,
			enabled = !busy,
			onChange = { onToggle("system_toggle_ipv6", it, "IPv6 в Zapret") }
		)
		if (system.fw4) {
			ToggleRow(
				title = "Поправка Flow Offloading",
				hint = "Первые пакеты соединения идут мимо ускорения, чтобы Zapret успел их обработать.",
				checked = system.flowFix,
				enabled = !busy,
				onChange = {
					onToggle("system_toggle_flow_offloading_fix", it, "Поправка Flow Offloading")
				}
			)
		}
		if (system.steerInstalled) {
			ToggleRow(
				title = "Поправка Steer",
				hint = "Не ускорять соединения, которые Steer ведёт в туннели.",
				checked = system.steerFix,
				enabled = !busy,
				onChange = { onToggle("system_toggle_steer_offload_fix", it, "Поправка Steer") }
			)
		}
		if (system.flowMode != null) {
			LabelValue("Flow Offloading", system.flowMode)
		}
	}
}

@Composable
private fun ToggleRow(
	title: String,
	hint: String,
	checked: Boolean,
	enabled: Boolean,
	onChange: (Boolean) -> Unit
) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(vertical = 6.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Column(modifier = Modifier.weight(1f)) {
			Text(title, style = MaterialTheme.typography.bodyMedium)
			Text(
				hint,
				style = MaterialTheme.typography.labelSmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
		Spacer(Modifier.width(8.dp))
		KokaSwitch(
			checked = checked,
			onCheckedChange = if (enabled) onChange else null
		)
	}
}

@Composable
private fun ZapretCheckCard(
	check: ZapretCheck?,
	busy: Boolean,
	onCheck: () -> Unit
) {
	KokaCard {
		SectionTitle("Проверка сети")
		Spacer(Modifier.size(6.dp))
		if (check == null) {
			Text(
				"Проверьте IPv4/IPv6 после смены стратегии.",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		} else {
			CheckRow("IPv4", check.ipv4Ok, check.ipv4Ms, null)
			CheckRow("IPv6", check.ipv6Ok, check.ipv6Ms, check.ipv6Dns)
			if (check.ipv6Ok == true && check.ipv6Dns == false) {
				Text(
					"IPv6 работает, но DNS роутера не отдаёт IPv6-адреса — включать IPv6 в Zapret не нужно.",
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
		}
		Spacer(Modifier.size(6.dp))
		OutlinedButton(onClick = onCheck, enabled = !busy) {
			Text("Проверить IPv4 / IPv6")
		}
	}
}

@Composable
private fun CheckRow(label: String, ok: Boolean?, ms: Long?, dns: Boolean?) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(vertical = 2.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
		Text(
			when {
				ok == true && ms != null -> "доступен · $ms мс"
				ok == true -> "доступен"
				dns == false -> "DNS без IPv6"
				else -> "недоступен"
			},
			style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
			color = when {
				ok == true -> MaterialTheme.colorScheme.primary
				else -> MaterialTheme.colorScheme.error
			}
		)
	}
}

private fun isCurrentStrategy(current: String?, id: String): Boolean {
	if (current.isNullOrBlank()) return false
	return current.split(' ', '+').any { it == id }
}
