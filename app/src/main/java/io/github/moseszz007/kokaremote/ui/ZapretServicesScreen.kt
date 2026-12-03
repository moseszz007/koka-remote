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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moseszz007.kokaremote.data.ZapretDohState
import io.github.moseszz007.kokaremote.data.ZapretTelegramState
import io.github.moseszz007.kokaremote.data.ZapretTgVariant
import io.github.moseszz007.kokaremote.ui.components.ConfirmDialog
import io.github.moseszz007.kokaremote.ui.components.KokaCard
import io.github.moseszz007.kokaremote.ui.components.KokaSwitch
import io.github.moseszz007.kokaremote.ui.components.LabelValue
import io.github.moseszz007.kokaremote.ui.components.SectionTitle
import io.github.moseszz007.kokaremote.ui.components.StatusPill

private data class ServiceConfirm(
	val title: String,
	val text: String,
	val danger: Boolean = false,
	val action: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZapretServicesScreen(vm: MainViewModel, onBack: () -> Unit) {
	val doh by vm.zapretDoh.collectAsStateWithLifecycle()
	val telegram by vm.zapretTelegram.collectAsStateWithLifecycle()
	val busy by vm.zapretServicesBusy.collectAsStateWithLifecycle()
	var confirm by remember { mutableStateOf<ServiceConfirm?>(null) }

	LaunchedEffect(Unit) {
		if (vm.zapretDoh.value == null && vm.zapretTelegram.value == null) {
			vm.refreshZapretServices()
		}
	}

	Scaffold(
		topBar = {
			TopAppBar(
				title = { Text("DoH и Telegram") },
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
					IconButton(onClick = { vm.refreshZapretServices() }, enabled = !busy) {
						Icon(Icons.Outlined.Refresh, contentDescription = "Обновить")
					}
				}
			)
		}
	) { padding ->
		LazyColumn(
			modifier = Modifier
				.padding(padding)
				.fillMaxSize(),
			contentPadding = PaddingValues(16.dp),
			verticalArrangement = Arrangement.spacedBy(12.dp)
		) {
			item {
				DohCard(
					doh = doh,
					busy = busy,
					onPower = { vm.setDohPower(it) },
					onForce = { vm.setDohForce(it) },
					onProvider = { provider ->
						confirm = ServiceConfirm(
							title = "Переключить DoH на $provider?",
							text = "DNS роутера будет переключён на этот сервер. Возможен краткий обрыв DNS.",
							action = { vm.setDohProvider(provider) }
						)
					}
				)
			}

			item {
				TelegramCard(
					state = telegram,
					busy = busy,
					onAction = { variant, title, action ->
						confirm = ServiceConfirm(
							title = "${title}: ${telegramActionLabel(action)}",
							text = "Операция может занять несколько минут. Telegram через этот прокси " +
								"на это время будет недоступен.",
							danger = action == "remove",
							action = { vm.telegramAction(variant, title, action) }
						)
					}
				)
			}

			item {
				TgwsCard(
					state = telegram,
					busy = busy,
					onAction = { action ->
						confirm = ServiceConfirm(
							title = "sTGWS: ${tgwsActionLabel(action)}",
							text = "Операция может занять несколько минут.",
							danger = action == "remove",
							action = { vm.telegramWsAction(action) }
						)
					}
				)
			}

			item {
				Text(
					"Установка и обновление скачивают пакеты с GitHub. DoH на этом роутере " +
						"устанавливается отдельно, через LuCI.",
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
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
private fun DohCard(
	doh: ZapretDohState?,
	busy: Boolean,
	onPower: (Boolean) -> Unit,
	onForce: (Boolean) -> Unit,
	onProvider: (String) -> Unit
) {
	KokaCard {
		Row(verticalAlignment = Alignment.CenterVertically) {
			SectionTitle("DNS over HTTPS", modifier = Modifier.weight(1f))
			StatusPill(
				online = doh?.running == true,
				textOn = "запущен",
				textOff = if (doh?.installed == true) "остановлен" else "не установлен"
			)
		}
		Spacer(Modifier.size(6.dp))
		if (doh == null) {
			Text(
				"Роутер не вернул статус DoH.",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
			return@KokaCard
		}

		LabelValue("Провайдер", doh.current ?: doh.name ?: "—")
		LabelValue("Bootstrap", doh.bootstrap ?: "авто")
		if (!doh.failoverMode.isNullOrBlank()) {
			LabelValue("Failover", doh.failoverMode)
		}
		if (!doh.zapretDoh.isNullOrBlank()) {
			LabelValue("Обход DoH", doh.zapretDoh)
		}

		if (!doh.installed) {
			Text(
				"DoH не установлен. Установите https-dns-proxy в LuCI, затем вернитесь сюда.",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
			return@KokaCard
		}

		Spacer(Modifier.size(6.dp))
		Row(verticalAlignment = Alignment.CenterVertically) {
			Column(modifier = Modifier.weight(1f)) {
				Text("DoH включён", style = MaterialTheme.typography.bodyMedium)
				Text(
					"DNS через HTTPS вместо обычного DNS.",
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
			KokaSwitch(
				checked = doh.running,
				onCheckedChange = if (busy) null else onPower
			)
		}
		Row(verticalAlignment = Alignment.CenterVertically) {
			Column(modifier = Modifier.weight(1f)) {
				Text("Перехват DNS устройств", style = MaterialTheme.typography.bodyMedium)
				Text(
					"Принудительно отправлять DNS всех устройств через DoH.",
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
			KokaSwitch(
				checked = doh.forceDns,
				onCheckedChange = if (busy) null else onForce
			)
		}

		if (doh.resolvers.isNotEmpty()) {
			Spacer(Modifier.size(6.dp))
			Text(
				"Провайдеры",
				style = MaterialTheme.typography.labelSmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.horizontalScroll(rememberScrollState()),
				horizontalArrangement = Arrangement.spacedBy(8.dp)
			) {
				doh.resolvers.forEach { provider ->
					FilterChip(
						selected = doh.current == provider,
						onClick = { if (!busy) onProvider(provider) },
						label = { Text(provider) }
					)
				}
			}
		}
	}
}

@Composable
private fun TelegramCard(
	state: ZapretTelegramState?,
	busy: Boolean,
	onAction: (String, String, String) -> Unit
) {
	KokaCard {
		SectionTitle("Telegram-прокси")
		Spacer(Modifier.size(6.dp))
		if (state == null) {
			Text(
				"Роутер не вернул статус Telegram-прокси.",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
			return@KokaCard
		}

		state.variants.forEach { variant ->
			TgVariantRow(variant, busy, onAction)
		}
	}
}

@Composable
private fun TgVariantRow(
	variant: ZapretTgVariant,
	busy: Boolean,
	onAction: (String, String, String) -> Unit
) {
	Row(verticalAlignment = Alignment.CenterVertically) {
		Column(modifier = Modifier.weight(1f)) {
			Text(variant.title, style = MaterialTheme.typography.titleMedium)
			Text(
				buildString {
					if (variant.version != null) append("v${variant.version}")
					if (variant.port != null) {
						if (isNotEmpty()) append(" · ")
						append("порт ${variant.port}")
					}
					if (isEmpty()) append(if (variant.installed) "установлен" else "не установлен")
				},
				style = MaterialTheme.typography.labelSmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
		StatusPill(
			online = variant.running,
			textOn = "работает",
			textOff = if (variant.installed) "остановлен" else "нет"
		)
	}
	if (!variant.link.isNullOrBlank()) {
		variant.link?.let { LabelValue("Ссылка", it) }
	}
	Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
		if (!variant.installed) {
			TextButton(
				onClick = { onAction(variant.id, variant.title, "install") },
				enabled = !busy
			) {
				Text("Установить")
			}
		} else {
			TextButton(
				onClick = { onAction(variant.id, variant.title, "restart") },
				enabled = !busy
			) {
				Text("Перезапустить")
			}
			if (!variant.latest.isNullOrBlank() && variant.latest != variant.version) {
				TextButton(
					onClick = { onAction(variant.id, variant.title, "update") },
					enabled = !busy
				) {
					Text("Обновить")
				}
			}
			TextButton(
				onClick = { onAction(variant.id, variant.title, "remove") },
				enabled = !busy
			) {
				Text("Удалить")
			}
		}
	}
	Spacer(Modifier.size(4.dp))
}

@Composable
private fun TgwsCard(
	state: ZapretTelegramState?,
	busy: Boolean,
	onAction: (String) -> Unit
) {
	KokaCard {
		SectionTitle("sTGWS")
		Spacer(Modifier.size(6.dp))
		if (state == null) {
			Text(
				"Нет данных.",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
			return@KokaCard
		}

		Row(verticalAlignment = Alignment.CenterVertically) {
			Column(modifier = Modifier.weight(1f)) {
				Text(
					if (state.tgwsInstalled) "Установлен" else "Не установлен",
					style = MaterialTheme.typography.bodyMedium
				)
				val domain = state.tgwsDomain?.let { " · $it" }.orEmpty()
				state.tgwsVersion?.let {
					Text(
						"v$it$domain",
						style = MaterialTheme.typography.labelSmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
			}
			StatusPill(
				online = state.tgwsRunning,
				textOn = "работает",
				textOff = "остановлен"
			)
		}
		Spacer(Modifier.size(6.dp))
		Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
			if (!state.tgwsInstalled) {
				TextButton(onClick = { onAction("install") }, enabled = !busy) {
					Text("Установить")
				}
			} else {
				TextButton(onClick = { onAction("restart") }, enabled = !busy) {
					Text("Перезапустить")
				}
				TextButton(onClick = { onAction("reconfigure") }, enabled = !busy) {
					Text("Подобрать домен")
				}
				TextButton(onClick = { onAction("remove") }, enabled = !busy) {
					Text("Удалить")
				}
			}
		}
	}
}

private fun telegramActionLabel(action: String): String = when (action) {
	"install" -> "установка"
	"reinstall" -> "переустановка"
	"update" -> "обновление"
	"remove" -> "удаление"
	"restart" -> "перезапуск"
	else -> action
}

private fun tgwsActionLabel(action: String): String = when (action) {
	"install" -> "установка"
	"remove" -> "удаление"
	"restart" -> "перезапуск"
	"reconfigure" -> "подбор домена"
	"update" -> "обновление"
	else -> action
}
