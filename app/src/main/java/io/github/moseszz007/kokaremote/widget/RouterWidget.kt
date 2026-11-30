package io.github.moseszz007.kokaremote.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import io.github.moseszz007.kokaremote.MainActivity
import io.github.moseszz007.kokaremote.R
import io.github.moseszz007.kokaremote.work.StatusWorker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WidgetData(
	val name: String,
	val wan: String,
	val metrics: String,
	val updated: String,
	val online: Boolean
)

object WidgetPrefs {
	private const val FILE = "koka_widget"

	fun save(
		context: Context,
		name: String,
		wan: String,
		cpu: Double,
		memRatio: Float,
		clients: Int?,
		online: Boolean
	) {
		val metrics = buildString {
			append("CPU ")
			append("%.0f".format(Locale.US, cpu * 100))
			append("% · RAM ")
			append("%.0f".format(Locale.US, memRatio * 100))
			append("%")
			if (clients != null) {
				append(" · ")
				append(clients)
				append(" кл.")
			}
		}

		context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
			.putString("name", name)
			.putString("wan", wan)
			.putString("metrics", metrics)
			.putString("updated", "обновлено " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()))
			.putBoolean("online", online)
			.apply()
	}

	fun saveError(context: Context, message: String) {
		context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
			.putBoolean("online", false)
			.putString("updated", message.take(46))
			.apply()
	}

	fun read(context: Context): WidgetData {
		val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
		return WidgetData(
			name = p.getString("name", null) ?: "Koka Remote",
			wan = p.getString("wan", null) ?: "WAN —",
			metrics = p.getString("metrics", null) ?: "CPU — · RAM —",
			updated = p.getString("updated", null) ?: "нет данных",
			online = p.getBoolean("online", false)
		)
	}
}

class RouterWidgetProvider : AppWidgetProvider() {

	override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
		appWidgetIds.forEach { id -> render(context, appWidgetManager, id) }
		StatusWorker.enqueueOnce(context)
	}

	override fun onReceive(context: Context, intent: Intent) {
		super.onReceive(context, intent)
		if (intent.action == ACTION_REFRESH) {
			StatusWorker.enqueueOnce(context)
			updateAll(context)
		}
	}

	companion object {
		const val ACTION_REFRESH = "io.github.moseszz007.kokaremote.REFRESH"

		fun updateAll(context: Context) {
			val manager = AppWidgetManager.getInstance(context)
			val ids = manager.getAppWidgetIds(ComponentName(context, RouterWidgetProvider::class.java))
			ids.forEach { id -> render(context, manager, id) }
		}

		private fun render(context: Context, manager: AppWidgetManager, id: Int) {
			val data = WidgetPrefs.read(context)
			val views = RemoteViews(context.packageName, R.layout.widget_router)

			views.setTextViewText(R.id.widget_name, data.name)
			views.setTextViewText(R.id.widget_wan, data.wan)
			views.setTextViewText(R.id.widget_metrics, data.metrics)
			views.setTextViewText(R.id.widget_updated, data.updated)
			views.setTextViewText(R.id.widget_state, if (data.online) "онлайн" else "нет связи")
			views.setTextColor(
				R.id.widget_state,
				if (data.online) context.getColor(R.color.koka_good) else context.getColor(R.color.koka_bad)
			)

			val open = PendingIntent.getActivity(
				context,
				1,
				Intent(context, MainActivity::class.java),
				PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
			)
			views.setOnClickPendingIntent(R.id.widget_name, open)
			views.setOnClickPendingIntent(R.id.widget_wan, open)

			val refresh = PendingIntent.getBroadcast(
				context,
				2,
				Intent(context, RouterWidgetProvider::class.java).setAction(ACTION_REFRESH),
				PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
			)
			views.setOnClickPendingIntent(R.id.widget_updated, refresh)

			manager.updateAppWidget(id, views)
		}
	}
}
