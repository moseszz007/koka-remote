package io.github.moseszz007.kokaremote.util

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricGate {

	fun available(context: Context): Boolean {
		val manager = BiometricManager.from(context)
		return manager.canAuthenticate(
			BiometricManager.Authenticators.BIOMETRIC_STRONG or
				BiometricManager.Authenticators.BIOMETRIC_WEAK
		) == BiometricManager.BIOMETRIC_SUCCESS
	}

	fun authenticate(
		activity: FragmentActivity,
		title: String = "Koka Remote",
		subtitle: String = "Подтвердите доступ к роутеру",
		onSuccess: () -> Unit,
		onError: (String) -> Unit
	) {
		val executor = ContextCompat.getMainExecutor(activity)
		val prompt = BiometricPrompt(
			activity,
			executor,
			object : BiometricPrompt.AuthenticationCallback() {
				override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
					onSuccess()
				}

				override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
					onError(errString.toString())
				}
			}
		)

		val info = BiometricPrompt.PromptInfo.Builder()
			.setTitle(title)
			.setSubtitle(subtitle)
			.setNegativeButtonText("Отмена")
			.setAllowedAuthenticators(
				BiometricManager.Authenticators.BIOMETRIC_STRONG or
					BiometricManager.Authenticators.BIOMETRIC_WEAK
			)
			.build()

		prompt.authenticate(info)
	}
}
