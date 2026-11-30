package io.github.moseszz007.kokaremote.monitor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.moseszz007.kokaremote.MainActivity
import io.github.moseszz007.kokaremote.R
import io.github.moseszz007.kokaremote.data.RouterProfile

object AlertNotifier {

	const val CHANNEL_ALERTS = "wrt_alerts"
	const val CHANNEL_MONITOR = "wrt_monitor"
	const val FOREGROUND_ID = 1001

	private const val ID_OFFLINE = 2001
	private const val ID_ONLINE = 2002

	fun ensure(context: Context) {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

		val manager = context.getSystemService(NotificationManager::class.java)
		val alerts = NotificationChannel(
			CHANNEL_ALERTS,
			"Состояние интернета",
			NotificationManager.IMPORTANCE_HIGH
		).apply {
			description = "Падение и восстановление интернета на роутере"
			enableVibration(true)
		}

		val monitor = NotificationChannel(
			CHANNEL_MONITOR,
			"Фоновый мониторинг",
			NotificationManager.IMPORTANCE_LOW
		).apply {
			description = "Постоянное уведомление о работе мониторинга"
			setShowBadge(false)
		}

		manager.createNotificationChannel(alerts)
		manager.createNotificationChannel(monitor)
	}

	fun foreground(context: Context, routerName: String = "WRT Remote"): Notification {
		ensure(context)

		val open = PendingIntent.getActivity(
			context,
			10,
			Intent(context, MainActivity::class.java),
			PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
		)

		val stop = PendingIntent.getService(
			context,
			11,
			Intent(context, MonitorService::class.java).setAction(MonitorService.ACTION_STOP),
			PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
		)

		return NotificationCompat.Builder(context, CHANNEL_MONITOR)
			.setSmallIcon(R.drawable.ic_stat_router)
			.setContentTitle("WRT Remote")
			.setContentText("Мониторинг: $routerName")
			.setOngoing(true)
			.setOnlyAlertOnce(true)
			.setContentIntent(open)
			.addAction(0, "Остановить", stop)
			.setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
			.build()
	}

	/** Уведомляет только при смене состояния, чтобы не спамить. */
	fun updateWan(context: Context, router: RouterProfile, online: Boolean) {
		val prefs = context.getSharedPreferences("wrt_monitor", Context.MODE_PRIVATE)
		val key = "wan_${router.id}"
		val known = prefs.contains(key)

		if (!known) {
			prefs.edit().putBoolean(key, online).apply()
			if (!online) notifyWan(context, router.name, false)
			return
		}

		val last = prefs.getBoolean(key, online)
		if (last == online) return

		prefs.edit().putBoolean(key, online).apply()
		notifyWan(context, router.name, online)
	}

	private fun notifyWan(context: Context, routerName: String, online: Boolean) {
		ensure(context)

		if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

		val open = PendingIntent.getActivity(
			context,
			12,
			Intent(context, MainActivity::class.java),
			PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
		)

		val title = if (online) "Интернет восстановлен" else "Интернет пропал"
		val text = if (online) {
			"$routerName снова в сети"
		} else {
			"$routerName: WAN без связи"
		}

		val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
			.setSmallIcon(R.drawable.ic_stat_router)
			.setContentTitle(title)
			.setContentText(text)
			.setStyle(NotificationCompat.BigTextStyle().bigText(text))
			.setAutoCancel(true)
			.setContentIntent(open)
			.setPriority(NotificationCompat.PRIORITY_HIGH)
			.build()

		val manager = NotificationManagerCompat.from(context)
		manager.notify(if (online) ID_ONLINE else ID_OFFLINE, notification)
		manager.cancel(if (online) ID_OFFLINE else ID_ONLINE)
	}
}
