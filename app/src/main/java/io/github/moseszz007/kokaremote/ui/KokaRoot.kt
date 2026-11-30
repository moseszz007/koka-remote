package io.github.moseszz007.kokaremote.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moseszz007.kokaremote.ui.components.LoadingState
import io.github.moseszz007.kokaremote.ui.theme.KokaTheme

@Composable
fun KokaRoot(vm: MainViewModel) {
	val snackbar = remember { SnackbarHostState() }
	val routers by vm.routers.collectAsStateWithLifecycle()
	val active by vm.activeRouter.collectAsStateWithLifecycle()

	var route by remember { mutableStateOf("routers") }

	LaunchedEffect(vm) {
		vm.messages.collect { snackbar.showSnackbar(it) }
	}

	Box(modifier = Modifier.fillMaxSize()) {
		when (route) {
			"routers" -> RouterListScreen(
				vm = vm,
				routers = routers,
				activeId = active?.id,
				onAdd = { route = "add" },
				onOpen = { profile ->
					vm.selectRouter(profile)
					route = "main"
				}
			)

			"add" -> AddRouterScreen(
				vm = vm,
				onBack = { route = "routers" },
				onSaved = { route = "main" }
			)

			else -> {
				val profile = active
				if (profile == null) {
					LaunchedEffect(Unit) {
						kotlinx.coroutines.delay(1500)
						if (vm.activeRouter.value == null) route = "routers"
					}
					LoadingState()
				} else {
					val mode by vm.themeMode.collectAsStateWithLifecycle()
					KokaTheme(mode = mode, accent = avatarForProfile(profile).color) {
						MainShell(
							vm = vm,
							profile = profile,
							onSwitch = { route = "routers" }
						)
					}
				}
			}
		}

		SnackbarHost(
			hostState = snackbar,
			modifier = Modifier
				.align(Alignment.BottomCenter)
				.navigationBarsPadding()
				.padding(bottom = if (route == "main") 84.dp else 0.dp)
		)
	}
}
