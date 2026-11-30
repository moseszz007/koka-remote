package io.github.moseszz007.kokaremote.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import io.github.moseszz007.kokaremote.data.RouterProfile
import io.github.moseszz007.kokaremote.ui.components.ConfirmDialog
import io.github.moseszz007.kokaremote.ui.components.EmptyState
import io.github.moseszz007.kokaremote.ui.components.KokaCard
import io.github.moseszz007.kokaremote.ui.components.StatusPill
import io.github.moseszz007.kokaremote.util.BiometricGate
import io.github.moseszz007.kokaremote.util.QrPayload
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
				text = "Добавьте роутер по IP-адресу или QR-коду",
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
}

@Composable
private fun RouterCard(
	profile: RouterProfile,
	active: Boolean,
	onClick: () -> Unit,
	onDelete: () -> Unit
) {
	KokaCard(onClick = onClick) {
		Row(verticalAlignment = Alignment.CenterVertically) {
			Box(
				modifier = Modifier
					.size(42.dp)
					.background(
						MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
						RoundedCornerShape(12.dp)
					),
				contentAlignment = Alignment.Center
			) {
				Icon(
					Icons.Outlined.Router,
					contentDescription = null,
					tint = MaterialTheme.colorScheme.primary
				)
			}

			Spacer(Modifier.width(12.dp))

			Column(modifier = Modifier.weight(1f)) {
				Text(
					text = profile.name,
					style = MaterialTheme.typography.titleMedium
				)
				Text(
					text = profile.displayAddress,
					style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}

			if (active) {
				StatusPill(online = true, textOn = "активен", textOff = "активен")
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

	val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
		result.contents?.let { raw ->
			QrPayload.parse(raw)?.let { qr ->
				host = qr.host
				port = qr.port.toString()
				https = qr.https
				selfSigned = qr.https
				if (name.isBlank()) name = qr.name
			}
		}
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
				Switch(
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
					Switch(checked = selfSigned, onCheckedChange = { selfSigned = it })
					Spacer(Modifier.width(8.dp))
					Text("Доверять самоподписанному сертификату (TOFU)")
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

			OutlinedButton(
				onClick = {
					scanLauncher.launch(
						ScanOptions().apply {
							setDesiredBarcodeFormats(ScanOptions.QR_CODE)
							setPrompt("Наведите камеру на QR-код роутера")
							setBeepEnabled(false)
							setOrientationLocked(false)
						}
					)
				},
				modifier = Modifier.fillMaxWidth()
			) {
				Icon(Icons.Outlined.QrCodeScanner, contentDescription = null)
				Spacer(Modifier.width(8.dp))
				Text("Сканировать QR-код")
			}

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
