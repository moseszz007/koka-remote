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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moseszz007.kokaremote.data.UiState
import io.github.moseszz007.kokaremote.data.ZapretModule
import io.github.moseszz007.kokaremote.ui.components.ConfirmDialog
import io.github.moseszz007.kokaremote.ui.components.ErrorState
import io.github.moseszz007.kokaremote.ui.components.KokaCard
import io.github.moseszz007.kokaremote.ui.components.LabelValue
import io.github.moseszz007.kokaremote.ui.components.LoadingState
import io.github.moseszz007.kokaremote.ui.components.SectionTitle
import io.github.moseszz007.kokaremote.ui.components.StatusPill

private data class ModuleAction(
	val title: String,
	val text: String,
	val danger: Boolean,
	val action: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZapretModulesScreen(vm: MainViewModel, onBack: () -> Unit) {
	val state by vm.zapretModules.collectAsStateWithLifecycle()
	val busy by vm.zapretModulesBusy.collectAsStateWithLifecycle()
	var confirm by remember { mutableStateOf<ModuleAction?>(null) }

	LaunchedEffect(Unit) {
		if (vm.zapretModules.value is UiState.Idle) vm.refreshZapretModules()
	}

	Scaffold(
		topBar = {
			TopAppBar(
				title = { Text("Модули Zapret") },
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
					IconButton(onClick = { vm.refreshZapretModules() }, enabled = !busy) {
						Icon(Icons.Outlined.Refresh, contentDescription = "Обновить")
					}
				}
			)
		}
	) { padding ->
		when (val s = state) {
			UiState.Idle, UiState.Loading -> LoadingState(Modifier.padding(padding))
			is UiState.Error -> ErrorState(
				message = s.message,
				onRetry = { vm.refreshZapretModules() },
				modifier = Modifier.padding(padding)
			)
			is UiState.Data -> LazyColumn(
				modifier = Modifier
					.padding(padding)
					.fillMaxSize(),
				contentPadding = PaddingValues(16.dp),
				verticalArrangement = Arrangement.spacedBy(12.dp)
			) {
				item {
					Text(
						"Статус и базовое управление модулями Zapret Manager. " +
							"Тонкие настройки каждого модуля остаются в LuCI.",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
				items(s.value, key = { it.id }) { module ->
					ModuleCard(
						module = module,
						busy = busy,
						onAction = { action ->
							confirm = ModuleAction(
								title = "${module.title}: ${moduleActionLabel(action)}?",
								text = actionText(module.title, action),
								danger = action in setOf("remove", "reinstall"),
								action = { vm.runZapretModuleAction(module.id, module.title, action) }
							)
						}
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
private fun ModuleCard(
	module: ZapretModule,
	busy: Boolean,
	onAction: (String) -> Unit
) {
	KokaCard {
		Row(verticalAlignment = Alignment.CenterVertically) {
			SectionTitle(module.title, modifier = Modifier.weight(1f))
			StatusPill(
				online = module.running,
				textOn = "работает",
				textOff = if (module.installed) "остановлен" else "не установлен"
			)
		}
		Spacer(Modifier.size(6.dp))

		val version = module.version
		if (version != null) {
			val latest = module.latest
			LabelValue(
				"Версия",
				if (!latest.isNullOrBlank() && latest != version) "$version → $latest"
				else version
			)
		}
		module.fields.forEach { (label, value) ->
			LabelValue(label, value)
		}

		if (module.actions.isNotEmpty()) {
			Spacer(Modifier.size(4.dp))
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.horizontalScroll(rememberScrollState()),
				horizontalArrangement = Arrangement.spacedBy(4.dp)
			) {
				module.actions.forEach { action ->
					TextButton(onClick = { onAction(action) }, enabled = !busy) {
						Text(moduleActionLabel(action))
					}
				}
			}
		}
	}
}

private fun moduleActionLabel(action: String): String = when (action) {
	"install" -> "Установить"
	"remove" -> "Удалить"
	"restart" -> "Перезапустить"
	"update" -> "Обновить"
	"start" -> "Запустить"
	"stop" -> "Остановить"
	"on" -> "Включить"
	"off" -> "Выключить"
	"apply" -> "Применить"
	"reinstall" -> "Переустановить"
	else -> action
}

private fun actionText(title: String, action: String): String = when (action) {
	"install" -> "$title будет установлен. Это может занять несколько минут."
	"remove" -> "$title будет удалён вместе с настройками."
	"update" -> "$title будет обновлён до последней версии."
	"reinstall" -> "$title будет удалён и установлен заново."
	"restart" -> "$title будет перезапущен. Связь может кратко прерваться."
	"start" -> "$title будет запущен."
	"stop" -> "$title будет остановлен."
	"on" -> "$title будет включён."
	"off" -> "$title будет выключен."
	"apply" -> "$title применит настройки. Zapret может перезапуститься."
	else -> "$title: $action"
}
