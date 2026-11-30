package io.github.moseszz007.kokaremote.monitor

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import io.github.moseszz007.kokaremote.KokaApp
import io.github.moseszz007.kokaremote.data.SettingsStore
import io.github.moseszz007.kokaremote.widget.RouterWidgetProvider
import io.github.moseszz007.kokaremote.widget.WidgetPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Фоновый мониторинг WAN с постоянным уведомлением.
 * Проверка раз в 45 секунд; уведомление — только при смене состояния.
 */
class MonitorService : Service() {

	private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
	private var job: Job? = null

	override fun onCreate() {
		super.onCreate()
		AlertNotifier.ensure(this)
		startAsForeground("Мониторинг включён")
	}

	override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
		if (intent?.action == ACTION_STOP) {
			SettingsStore(this).monitorEnabled = false
			stopSelf()
			return START_NOT_STICKY
		}

		if (job == null) {
			job = scope.launch { loop() }
		}

		return START_STICKY
	}

	private suspend fun loop() {
		while (currentCoroutineContext().isActive) {
			try {
				val app = application as? KokaApp
				if (app != null) {
					val repo = app.container.repository
					val profile = repo.routers().firstOrNull { it.id == repo.activeId() }

					if (profile != null) {
						val dashboard = repo.dashboard(profile)
						AlertNotifier.updateWan(this, profile, dashboard.wanUp)

						WidgetPrefs.save(
							context = this,
							name = profile.name,
							wan = if (dashboard.wanUp) (dashboard.wanIp ?: "WAN онлайн") else "WAN нет связи",
							cpu = dashboard.cpuPercent / 100.0,
							memRatio = dashboard.memUsedRatio,
							clients = dashboard.clients,
							online = dashboard.wanUp
						)
						RouterWidgetProvider.updateAll(this)
						startAsForeground(profile.name)
					}
				}
			} catch (_: Exception) {
				// Нет связи/сессии — просто ждём следующий цикл.
			}

			delay(45_000)
		}
	}

	private fun startAsForeground(routerName: String) {
		val notification = AlertNotifier.foreground(this, routerName)
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
			startForeground(
				AlertNotifier.FOREGROUND_ID,
				notification,
				ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
			)
		} else {
			startForeground(AlertNotifier.FOREGROUND_ID, notification)
		}
	}

	override fun onDestroy() {
		job?.cancel()
		scope.cancel()
		super.onDestroy()
	}

	override fun onBind(intent: Intent?): IBinder? = null

	companion object {
		const val ACTION_STOP = "io.github.moseszz007.wrtremote.STOP_MONITOR"

		fun start(context: Context) {
			val intent = Intent(context, MonitorService::class.java)
			try {
				ContextCompat.startForegroundService(context, intent)
			} catch (_: Exception) {
				// На некоторых прошивках запуск FGS из фона запрещён.
			}
		}

		fun stop(context: Context) {
			context.stopService(Intent(context, MonitorService::class.java))
		}

		fun startIfEnabled(context: Context) {
			if (SettingsStore(context).monitorEnabled) start(context)
		}
	}
}
