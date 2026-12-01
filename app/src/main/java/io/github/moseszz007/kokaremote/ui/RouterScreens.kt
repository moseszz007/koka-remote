package io.github.moseszz007.kokaremote.ui

import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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

	Scaffold(
		topBar = {
			TopAppBar(
				title = { Text("Роутеры") },
				actions = {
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
			LazyColumn(
				modifier = Modifier
					.padding(padding)
					.fillMaxSize()
					.padding(16.dp),
				verticalArrangement = Arrangement.spacedBy(12.dp)
			) {
				items(routers, key = { it.id }) { profile ->
					RouterCard(
						profile = profile,
						active = profile.id == activeId,
						onClick = { open(profile) },
						onAvatar = { avatarEdit = profile },
						onDelete = { toDelete = profile }
					)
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
	onDelete: () -> Unit
) {
	val avatar = avatarForProfile(profile)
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
			}

			IconButton(onClick = onAvatar) {
				Icon(
					Icons.Outlined.Palette,
					contentDescription = "Аватар",
					tint = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}

			IconButton(onClick = onDelete) {
				Icon(
					Icons.Outlined.Delete,
					contentDescription = "Удалить",
					tint = MaterialTheme.colorScheme.onSurfaceVariant
				)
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
			updateCommand = updateCommand.trim()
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
