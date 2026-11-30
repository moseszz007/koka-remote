package io.github.moseszz007.kokaremote

import android.app.Application
import android.content.Context
import io.github.moseszz007.kokaremote.data.RouterRepository
import io.github.moseszz007.kokaremote.data.SecureStore
import io.github.moseszz007.kokaremote.data.SettingsStore
import io.github.moseszz007.kokaremote.work.StatusWorker

class KokaApp : Application() {

	lateinit var container: AppContainer
		private set

	override fun onCreate() {
		super.onCreate()
		container = AppContainer(this)
		StatusWorker.schedule(this)
	}
}

class AppContainer(context: Context) {
	val secureStore = SecureStore(context)
	val settings = SettingsStore(context)
	val repository = RouterRepository(context, secureStore)
}
