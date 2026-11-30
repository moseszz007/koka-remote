package io.github.moseszz007.kokaremote.ui

import androidx.compose.ui.graphics.Color
import io.github.moseszz007.kokaremote.data.RouterProfile

/** Стиль рисованной мордашки для аватара роутера. */
enum class FaceStyle {
	SMILE, WINK, COOL, GRIN, WOW, CAT, FOX, PANDA, FROG, ALIEN, CYCLOPS, STAR, GRUMPY
}

data class RouterAvatar(
	val id: String,
	val label: String,
	val color: Color,
	val style: FaceStyle
)

val RouterAvatars: List<RouterAvatar> = listOf(
	RouterAvatar("smile", "Улыбка", Color(0xFF7AA2FF), FaceStyle.SMILE),
	RouterAvatar("wink", "Подмигивает", Color(0xFF5EEAD4), FaceStyle.WINK),
	RouterAvatar("cool", "Крутой", Color(0xFFB39CFF), FaceStyle.COOL),
	RouterAvatar("grin", "Весёлый", Color(0xFFFFC24B), FaceStyle.GRIN),
	RouterAvatar("wow", "Удивлён", Color(0xFFF472B6), FaceStyle.WOW),
	RouterAvatar("cat", "Котик", Color(0xFF5CE693), FaceStyle.CAT),
	RouterAvatar("fox", "Лисёнок", Color(0xFFFF9A6B), FaceStyle.FOX),
	RouterAvatar("panda", "Панда", Color(0xFFA9B4C8), FaceStyle.PANDA),
	RouterAvatar("frog", "Лягушонок", Color(0xFF9BE564), FaceStyle.FROG),
	RouterAvatar("alien", "Пришелец", Color(0xFF6EE7B7), FaceStyle.ALIEN),
	RouterAvatar("cyclops", "Циклоп", Color(0xFF38BDF8), FaceStyle.CYCLOPS),
	RouterAvatar("star", "Звезда", Color(0xFFFFD166), FaceStyle.STAR),
	RouterAvatar("grumpy", "Ворчун", Color(0xFFFF8A8A), FaceStyle.GRUMPY)
)

/** Старые id (иконки Material) из версий до 0.2.3. */
private val LegacyAvatarIds = mapOf(
	"wifi" to "smile",
	"router" to "cool",
	"home" to "cat",
	"bolt" to "fox",
	"shield" to "panda",
	"cloud" to "alien",
	"terminal" to "cyclops",
	"star" to "star"
)

/** Если аватар не выбран, цвет стабильно подбирается по имени роутера. */
fun avatarFor(key: String?): RouterAvatar {
	val resolved = key?.let { LegacyAvatarIds[it] ?: it }
	val exact = RouterAvatars.firstOrNull { it.id == resolved }
	if (exact != null) return exact
	val seed = key.orEmpty()
	if (seed.isBlank()) return RouterAvatars.first()
	return RouterAvatars[(seed.hashCode().toLong() and 0x7FFFFFFFL).toInt() % RouterAvatars.size]
}

fun avatarForProfile(profile: RouterProfile): RouterAvatar =
	avatarFor(profile.avatar.ifBlank { profile.name })
