package io.github.moseszz007.kokaremote

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.moseszz007.kokaremote.monitor.MonitorService
import io.github.moseszz007.kokaremote.ui.KokaRoot
import io.github.moseszz007.kokaremote.ui.MainViewModel
import io.github.moseszz007.kokaremote.ui.theme.KokaTheme

class MainActivity : FragmentActivity() {

	private val vm: MainViewModel by viewModels {
		viewModelFactory {
			initializer { MainViewModel(application) }
		}
	}

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		enableEdgeToEdge()
		MonitorService.startIfEnabled(this)

		setContent {
			val mode by vm.themeMode.collectAsState()
			val dark = when (mode) {
				"dark" -> true
				"light" -> false
				else -> isSystemInDarkTheme()
			}
			LaunchedEffect(dark) {
				WindowCompat.getInsetsController(window, window.decorView).apply {
					isAppearanceLightStatusBars = !dark
					isAppearanceLightNavigationBars = !dark
				}
			}
			KokaTheme(mode = mode) {
				KokaRoot(vm)
			}
		}
	}
}
