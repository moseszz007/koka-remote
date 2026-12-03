package io.github.moseszz007.kokaremote.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moseszz007.kokaremote.data.RouterProfile
import io.github.moseszz007.kokaremote.ui.components.ConfirmDialog
import io.github.moseszz007.kokaremote.ui.components.EmptyState
import io.github.moseszz007.kokaremote.ui.components.KokaCard
import io.github.moseszz007.kokaremote.ui.components.KokaSwitch
import io.github.moseszz007.kokaremote.util.BiometricGate
import io.github.moseszz007.kokaremote.util.RouterDiscovery
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouterListScreen(
	vm: MainViewModel,
	routers: List<RouterProfile>,
	activeId: String?,
	onAdd: () -> Unit,
	onOpen: (RouterProfile) -> Unit
) {
	val context = androidx.compose.ui.platform.LocalContext.current
	val biometric by vm.biometricEnabled.collectAsStateWithLifecycle()
	var toDelete by remember { mutableStateOf<RouterProfile?>(null) }
	var avatarEdit by remember { mutableStateOf<RouterProfile?>(null) }
	var categoryEdit by remember { mutableStateOf<RouterProfile?>(null) }
	var sort by remember { mutableStateOf(RouterSort.CATEGORY) }
	var sortMenu by remember { mutableStateOf(false) }
	var filter by remember { mutableStateOf<String?>(null) }

	fun open(profile: RouterProfile) {
		val activity = context as? FragmentActivity
		if (biometric && activity != null && BiometricGate.available(context)) {
			BiometricGate.authenticate(
				activity = activity,
				onSuccess = { onOpen(profile) },
				onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
			)
		} else {
			onOpen(profile)
		}
	}

	val categories = routers
		.map { it.category.trim() }
		.filter { it.isNotBlank() }
		.distinct()
		.sorted()
	val hasUncategorized = routers.any { it.category.isBlank() }
	val visible = routers.filter { profile ->
		val cat = profile.category.trim().ifBlank { UNCATEGORIZED }
		filter == null || cat == filter
	}
	val sorted = when (sort) {
		RouterSort.NAME -> visible.sortedBy { it.name.lowercase() }
		RouterSort.ADDRESS -> visible.sortedBy { it.host.lowercase() }
		RouterSort.CATEGORY -> visible.sortedWith(
			compareBy<RouterProfile> { it.category.trim().ifBlank { UNCATEGORIZED } }
				.thenBy { it.name.lowercase() }
		)
	}

	Scaffold(
		topBar = {
			TopAppBar(
				title = { Text("Роутеры") },
				actions = {
					Box {
						IconButton(onClick = { sortMenu = true }) {
							Icon(Icons.Outlined.Sort, contentDescription = "Сортировка")
						}
						DropdownMenu(
							expanded = sortMenu,
							onDismissRequest = { sortMenu = false }
						) {
							RouterSort.entries.forEach { option ->
								DropdownMenuItem(
									text = { Text(option.label) },
									onClick = {
										sort = option
										sortMenu = false
									},
									leadingIcon = {
										if (sort == option) {
											Icon(
												Icons.Outlined.CheckCircle,
												contentDescription = null,
												tint = MaterialTheme.colorScheme.primary
											)
										}
									}
								)
							}
						}
					}
					IconButton(onClick = onAdd) {
						Icon(Icons.Outlined.Add, contentDescription = "Добавить роутер")
					}
				}
			)
		}
	) { padding ->
		if (routers.isEmpty()) {
			EmptyState(
				title = "Пока нет роутеров",
				text = "Добавьте роутер по IP-адресу или имени хоста",
				modifier = Modifier.padding(padding)
			)
		} else {
			Column(
				modifier = Modifier
					.padding(padding)
					.fillMaxSize()
			) {
				LazyRow(
					contentPadding = androidx.compose.foundation.layout.PaddingValues(
						horizontal = 16.dp,
						vertical = 8.dp
					),
					horizontalArrangement = Arrangement.spacedBy(8.dp)
				) {
					item {
						FilterChip(
							selected = filter == null,
							onClick = { filter = null },
							label = { Text("Все · ${routers.size}") }
						)
					}
					items(categories, key = { "cat_$it" }) { category ->
						FilterChip(
							selected = filter == category,
							onClick = { filter = if (filter == category) null else category },
							label = { Text(category) },
							leadingIcon = {
								Icon(
									Icons.Outlined.Label,
									contentDescription = null,
									modifier = Modifier.size(16.dp)
								)
							}
						)
					}
					if (hasUncategorized) {
						item {
							FilterChip(
								selected = filter == UNCATEGORIZED,
								onClick = {
									filter = if (filter == UNCATEGORIZED) null else UNCATEGORIZED
								},
								label = { Text(UNCATEGORIZED) }
							)
						}
					}
				}

				LazyColumn(
					modifier = Modifier
						.fillMaxWidth()
						.weight(1f)
						.padding(horizontal = 16.dp),
					contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp),
					verticalArrangement = Arrangement.spacedBy(12.dp)
				) {
					if (sorted.isEmpty()) {
						item {
							EmptyState("В этой категории пусто", "Выберите другую категорию или «Все»")
						}
					} else if (sort == RouterSort.CATEGORY) {
						sorted.groupBy { it.category.trim().ifBlank { UNCATEGORIZED } }
							.forEach { (category, group) ->
								item(key = "header_$category") {
									CategoryHeader(category, group.size)
								}
								items(group, key = { it.id }) { profile ->
									RouterCard(
										profile = profile,
										active = profile.id == activeId,
										onClick = { open(profile) },
										onAvatar = { avatarEdit = profile },
										onCategory = { categoryEdit = profile },
										onDelete = { toDelete = profile }
									)
								}
							}
					} else {
						items(sorted, key = { it.id }) { profile ->
							RouterCard(
								profile = profile,
								active = profile.id == activeId,
								onClick = { open(profile) },
								onAvatar = { avatarEdit = profile },
								onCategory = { categoryEdit = profile },
								onDelete = { toDelete = profile }
							)
						}
					}
				}
			}
		}
	}

	toDelete?.let { profile ->
		ConfirmDialog(
			title = "Удалить роутер?",
			text = "«${profile.name}» будет удалён вместе с сохранённой сессией.",
			confirmLabel = "Удалить",
			danger = true,
			onConfirm = { vm.deleteRouter(profile) },
			onDismiss = { toDelete = null }
		)
	}

	avatarEdit?.let { profile ->
		AvatarPickerDialog(
			profile = profile,
			onPick = { id ->
				vm.updateRouter(profile.copy(avatar = id))
				avatarEdit = null
			},
			onDismiss = { avatarEdit = null }
		)
	}

	categoryEdit?.let { profile ->
		CategoryDialog(
			profile = profile,
			onSave = { category ->
				vm.updateRouter(profile.copy(category = category))
				categoryEdit = null
			},
			onDismiss = { categoryEdit = null }
		)
	}
}

private const val UNCATEGORIZED = "Без категории"

private val CATEGORY_PRESETS = listOf("Дом", "Работа", "Дача", "Офис", "Тест")

private enum class RouterSort(val label: String) {
	CATEGORY("По категориям"),
	NAME("По имени"),
	ADDRESS("По адресу")
}

@Composable
private fun CategoryHeader(category: String, count: Int) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(top = 6.dp, bottom = 2.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Icon(
			Icons.Outlined.Label,
			contentDescription = null,
			tint = MaterialTheme.colorScheme.primary,
			modifier = Modifier.size(16.dp)
		)
		Spacer(Modifier.width(6.dp))
		Text(
			category.uppercase(),
			style = MaterialTheme.typography.labelSmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			modifier = Modifier.weight(1f)
		)
		Text(
			count.toString(),
			style = MaterialTheme.typography.labelSmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
	}
}

@Composable
private fun CategoryDialog(
	profile: RouterProfile,
	onSave: (String) -> Unit,
	onDismiss: () -> Unit
) {
	var value by remember(profile) { mutableStateOf(profile.category) }

	AlertDialog(
		onDismissRequest = onDismiss,
		title = { Text("Категория") },
		text = {
			Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
				Text(
					"Категории группируют роутеры в списке и используются для сортировки.",
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
				CATEGORY_PRESETS.chunked(3).forEach { rowItems ->
					Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
						rowItems.forEach { preset ->
							FilterChip(
								selected = value == preset,
								onClick = { value = if (value == preset) "" else preset },
								label = { Text(preset) }
							)
						}
					}
				}
				OutlinedTextField(
					value = value,
					onValueChange = { value = it },
					label = { Text("Своя категория") },
					singleLine = true,
					modifier = Modifier.fillMaxWidth()
				)
			}
		},
		confirmButton = {
			TextButton(onClick = { onSave(value.trim()) }) { Text("Сохранить") }
		},
		dismissButton = {
			TextButton(onClick = onDismiss) { Text("Отмена") }
		}
	)
}

@Composable
private fun AvatarPickerDialog(
	profile: RouterProfile,
	onPick: (String) -> Unit,
	onDismiss: () -> Unit
) {
	val selected = avatarForProfile(profile)
	AlertDialog(
		onDismissRequest = onDismiss,
		title = { Text("Аватар роутера") },
		text = {
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				Text(
					"Акцентный цвет приложения подстроится под выбранный аватар.",
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
				RouterAvatars.chunked(4).forEach { rowAvatars ->
					Row(
						modifier = Modifier.fillMaxWidth(),
						horizontalArrangement = Arrangement.spacedBy(8.dp)
					) {
						rowAvatars.forEach { avatar ->
							val isSelected = avatar.id == selected.id
							Column(
								modifier = Modifier.weight(1f),
								horizontalAlignment = Alignment.CenterHorizontally
							) {
								Box(
									modifier = Modifier
										.size(52.dp)
										.border(
											width = if (isSelected) 3.dp else 1.dp,
											color = if (isSelected) MaterialTheme.colorScheme.onSurface
											else MaterialTheme.colorScheme.outline,
											shape = CircleShape
										)
										.clickable { onPick(avatar.id) },
									contentAlignment = Alignment.Center
								) {
									RouterAvatarArt(
										avatar = avatar,
										modifier = Modifier.size(52.dp)
									)
								}
								Spacer(Modifier.size(4.dp))
								Text(
									avatar.label,
									style = MaterialTheme.typography.labelSmall,
									color = MaterialTheme.colorScheme.onSurfaceVariant,
									maxLines = 1,
									overflow = TextOverflow.Ellipsis
								)
							}
						}
					}
				}
			}
		},
		confirmButton = {
			TextButton(onClick = onDismiss) { Text("Готово") }
		}
	)
}

@Composable
private fun RouterCard(
	profile: RouterProfile,
	active: Boolean,
	onClick: () -> Unit,
	onAvatar: () -> Unit,
	onCategory: () -> Unit,
	onDelete: () -> Unit
) {
	val avatar = avatarForProfile(profile)
	var menu by remember { mutableStateOf(false) }

	KokaCard(onClick = onClick) {
		Row(verticalAlignment = Alignment.CenterVertically) {
			RouterAvatarArt(
				avatar = avatar,
				modifier = Modifier.size(46.dp)
			)

			Spacer(Modifier.width(12.dp))

			Column(modifier = Modifier.weight(1f)) {
				Row(verticalAlignment = Alignment.CenterVertically) {
					Text(
						text = profile.name,
						style = MaterialTheme.typography.titleMedium,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
						modifier = Modifier.weight(1f, fill = false)
					)
					if (active) {
						Spacer(Modifier.width(6.dp))
						Icon(
							Icons.Outlined.CheckCircle,
							contentDescription = "Активен",
							tint = avatar.color,
							modifier = Modifier.size(16.dp)
						)
					}
				}
				Text(
					text = profile.displayAddress,
					style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis
				)
				if (profile.category.isNotBlank()) {
					Spacer(Modifier.size(3.dp))
					Row(verticalAlignment = Alignment.CenterVertically) {
						Box(
							modifier = Modifier
								.size(6.dp)
								.background(avatar.color, CircleShape)
						)
						Spacer(Modifier.width(5.dp))
						Text(
							profile.category,
							style = MaterialTheme.typography.labelSmall,
							color = MaterialTheme.colorScheme.onSurfaceVariant,
							maxLines = 1,
							overflow = TextOverflow.Ellipsis
						)
					}
				}
			}

			Box {
				IconButton(onClick = { menu = true }) {
					Icon(
						Icons.Outlined.MoreVert,
						contentDescription = "Действия",
						tint = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
				DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
					DropdownMenuItem(
						text = { Text("Аватар") },
						leadingIcon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
						onClick = {
							menu = false
							onAvatar()
						}
					)
					DropdownMenuItem(
						text = { Text("Категория") },
						leadingIcon = { Icon(Icons.Outlined.Label, contentDescription = null) },
						onClick = {
							menu = false
							onCategory()
						}
					)
					DropdownMenuItem(
						text = { Text("Удалить") },
						leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
						onClick = {
							menu = false
							onDelete()
						}
					)
				}
			}
		}
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRouterScreen(
	vm: MainViewModel,
	onBack: () -> Unit,
	onSaved: () -> Unit
) {
	var name by remember { mutableStateOf("") }
	var host by remember { mutableStateOf("192.168.1.1") }
	var port by remember { mutableStateOf("80") }
	var https by remember { mutableStateOf(false) }
	var selfSigned by remember { mutableStateOf(true) }
	var username by remember { mutableStateOf("root") }
	var password by remember { mutableStateOf("") }
	var showPassword by remember { mutableStateOf(false) }
	var updateCommand by remember { mutableStateOf("") }
	var category by remember { mutableStateOf("") }

	val context = LocalContext.current
	val scope = rememberCoroutineScope()
	var finding by remember { mutableStateOf(false) }
	var deepScanning by remember { mutableStateOf(false) }
	var discovered by remember { mutableStateOf<List<RouterDiscovery.Found>>(emptyList()) }
	var searched by remember { mutableStateOf(false) }
	var scanProgress by remember { mutableStateOf<Pair<Int, Int>?>(null) }

	fun applyFound(found: RouterDiscovery.Found) {
		host = found.host
		port = found.port.toString()
		https = found.https
		selfSigned = found.https
	}

	fun startDiscovery(deep: Boolean) {
		if (finding) return
		finding = true
		deepScanning = deep
		searched = true
		discovered = emptyList()
		scanProgress = null

		scope.launch {
			try {
				val results = if (deep) {
					RouterDiscovery.deep(context) { done, total -> scanProgress = done to total }
				} else {
					RouterDiscovery.quick(context)
				}
				discovered = results

				// Если адрес ещё дефолтный и найден ровно один роутер — подставляем сразу.
				if (!deep && results.size == 1 && host.trim() in setOf("", "192.168.1.1")) {
					applyFound(results.first())
				}
			} catch (e: Exception) {
				discovered = emptyList()
				Toast.makeText(
					context,
					"Поиск не удался: ${e.message ?: "ошибка сети"}",
					Toast.LENGTH_SHORT
				).show()
			} finally {
				finding = false
				deepScanning = false
				scanProgress = null
			}
		}
	}

	LaunchedEffect(Unit) {
		startDiscovery(deep = false)
	}

	fun save() {
		val h = host.trim()
		if (h.isBlank()) return
		val p = port.toIntOrNull() ?: if (https) 443 else 80
		val profile = RouterProfile(
			id = UUID.randomUUID().toString(),
			name = name.trim().ifBlank { h },
			host = h,
			port = p,
			https = https,
			username = username.trim().ifBlank { "root" },
			allowSelfSigned = selfSigned,
			updateCommand = updateCommand.trim(),
			category = category.trim()
		)
		vm.addRouter(profile, password)
		onSaved()
	}

	Scaffold(
		topBar = {
			TopAppBar(
				title = { Text("Новый роутер") },
				navigationIcon = {
					IconButton(onClick = onBack) {
						Icon(Icons.Outlined.ArrowBack, contentDescription = "Назад")
					}
				}
			)
		}
	) { padding ->
		Column(
			modifier = Modifier
				.padding(padding)
				.fillMaxSize()
				.verticalScroll(rememberScrollState())
				.padding(16.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp)
		) {
			OutlinedTextField(
				value = name,
				onValueChange = { name = it },
				label = { Text("Название") },
				singleLine = true,
				modifier = Modifier.fillMaxWidth()
			)

			OutlinedTextField(
				value = category,
				onValueChange = { category = it },
				label = { Text("Категория (необязательно)") },
				placeholder = { Text("Дом, Работа, Дача…") },
				singleLine = true,
				modifier = Modifier.fillMaxWidth()
			)

			Row(
				modifier = Modifier
					.fillMaxWidth()
					.horizontalScroll(rememberScrollState()),
				horizontalArrangement = Arrangement.spacedBy(8.dp)
			) {
				CATEGORY_PRESETS.forEach { preset ->
					FilterChip(
						selected = category == preset,
						onClick = { category = if (category == preset) "" else preset },
						label = { Text(preset) }
					)
				}
			}

			Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
				OutlinedTextField(
					value = host,
					onValueChange = { host = it },
					label = { Text("Адрес или хост") },
					singleLine = true,
					modifier = Modifier.weight(2f)
				)
				OutlinedTextField(
					value = port,
					onValueChange = { port = it.filter(Char::isDigit) },
					label = { Text("Порт") },
					singleLine = true,
					keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
					modifier = Modifier.weight(1f)
				)
			}

			Row(verticalAlignment = Alignment.CenterVertically) {
				KokaSwitch(
					checked = https,
					onCheckedChange = {
						https = it
						if (port == "80" || port == "443") port = if (it) "443" else "80"
					}
				)
				Spacer(Modifier.width(8.dp))
				Text("HTTPS")
			}

			if (https) {
				Row(verticalAlignment = Alignment.CenterVertically) {
					KokaSwitch(checked = selfSigned, onCheckedChange = { selfSigned = it })
					Spacer(Modifier.width(8.dp))
					Text("Доверять самоподписанному сертификату (TOFU)")
				}
			}

			OutlinedButton(
				onClick = { startDiscovery(deep = false) },
				enabled = !finding,
				modifier = Modifier.fillMaxWidth()
			) {
				if (finding) {
					CircularProgressIndicator(
						modifier = Modifier.size(16.dp),
						strokeWidth = 2.dp
					)
				} else {
					Icon(Icons.Outlined.Search, contentDescription = null)
				}
				Spacer(Modifier.width(8.dp))
				Text(if (finding) "Ищу роутер в этой сети…" else "Найти роутер в этой сети")
			}

			if (deepScanning && scanProgress != null) {
				val (done, total) = scanProgress!!
				Text(
					"Проверено $done из $total адресов…",
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}

			if (discovered.isNotEmpty()) {
				Text(
					"Найдено в этой сети",
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
				discovered.forEach { found ->
					Row(
						modifier = Modifier
							.fillMaxWidth()
							.clickable { applyFound(found) }
							.padding(vertical = 6.dp),
						verticalAlignment = Alignment.CenterVertically
					) {
						Icon(
							Icons.Outlined.Router,
							contentDescription = null,
							tint = MaterialTheme.colorScheme.primary
						)
						Spacer(Modifier.width(10.dp))
						Column(modifier = Modifier.weight(1f)) {
							Text(found.host, style = MaterialTheme.typography.titleMedium)
							Text(
								"${found.host}:${found.port} · ${if (found.https) "HTTPS" else "HTTP"}",
								style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
								color = MaterialTheme.colorScheme.onSurfaceVariant
							)
						}
						TextButton(onClick = { applyFound(found) }) {
							Text("Подставить")
						}
					}
				}
				if (!finding) {
					TextButton(onClick = { startDiscovery(deep = true) }) {
						Text("Искать по всей подсети")
					}
				}
			} else if (searched && !finding) {
				Text(
					"Роутер не найден. Проверьте, что телефон подключён к его Wi-Fi.",
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
				TextButton(onClick = { startDiscovery(deep = true) }) {
					Text("Искать глубже: скан подсети")
				}
			}

			OutlinedTextField(
				value = username,
				onValueChange = { username = it },
				label = { Text("Пользователь") },
				singleLine = true,
				modifier = Modifier.fillMaxWidth()
			)

			OutlinedTextField(
				value = password,
				onValueChange = { password = it },
				label = { Text("Пароль (не сохраняется)") },
				singleLine = true,
				visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
				trailingIcon = {
					IconButton(onClick = { showPassword = !showPassword }) {
						Icon(
							if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
							contentDescription = null
						)
					}
				},
				keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
				modifier = Modifier.fillMaxWidth()
			)

			OutlinedTextField(
				value = updateCommand,
				onValueChange = { updateCommand = it },
				label = { Text("Команда обновления списков") },
				supportingText = { Text("Необязательно. По умолчанию /etc/init.d/zapret restart") },
				singleLine = true,
				modifier = Modifier.fillMaxWidth()
			)

			Text(
				text = "Пароль нужен только для входа и не сохраняется. " +
					"При первом HTTPS-подключении отпечаток сертификата запоминается, " +
					"при его смене приложение остановит подключение.",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)

			Button(
				onClick = { save() },
				enabled = host.isNotBlank(),
				modifier = Modifier.fillMaxWidth()
			) {
				Text("Сохранить и подключиться")
			}
		}
	}
}
