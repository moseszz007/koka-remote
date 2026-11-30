package io.github.moseszz007.kokaremote.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val KokaBlue = Color(0xFF7AA2FF)
private val KokaTeal = Color(0xFF5EEAD4)
private val KokaViolet = Color(0xFFB39CFF)
private val KokaGreen = Color(0xFF5CE693)
private val KokaRed = Color(0xFFFF6B6B)
private val KokaAmber = Color(0xFFFFB020)

private val DarkColors = darkColorScheme(
	primary = KokaBlue,
	onPrimary = Color(0xFF07101F),
	primaryContainer = Color(0xFF1B2C4D),
	onPrimaryContainer = Color(0xFFDCE6FF),
	secondary = KokaTeal,
	onSecondary = Color(0xFF04201C),
	tertiary = KokaViolet,
	background = Color(0xFF0B1220),
	onBackground = Color(0xFFE8EEFB),
	surface = Color(0xFF111C2F),
	onSurface = Color(0xFFE8EEFB),
	surfaceVariant = Color(0xFF16233A),
	onSurfaceVariant = Color(0xFF93A6C4),
	outline = Color(0xFF26344B),
	outlineVariant = Color(0xFF1C2940),
	error = KokaRed,
	onError = Color(0xFF2A0808),
	errorContainer = Color(0xFF4A1515),
	onErrorContainer = Color(0xFFFFD9D9)
)

private val LightColors = lightColorScheme(
	primary = Color(0xFF3F6FE0),
	onPrimary = Color.White,
	primaryContainer = Color(0xFFDCE6FF),
	onPrimaryContainer = Color(0xFF0B2450),
	secondary = Color(0xFF0F766E),
	onSecondary = Color.White,
	tertiary = Color(0xFF6D4FD8),
	background = Color(0xFFF4F7FD),
	onBackground = Color(0xFF101B2E),
	surface = Color.White,
	onSurface = Color(0xFF101B2E),
	surfaceVariant = Color(0xFFE7EDFA),
	onSurfaceVariant = Color(0xFF4C5C78),
	outline = Color(0xFFBFCCE3),
	outlineVariant = Color(0xFFD8E1F0),
	error = Color(0xFFC62828),
	onError = Color.White
)

private val KokaTypography = Typography(
	headlineSmall = TextStyle(
		fontFamily = FontFamily.SansSerif,
		fontWeight = FontWeight.Bold,
		fontSize = 22.sp,
		letterSpacing = (-0.2).sp
	),
	titleLarge = TextStyle(
		fontFamily = FontFamily.SansSerif,
		fontWeight = FontWeight.Bold,
		fontSize = 19.sp
	),
	titleMedium = TextStyle(
		fontFamily = FontFamily.SansSerif,
		fontWeight = FontWeight.SemiBold,
		fontSize = 16.sp
	),
	bodyMedium = TextStyle(
		fontFamily = FontFamily.SansSerif,
		fontSize = 14.sp,
		lineHeight = 20.sp
	),
	bodySmall = TextStyle(
		fontFamily = FontFamily.SansSerif,
		fontSize = 12.5.sp,
		lineHeight = 18.sp
	),
	labelSmall = TextStyle(
		fontFamily = FontFamily.Monospace,
		fontWeight = FontWeight.Bold,
		fontSize = 10.5.sp,
		letterSpacing = 0.6.sp
	),
	labelMedium = TextStyle(
		fontFamily = FontFamily.Monospace,
		fontWeight = FontWeight.SemiBold,
		fontSize = 12.sp,
		letterSpacing = 0.2.sp
	)
)

private val KokaShapes = Shapes(
	extraSmall = RoundedCornerShape(8.dp),
	small = RoundedCornerShape(10.dp),
	medium = RoundedCornerShape(14.dp),
	large = RoundedCornerShape(18.dp),
	extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun KokaTheme(mode: String, accent: Color? = null, content: @Composable () -> Unit) {
	val dark = when (mode) {
		"dark" -> true
		"light" -> false
		else -> isSystemInDarkTheme()
	}

	val base = if (dark) DarkColors else LightColors
	val scheme = if (accent == null) {
		base
	} else {
		// В светлой теме затемняем акцент, чтобы текст/иконки читались.
		val primary = if (dark) accent else lerp(accent, Color(0xFF0B1220), 0.45f)
		base.copy(
			primary = primary,
			onPrimary = if (primary.luminance() > 0.6f) Color(0xFF07101F) else Color.White,
			primaryContainer = primary.copy(alpha = 0.18f).compositeOver(base.surface),
			onPrimaryContainer = base.onSurface
		)
	}

	MaterialTheme(
		colorScheme = scheme,
		typography = KokaTypography,
		shapes = KokaShapes,
		content = content
	)
}

/** Светлая ли сейчас тема (учитывает ручной выбор, а не только систему). */
@Composable
fun kokaIsLight(): Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f

@Composable
fun kokaGreen(): Color = if (kokaIsLight()) Color(0xFF0E7C45) else KokaGreen

@Composable
fun kokaRed(): Color = if (kokaIsLight()) Color(0xFFC62828) else KokaRed

@Composable
fun kokaAmber(): Color = if (kokaIsLight()) Color(0xFFB26A00) else KokaAmber

val KokaGreenColor = KokaGreen
val KokaRedColor = KokaRed
val KokaAmberColor = KokaAmber
