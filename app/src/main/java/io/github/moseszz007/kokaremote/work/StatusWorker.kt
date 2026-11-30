package io.github.moseszz007.kokaremote.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.moseszz007.kokaremote.KokaApp
import io.github.moseszz007.kokaremote.data.SettingsStore
import io.github.moseszz007.kokaremote.data.userMessage
import io.github.moseszz007.kokaremote.monitor.AlertNotifier
import io.github.moseszz007.kokaremote.widget.RouterWidgetProvider
import io.github.moseszz007.kokaremote.widget.WidgetPrefs
import java.util.concurrent.TimeUnit

class StatusWorker(
	appContext: Context,
	params: WorkerParameters
) : CoroutineWorker(appContext, params) {

	override suspend fun doWork(): Result {
		val app = applicationContext as? KokaApp ?: return Result.success()
		val repo = app.container.repository
		val profile = repo.routers().firstOrNull { it.id == repo.activeId() }
			?: return Result.success()

		return try {
			val dashboard = repo.dashboard(profile)
			WidgetPrefs.save(
				context = applicationContext,
				name = profile.name,
				wan = if (dashboard.wanUp) (dashboard.wanIp ?: "WAN онлайн") else "WAN нет связи",
				cpu = dashboard.cpuPercent / 100.0,
				memRatio = dashboard.memUsedRatio,
				clients = dashboard.clients,
				online = dashboard.wanUp
			)
			RouterWidgetProvider.updateAll(applicationContext)
			if (SettingsStore(applicationContext).monitorEnabled) {
				AlertNotifier.updateWan(applicationContext, profile, dashboard.wanUp)
			}
			Result.success()
		} catch (e: Exception) {
			WidgetPrefs.saveError(applicationContext, e.userMessage())
			RouterWidgetProvider.updateAll(applicationContext)
			Result.success()
		}
	}

	companion object {
		private const val PERIODIC = "koka-status-periodic"
		private const val ONCE = "koka-status-once"

		private fun constraints() = Constraints.Builder()
			.setRequiredNetworkType(NetworkType.CONNECTED)
			.build()

		fun schedule(context: Context) {
			val request = PeriodicWorkRequestBuilder<StatusWorker>(15, TimeUnit.MINUTES)
				.setConstraints(constraints())
				.build()

			WorkManager.getInstance(context).enqueueUniquePeriodicWork(
				PERIODIC,
				ExistingPeriodicWorkPolicy.KEEP,
				request
			)
		}

		fun enqueueOnce(context: Context) {
			val request = OneTimeWorkRequestBuilder<StatusWorker>()
				.setConstraints(constraints())
				.build()

			WorkManager.getInstance(context).enqueueUniqueWork(
				ONCE,
				androidx.work.ExistingWorkPolicy.REPLACE,
				request
			)
		}
	}
}
