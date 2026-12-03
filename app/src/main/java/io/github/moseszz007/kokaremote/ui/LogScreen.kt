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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moseszz007.kokaremote.data.LogEntry
import io.github.moseszz007.kokaremote.data.UiState
import io.github.moseszz007.kokaremote.ui.components.EmptyState
import io.github.moseszz007.kokaremote.ui.components.ErrorState
import io.github.moseszz007.kokaremote.ui.components.KokaCard
import io.github.moseszz007.kokaremote.ui.components.LoadingState
import io.github.moseszz007.kokaremote.ui.theme.kokaAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val LOG_FILTERS = listOf(
	0 to "Все",
	1 to "Ошибки",
	2 to "Предупреждения",
	3 to "Инфо"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(vm: MainViewModel, onBack: () -> Unit) {
	val state by vm.logs.collectAsStateWithLifecycle()
	var filter by remember { mutableIntStateOf(0) }

	LaunchedEffect(Unit) {
		if (vm.logs.value is UiState.Idle) vm.refreshLogs()
		while (isActive) {
			delay(10_000)
			vm.refreshLogs(silent = true)
		}
	}

	Scaffold(
		topBar = {
			TopAppBar(
				title = { Text("Журнал событий") },
				navigationIcon = {
					IconButton(onClick = onBack) {
						Icon(Icons.Outlined.ArrowBack, contentDescription = "Назад")
					}
				},
				actions = {
					IconButton(onClick = { vm.refreshLogs() }) {
						Icon(Icons.Outlined.Refresh, contentDescription = "Обновить")
					}
				}
			)
		}
	) { padding ->
		Column(
			modifier = Modifier
				.padding(padding)
				.fillMaxSize()
		) {
			LazyRow(
				contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp)
			) {
				items(LOG_FILTERS, key = { it.first }) { (value, label) ->
					FilterChip(
						selected = filter == value,
						onClick = { filter = value },
						label = { Text(label) }
					)
				}
			}

			when (val s = state) {
				UiState.Idle, UiState.Loading -> LoadingState()

				is UiState.Error -> ErrorState(
					message = s.message,
					onRetry = { vm.refreshLogs() }
				)

				is UiState.Data -> {
					val filtered = s.value.filter { entry ->
						when (filter) {
							1 -> entry.severity <= 3
							2 -> entry.severity == 4
							3 -> entry.severity in 5..7
							else -> true
						}
					}

					if (filtered.isEmpty()) {
						EmptyState(
							"Записей нет",
							if (s.value.isEmpty()) "Роутер не вернул журнал" else "Под этот фильтр ничего не подходит"
						)
					} else {
						LazyColumn(
							modifier = Modifier.fillMaxSize(),
							contentPadding = PaddingValues(16.dp),
							verticalArrangement = Arrangement.spacedBy(8.dp)
						) {
							items(filtered, key = { "${it.time}_${it.priority}_${it.message.hashCode()}" }) { entry ->
								LogCard(entry)
							}
						}
					}
				}
			}
		}
	}
}

@Composable
private fun LogCard(entry: LogEntry) {
	val color = when {
		entry.severity <= 3 -> MaterialTheme.colorScheme.error
		entry.severity == 4 -> kokaAmber()
		else -> MaterialTheme.colorScheme.onSurfaceVariant
	}

	KokaCard {
		Row(verticalAlignment = Alignment.CenterVertically) {
			Text(
				entry.severityLabel.uppercase(),
				style = MaterialTheme.typography.labelSmall,
				color = color,
				modifier = Modifier.weight(1f)
			)
			Text(
				SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(entry.time)),
				style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
		Spacer(Modifier.size(6.dp))
		Text(
			entry.message,
			style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
			color = MaterialTheme.colorScheme.onSurface
		)
	}
}
