package io.github.moseszz007.kokaremote.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.moseszz007.kokaremote.KokaApp
import io.github.moseszz007.kokaremote.monitor.MonitorService
import io.github.moseszz007.kokaremote.data.Dashboard
import io.github.moseszz007.kokaremote.data.ClientInfo
import io.github.moseszz007.kokaremote.data.IfaceInfo
import io.github.moseszz007.kokaremote.data.RadioInfo
import io.github.moseszz007.kokaremote.data.RouterProfile
import io.github.moseszz007.kokaremote.data.ServiceInfo
import io.github.moseszz007.kokaremote.data.SessionExpiredException
import io.github.moseszz007.kokaremote.data.UiState
import io.github.moseszz007.kokaremote.data.userMessage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {

	private val container = (app as KokaApp).container
	private val repo = container.repository
	private val settings = container.settings

	private val _routers = MutableStateFlow(repo.routers())
	val routers: StateFlow<List<RouterProfile>> = _routers.asStateFlow()

	private val _activeId = MutableStateFlow<String?>(repo.activeId())
	val activeId: StateFlow<String?> = _activeId.asStateFlow()

	val activeRouter: StateFlow<RouterProfile?> =
		combine(_routers, _activeId) { list, id -> list.firstOrNull { it.id == id } }
			.stateIn(viewModelScope, SharingStarted.Eagerly, _routers.value.firstOrNull { it.id == _activeId.value })

	val dashboard = MutableStateFlow<UiState<Dashboard>>(UiState.Idle)
	val interfaces = MutableStateFlow<UiState<List<IfaceInfo>>>(UiState.Idle)
	val radios = MutableStateFlow<UiState<List<RadioInfo>>>(UiState.Idle)
	val services = MutableStateFlow<UiState<List<ServiceInfo>>>(UiState.Idle)
	val clients = MutableStateFlow<UiState<List<ClientInfo>>>(UiState.Idle)

	val biometricEnabled = MutableStateFlow(settings.biometricEnabled)
	val themeMode = MutableStateFlow(settings.themeMode)
	val monitorEnabled = MutableStateFlow(settings.monitorEnabled)
	val refreshSeconds = MutableStateFlow(settings.refreshSeconds)

	val messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
	val sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

	init {
		refreshDashboard()
	}

	fun activeProfile(): RouterProfile? =
		_routers.value.firstOrNull { it.id == _activeId.value }

	fun needsLogin(): Boolean {
		val profile = activeProfile() ?: return false
		return repo.session(profile.id) == null
	}

	fun webCookie(): String? =
		activeProfile()?.let { repo.session(it.id)?.cookie }

	fun selectRouter(profile: RouterProfile) {
		repo.setActiveId(profile.id)
		_activeId.value = profile.id
		dashboard.value = UiState.Idle
		interfaces.value = UiState.Idle
		radios.value = UiState.Idle
		services.value = UiState.Idle
		clients.value = UiState.Idle
		refreshDashboard()
	}

	fun addRouter(profile: RouterProfile, password: String) {
		val list = _routers.value.toMutableList()
		list.removeAll { it.id == profile.id }
		list.add(profile)
		repo.saveRouters(list)
		_routers.value = list
		repo.setActiveId(profile.id)
		_activeId.value = profile.id
		dashboard.value = UiState.Idle

		if (password.isNotBlank()) {
			viewModelScope.launch {
				try {
					repo.login(profile, password)
					messages.emit("Подключено к ${profile.name}")
				} catch (e: Exception) {
					messages.emit(e.userMessage())
				}
				refreshDashboard()
			}
		} else {
			refreshDashboard()
		}
	}

	fun updateRouter(profile: RouterProfile) {
		val list = _routers.value.map { if (it.id == profile.id) profile else it }
		repo.saveRouters(list)
		_routers.value = list
	}

	fun deleteRouter(profile: RouterProfile) {
		repo.forget(profile)
		val list = _routers.value.filterNot { it.id == profile.id }
		repo.saveRouters(list)
		_routers.value = list
		if (_activeId.value == profile.id) {
			repo.setActiveId(null)
			_activeId.value = null
			dashboard.value = UiState.Idle
			interfaces.value = UiState.Idle
			radios.value = UiState.Idle
			services.value = UiState.Idle
		clients.value = UiState.Idle
		}
	}

	fun login(password: String) {
		val profile = activeProfile() ?: return
		viewModelScope.launch {
			try {
				repo.login(profile, password)
				messages.emit("Вход выполнен")
				refreshDashboard()
			} catch (e: Exception) {
				messages.emit(e.userMessage())
			}
		}
	}

	fun logout() {
		val profile = activeProfile() ?: return
		viewModelScope.launch {
			repo.logout(profile)
			repo.setActiveId(null)
			_activeId.value = null
			dashboard.value = UiState.Idle
			interfaces.value = UiState.Idle
			radios.value = UiState.Idle
			services.value = UiState.Idle
		clients.value = UiState.Idle
		}
	}

	fun refreshDashboard(silent: Boolean = false) {
		load(dashboard, silent) { repo.dashboard(it) }
	}

	fun refreshInterfaces() {
		load(interfaces) { repo.interfaces(it) }
	}

	fun refreshRadios() {
		load(radios) { repo.radios(it) }
	}

	fun refreshServices() {
		load(services) { repo.services(it) }
	}

	fun refreshClients() {
		load(clients) { repo.clients(it) }
	}

	fun restartInterface(name: String) {
		val profile = activeProfile() ?: return
		viewModelScope.launch {
			try {
				repo.restartInterface(profile, name)
				messages.emit("Интерфейс $name перезапущен")
				refreshInterfaces()
			} catch (e: Exception) {
				handleError(e)
			}
		}
	}

	fun setInterface(name: String, up: Boolean) {
		val profile = activeProfile() ?: return
		viewModelScope.launch {
			try {
				repo.interfaceAction(profile, name, if (up) "up" else "down")
				messages.emit(if (up) "Интерфейс $name включён" else "Интерфейс $name выключен")
				refreshInterfaces()
			} catch (e: Exception) {
				handleError(e)
			}
		}
	}

	fun setWifi(sectionId: String, ssid: String, password: String?) {
		val profile = activeProfile() ?: return
		viewModelScope.launch {
			try {
				repo.setWifi(profile, sectionId, ssid, password)
				messages.emit("Wi-Fi сохранён")
				refreshRadios()
			} catch (e: Exception) {
				handleError(e)
			}
		}
	}

	fun setGuest(sectionId: String, enabled: Boolean) {
		val profile = activeProfile() ?: return
		viewModelScope.launch {
			try {
				repo.setGuest(profile, sectionId, enabled)
				messages.emit(if (enabled) "Гостевая сеть включена" else "Гостевая сеть выключена")
				refreshRadios()
			} catch (e: Exception) {
				handleError(e)
			}
		}
	}

	fun restartService(name: String) {
		serviceAction(name, "restart")
	}

	fun serviceAction(name: String, action: String) {
		val profile = activeProfile() ?: return
		viewModelScope.launch {
			try {
				val result = repo.serviceAction(profile, name, action)
				val verb = when (action) {
					"start" -> "запущена"
					"stop" -> "остановлена"
					"restart" -> "перезапущена"
					else -> "обновлена"
				}
				if (result.code == 0) messages.emit("Служба $name $verb")
				else messages.emit(result.stderr.ifBlank { "Не удалось выполнить $action для $name" })
				refreshServices()
			} catch (e: Exception) {
				handleError(e)
			}
		}
	}

	fun reboot() {
		val profile = activeProfile() ?: return
		viewModelScope.launch {
			try {
				repo.reboot(profile)
				messages.emit("Команда перезагрузки отправлена")
			} catch (e: Exception) {
				handleError(e)
			}
		}
	}

	fun updateLists() {
		val profile = activeProfile() ?: return
		viewModelScope.launch {
			try {
				val output = repo.updateLists(profile)
				messages.emit(output.lineSequence().firstOrNull().orEmpty().ifBlank { "Списки обновлены" })
			} catch (e: Exception) {
				handleError(e)
			}
		}
	}

	fun backup(uri: Uri) {
		val profile = activeProfile() ?: return
		viewModelScope.launch {
			try {
				val bytes = repo.backup(profile)
				getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
					out.write(bytes)
				}
				messages.emit("Бэкап сохранён")
			} catch (e: Exception) {
				handleError(e)
			}
		}
	}

	fun setBiometric(enabled: Boolean) {
		settings.biometricEnabled = enabled
		biometricEnabled.value = enabled
	}

	fun setTheme(mode: String) {
		settings.themeMode = mode
		themeMode.value = mode
	}

	fun setMonitor(enabled: Boolean) {
		settings.monitorEnabled = enabled
		monitorEnabled.value = enabled
		val ctx = getApplication<Application>()
		if (enabled) MonitorService.start(ctx) else MonitorService.stop(ctx)
	}

	fun setRefreshSeconds(seconds: Int) {
		settings.refreshSeconds = seconds
		refreshSeconds.value = settings.refreshSeconds
	}

	/** Подтянуть настройки, изменённые вне UI (например, кнопкой «Остановить» в уведомлении). */
	fun syncSettings() {
		biometricEnabled.value = settings.biometricEnabled
		themeMode.value = settings.themeMode
		monitorEnabled.value = settings.monitorEnabled
		refreshSeconds.value = settings.refreshSeconds
	}

	private fun <T> load(
		state: MutableStateFlow<UiState<T>>,
		silent: Boolean = false,
		block: suspend (RouterProfile) -> T
	) {
		val profile = activeProfile() ?: run {
			state.value = UiState.Error("Сначала выберите роутер")
			return
		}

		viewModelScope.launch {
			if (!silent || state.value !is UiState.Data) {
				state.value = UiState.Loading
			}
			try {
				state.value = UiState.Data(block(profile))
			} catch (e: SessionExpiredException) {
				state.value = UiState.Error("Сессия истекла — войдите заново")
				sessionExpired.emit(Unit)
			} catch (e: Exception) {
				if (!silent || state.value !is UiState.Data) {
					state.value = UiState.Error(e.userMessage())
				} else {
					messages.emit(e.userMessage())
				}
			}
		}
	}

	private suspend fun handleError(e: Exception) {
		if (e is SessionExpiredException) {
			sessionExpired.emit(Unit)
		}
		messages.emit(e.userMessage())
	}
}
