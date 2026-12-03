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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moseszz007.kokaremote.data.UiState
import io.github.moseszz007.kokaremote.data.ZAPRET_NFQWS_ID
import io.github.moseszz007.kokaremote.data.ZapretListInfo
import io.github.moseszz007.kokaremote.ui.components.ConfirmDialog
import io.github.moseszz007.kokaremote.ui.components.ErrorState
import io.github.moseszz007.kokaremote.ui.components.LoadingState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZapretListsScreen(vm: MainViewModel, onBack: () -> Unit) {
	val listsState by vm.zapretLists.collectAsStateWithLifecycle()
	val content by vm.zapretListContent.collectAsStateWithLifecycle()
	val busy by vm.zapretListBusy.collectAsStateWithLifecycle()

	var selectedId by remember { mutableStateOf<String?>(null) }
	var text by remember(content) { mutableStateOf(content?.content.orEmpty()) }
	var saveConfirm by remember { mutableStateOf(false) }
	var restoreConfirm by remember { mutableStateOf(false) }

	LaunchedEffect(Unit) {
		if (vm.zapretLists.value is UiState.Idle) vm.refreshZapretLists()
	}

	LaunchedEffect(listsState) {
		val data = (listsState as? UiState.Data)?.value ?: return@LaunchedEffect
		if (data.isEmpty()) return@LaunchedEffect
		if (selectedId == null) {
			val first = data.firstOrNull { it.used }?.id ?: data.first().id
			selectedId = first
			vm.selectZapretList(first)
		} else if (selectedId != ZAPRET_NFQWS_ID && data.none { it.id == selectedId }) {
			val first = data.firstOrNull { it.used }?.id ?: data.first().id
			selectedId = first
			vm.selectZapretList(first)
		}
	}

	LaunchedEffect(content) {
		text = content?.content.orEmpty()
	}

	Scaffold(
		topBar = {
			TopAppBar(
				title = { Text("Списки Zapret") },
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
							vm.refreshZapretLists()
							selectedId?.let { vm.selectZapretList(it) }
						},
						enabled = !busy
					) {
						Icon(Icons.Outlined.Refresh, contentDescription = "Обновить")
					}
				}
			)
		}
	) { padding ->
		when (val state = listsState) {
			UiState.Idle, UiState.Loading -> LoadingState(Modifier.padding(padding))

			is UiState.Error -> ErrorState(
				message = state.message,
				onRetry = { vm.refreshZapretLists() },
				modifier = Modifier.padding(padding)
			)

			is UiState.Data -> {
				val lists = state.value
				Column(
					modifier = Modifier
						.padding(padding)
						.fillMaxSize()
						.padding(16.dp),
					verticalArrangement = Arrangement.spacedBy(8.dp)
				) {
					LazyRow(
						contentPadding = PaddingValues(vertical = 2.dp),
						horizontalArrangement = Arrangement.spacedBy(8.dp)
					) {
						item {
							FilterChip(
								selected = selectedId == ZAPRET_NFQWS_ID,
								onClick = {
									selectedId = ZAPRET_NFQWS_ID
									vm.loadZapretNfqws()
								},
								label = { Text("NFQWS_OPT") }
							)
						}
						items(lists, key = { it.id }) { list ->
							FilterChip(
								selected = selectedId == list.id,
								onClick = {
									selectedId = list.id
									vm.selectZapretList(list.id)
								},
								label = { Text("${list.id} · ${list.count}") }
							)
						}
					}

					val selected = lists.firstOrNull { it.id == selectedId }
					if (selectedId == ZAPRET_NFQWS_ID) {
						val lineCount = text.lineSequence().count { it.isNotBlank() }
						Text(
							"NFQWS_OPT",
							style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
						Text(
							"Текущая стратегия Zapret · строк: $lineCount",
							style = MaterialTheme.typography.labelSmall,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
					} else if (selected != null) {
						Text(
							selected.path,
							style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
						Text(
							buildString {
								append("Строк: ${selected.count}")
								if (selected.used) append(" · используется")
								if (selected.nochange) append(" · защищён от автообновления")
								if (content?.big == true) append(" · большой файл")
							},
							style = MaterialTheme.typography.labelSmall,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
					}

					OutlinedTextField(
						value = text,
						onValueChange = { text = it },
						label = { Text("Содержимое") },
						modifier = Modifier
							.fillMaxWidth()
							.weight(1f),
						textStyle = MaterialTheme.typography.bodySmall.copy(
							fontFamily = FontFamily.Monospace
						)
					)

					Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
						Button(
							onClick = { saveConfirm = true },
							enabled = !busy && selectedId != null
						) {
							Text("Сохранить")
						}
						OutlinedButton(
							onClick = { restoreConfirm = true },
							enabled = !busy && selectedId != null && selectedId != ZAPRET_NFQWS_ID
						) {
							Text("Восстановить")
						}
					}

					Text(
						"Сохранение перезапускает Zapret. «Восстановить» вернёт исходный список " +
							"из репозитория Zapret Manager, ваши правки пропадут.",
						style = MaterialTheme.typography.labelSmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
			}
		}
	}

	if (saveConfirm) {
		ConfirmDialog(
			title = "Сохранить?",
			text = if (selectedId == ZAPRET_NFQWS_ID) {
				"Стратегия NFQWS_OPT будет записана и Zapret перезапустится."
			} else {
				"Файл будет записан и Zapret перезапустится. Соединения могут кратко прерваться."
			},
			confirmLabel = "Сохранить",
			onConfirm = {
				val id = selectedId
				if (id == ZAPRET_NFQWS_ID) vm.saveZapretNfqws(text)
				else id?.let { vm.saveZapretList(it, text) }
			},
			onDismiss = { saveConfirm = false }
		)
	}

	if (restoreConfirm) {
		ConfirmDialog(
			title = "Восстановить исходный список?",
			text = "Текущие правки будут заменены исходным списком из репозитория Zapret Manager.",
			confirmLabel = "Восстановить",
			danger = true,
			onConfirm = { selectedId?.let { vm.restoreZapretList(it) } },
			onDismiss = { restoreConfirm = false }
		)
	}
}
