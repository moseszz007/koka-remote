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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moseszz007.kokaremote.data.DnsProxyConfig
import io.github.moseszz007.kokaremote.ui.components.ConfirmDialog
import io.github.moseszz007.kokaremote.ui.components.KokaCard
import io.github.moseszz007.kokaremote.ui.components.KokaSwitch
import io.github.moseszz007.kokaremote.ui.components.LabelValue
import io.github.moseszz007.kokaremote.ui.components.LoadingState
import io.github.moseszz007.kokaremote.ui.components.SectionTitle
import io.github.moseszz007.kokaremote.ui.components.StatusPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DnsProxyScreen(vm: MainViewModel, onBack: () -> Unit) {
	val config by vm.dnsProxy.collectAsStateWithLifecycle()
	val busy by vm.dnsProxyBusy.collectAsStateWithLifecycle()
	var saveConfirm by remember { mutableStateOf(false) }
	var applyProfile by remember { mutableStateOf<String?>(null) }

	LaunchedEffect(Unit) {
		if (vm.dnsProxy.value == null) vm.refreshDnsProxy()
	}

	val c = config
	if (c == null) {
		Scaffold(
			topBar = { DnsTopBar(onBack, busy, { vm.refreshDnsProxy() }) }
		) { padding ->
			LoadingState(Modifier.padding(padding))
		}
		return
	}

	var enabled by remember(c) { mutableStateOf(c.enabled) }
	var ipv6 by remember(c) { mutableStateOf(c.ipv6Disabled) }
	var refuseAny by remember(c) { mutableStateOf(c.refuseAny) }
	var upstreamMode by remember(c) { mutableStateOf(c.upstreamMode) }
	var cacheEnabled by remember(c) { mutableStateOf(c.cacheEnabled) }
	var cacheSizeMb by remember(c) { mutableStateOf((c.cacheSize / 1048576L).toString()) }
	var minTtl by remember(c) { mutableStateOf(c.minTtl.toString()) }
	var maxTtl by remember(c) { mutableStateOf(c.maxTtl.toString()) }
	var optimistic by remember(c) { mutableStateOf(c.cacheOptimistic) }
	var bootstrap by remember(c) { mutableStateOf(c.bootstrap.joinToString("\n")) }
	var fallback by remember(c) { mutableStateOf(c.fallback.joinToString("\n")) }
	var upstream by remember(c) { mutableStateOf(c.upstream.joinToString("\n")) }

	fun save() {
		val updated = c.copy(
			enabled = enabled,
			ipv6Disabled = ipv6,
			refuseAny = refuseAny,
			upstreamMode = upstreamMode,
			cacheEnabled = cacheEnabled,
			cacheSize = (cacheSizeMb.toLongOrNull() ?: (c.cacheSize / 1048576L)) * 1048576L,
			minTtl = minTtl.toIntOrNull() ?: c.minTtl,
			maxTtl = maxTtl.toIntOrNull() ?: c.maxTtl,
			cacheOptimistic = optimistic,
			bootstrap = splitLines(bootstrap),
			fallback = splitLines(fallback),
			upstream = splitLines(upstream)
		)
		vm.saveDnsProxy(updated)
	}

	Scaffold(
		topBar = { DnsTopBar(onBack, busy, { vm.refreshDnsProxy() }) }
	) { padding ->
		LazyColumn(
			modifier = Modifier
				.padding(padding)
				.fillMaxSize(),
			contentPadding = PaddingValues(16.dp),
			verticalArrangement = Arrangement.spacedBy(12.dp)
		) {
			item {
				KokaCard {
					Row(verticalAlignment = Alignment.CenterVertically) {
						SectionTitle("DNSProxy", modifier = Modifier.weight(1f))
						StatusPill(
							online = c.running,
							textOn = "работает",
							textOff = if (c.enabled) "остановлен" else "выключен"
						)
					}
					Spacer(Modifier.size(6.dp))
					LabelValue("Слушает", "${c.listenAddr}:${c.listenPort}")
					Row(verticalAlignment = Alignment.CenterVertically) {
						Column(modifier = Modifier.weight(1f)) {
							Text("Включён", style = MaterialTheme.typography.bodyMedium)
							Text(
								"Запускать dnsproxy при загрузке роутера",
								style = MaterialTheme.typography.labelSmall,
								color = MaterialTheme.colorScheme.onSurfaceVariant
							)
						}
						KokaSwitch(checked = enabled, onCheckedChange = { enabled = it })
					}
				}
			}

			item {
				KokaCard {
					SectionTitle("Общие")
					Spacer(Modifier.size(6.dp))
					ToggleLine("Отключить IPv6", ipv6) { ipv6 = it }
					ToggleLine("Отклонять ANY-запросы", refuseAny) { refuseAny = it }
					Spacer(Modifier.size(4.dp))
					Text(
						"Режим upstream",
						style = MaterialTheme.typography.bodyMedium
					)
					Row(
						modifier = Modifier
							.fillMaxWidth()
							.horizontalScroll(rememberScrollState()),
						horizontalArrangement = Arrangement.spacedBy(8.dp)
					) {
						listOf("parallel", "load_balance").forEach { mode ->
							FilterChip(
								selected = upstreamMode == mode,
								onClick = { upstreamMode = mode },
								label = { Text(if (mode == "parallel") "Параллельно" else "Балансировка") }
							)
						}
					}
				}
			}

			item {
				KokaCard {
					SectionTitle("Кэш")
					Spacer(Modifier.size(6.dp))
					ToggleLine("Кэш включён", cacheEnabled) { cacheEnabled = it }
					ToggleLine("Оптимистичный кэш", optimistic) { optimistic = it }
					Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
						OutlinedTextField(
							value = cacheSizeMb,
							onValueChange = { cacheSizeMb = it.filter(Char::isDigit) },
							label = { Text("Размер, МБ") },
							keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
							singleLine = true,
							modifier = Modifier.weight(1f)
						)
						OutlinedTextField(
							value = minTtl,
							onValueChange = { minTtl = it.filter(Char::isDigit) },
							label = { Text("Min TTL") },
							keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
							singleLine = true,
							modifier = Modifier.weight(1f)
						)
						OutlinedTextField(
							value = maxTtl,
							onValueChange = { maxTtl = it.filter(Char::isDigit) },
							label = { Text("Max TTL") },
							keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
							singleLine = true,
							modifier = Modifier.weight(1f)
						)
					}
				}
			}

			item {
				KokaCard {
					SectionTitle("Upstream")
					Spacer(Modifier.size(6.dp))
					Text(
						"По одному адресу в строке. Поддерживаются https://, tls://, quic:// и обычные IP.",
						style = MaterialTheme.typography.labelSmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
					Spacer(Modifier.size(6.dp))
					OutlinedTextField(
						value = upstream,
						onValueChange = { upstream = it },
						label = { Text("Upstream (${splitLines(upstream).size})") },
						minLines = 4,
						maxLines = 10,
						modifier = Modifier.fillMaxWidth()
					)
					Spacer(Modifier.size(6.dp))
					OutlinedTextField(
						value = bootstrap,
						onValueChange = { bootstrap = it },
						label = { Text("Bootstrap (${splitLines(bootstrap).size})") },
						minLines = 2,
						maxLines = 4,
						modifier = Modifier.fillMaxWidth()
					)
					Spacer(Modifier.size(6.dp))
					OutlinedTextField(
						value = fallback,
						onValueChange = { fallback = it },
						label = { Text("Fallback (${splitLines(fallback).size})") },
						minLines = 2,
						maxLines = 4,
						modifier = Modifier.fillMaxWidth()
					)
				}
			}

			item {
				KokaCard {
					SectionTitle("Пресеты")
					Spacer(Modifier.size(6.dp))
					Text(
						"Применение пресета заменит upstream, bootstrap и fallback.",
						style = MaterialTheme.typography.labelSmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
					c.profiles.forEach { profile ->
						Row(
							modifier = Modifier.fillMaxWidth(),
							verticalAlignment = Alignment.CenterVertically
						) {
							Text(
								profile.label,
								style = MaterialTheme.typography.bodyMedium,
								modifier = Modifier.weight(1f)
							)
							TextButton(
								onClick = { applyProfile = profile.section },
								enabled = !busy
							) {
								Text("Применить")
							}
						}
					}
				}
			}

			item {
				Button(
					onClick = { saveConfirm = true },
					enabled = !busy,
					modifier = Modifier.fillMaxWidth()
				) {
					Text("Сохранить настройки")
				}
			}

			item {
				Text(
					"После сохранения dnsproxy перезапустится — DNS на роутере может кратко прерваться.",
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
		}
	}

	if (saveConfirm) {
		ConfirmDialog(
			title = "Сохранить DNSProxy?",
			text = "Сервис будет перезапущен, DNS может кратко прерваться.",
			confirmLabel = "Сохранить",
			onConfirm = { save() },
			onDismiss = { saveConfirm = false }
		)
	}

	applyProfile?.let { section ->
		ConfirmDialog(
			title = "Применить пресет?",
			text = "Upstream, bootstrap и fallback будут заменены значениями пресета.",
			confirmLabel = "Применить",
			onConfirm = { vm.applyDnsProxyProfile(section) },
			onDismiss = { applyProfile = null }
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DnsTopBar(onBack: () -> Unit, busy: Boolean, onRefresh: () -> Unit) {
	TopAppBar(
		title = { Text("DNSProxy") },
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
			IconButton(onClick = onRefresh, enabled = !busy) {
				Icon(Icons.Outlined.Refresh, contentDescription = "Обновить")
			}
		}
	)
}

@Composable
private fun ToggleLine(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(vertical = 4.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
		KokaSwitch(checked = checked, onCheckedChange = onChange)
	}
}

private fun splitLines(text: String): List<String> =
	text.lineSequence()
		.map { it.trim() }
		.filter { it.isNotBlank() }
		.toList()
