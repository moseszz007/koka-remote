package io.github.moseszz007.kokaremote.ui

import androidx.compose.ui.graphics.Color
import io.github.moseszz007.kokaremote.data.RouterProfile

/** Животное-аватар роутера в стиле темы Koka. */
enum class AnimalStyle {
	CAT, FOX, PANDA, BUNNY, BEAR, OWL, FROG, RACCOON, TIGER, PENGUIN, DOG, KOALA
}

data class RouterAvatar(
	val id: String,
	val label: String,
	val color: Color,
	val style: AnimalStyle
)

val RouterAvatars: List<RouterAvatar> = listOf(
	RouterAvatar("cat", "Котик", Color(0xFF5CE693), AnimalStyle.CAT),
	RouterAvatar("fox", "Лисёнок", Color(0xFFFF9A6B), AnimalStyle.FOX),
	RouterAvatar("panda", "Панда", Color(0xFFA9B4C8), AnimalStyle.PANDA),
	RouterAvatar("bunny", "Зайчик", Color(0xFFF9A8D4), AnimalStyle.BUNNY),
	RouterAvatar("bear", "Мишка", Color(0xFFE7B98A), AnimalStyle.BEAR),
	RouterAvatar("owl", "Сова", Color(0xFFB39CFF), AnimalStyle.OWL),
	RouterAvatar("frog", "Лягушонок", Color(0xFF9BE564), AnimalStyle.FROG),
	RouterAvatar("raccoon", "Енот", Color(0xFF94A3B8), AnimalStyle.RACCOON),
	RouterAvatar("tiger", "Тигрёнок", Color(0xFFFFB020), AnimalStyle.TIGER),
	RouterAvatar("penguin", "Пингвин", Color(0xFF7DD3FC), AnimalStyle.PENGUIN),
	RouterAvatar("dog", "Пёсик", Color(0xFFF2C078), AnimalStyle.DOG),
	RouterAvatar("koala", "Коала", Color(0xFFB7C4D8), AnimalStyle.KOALA)
)

/** Старые id из версий 0.2.2 и 0.2.3. */
private val LegacyAvatarIds = mapOf(
	// 0.2.2: иконки Material
	"wifi" to "fox",
	"router" to "panda",
	"home" to "bunny",
	"bolt" to "tiger",
	"shield" to "koala",
	"cloud" to "owl",
	"terminal" to "raccoon",
	"star" to "penguin",
	// 0.2.3: человеческие мордашки
	"smile" to "cat",
	"wink" to "fox",
	"cool" to "panda",
	"grin" to "tiger",
	"wow" to "owl",
	"alien" to "penguin",
	"cyclops" to "owl",
	"grumpy" to "bear"
)

/** Если аватар не выбран, животное стабильно подбирается по имени роутера. */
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
