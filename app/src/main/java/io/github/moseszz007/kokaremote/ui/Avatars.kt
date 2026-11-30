package io.github.moseszz007.kokaremote.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.moseszz007.kokaremote.data.RouterProfile

/** Готовый набор аватаров для профилей роутеров. */
data class RouterAvatar(
	val id: String,
	val label: String,
	val color: Color,
	val icon: ImageVector
)

val RouterAvatars: List<RouterAvatar> = listOf(
	RouterAvatar("wifi", "Wi-Fi", Color(0xFF38BDF8), Icons.Outlined.Wifi),
	RouterAvatar("router", "Роутер", Color(0xFF7AA2FF), Icons.Outlined.Router),
	RouterAvatar("home", "Дом", Color(0xFF5EEAD4), Icons.Outlined.Home),
	RouterAvatar("bolt", "Скорость", Color(0xFFFFB020), Icons.Outlined.Bolt),
	RouterAvatar("shield", "Защита", Color(0xFF5CE693), Icons.Outlined.Shield),
	RouterAvatar("cloud", "Облако", Color(0xFFB39CFF), Icons.Outlined.Cloud),
	RouterAvatar("terminal", "Терминал", Color(0xFFFF6B6B), Icons.Outlined.Terminal),
	RouterAvatar("star", "Избранный", Color(0xFFF472B6), Icons.Outlined.Star)
)

/** Если аватар не выбран, цвет стабильно подбирается по имени роутера. */
fun avatarFor(key: String?): RouterAvatar {
	val exact = RouterAvatars.firstOrNull { it.id == key }
	if (exact != null) return exact
	val seed = key.orEmpty()
	if (seed.isBlank()) return RouterAvatars.first()
	return RouterAvatars[(seed.hashCode().toLong() and 0x7FFFFFFFL).toInt() % RouterAvatars.size]
}

fun avatarForProfile(profile: RouterProfile): RouterAvatar =
	avatarFor(profile.avatar.ifBlank { profile.name })
