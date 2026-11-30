package io.github.moseszz007.kokaremote.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.moseszz007.kokaremote.ui.theme.KokaGreenColor
import io.github.moseszz007.kokaremote.ui.theme.KokaRedColor
import io.github.moseszz007.kokaremote.ui.theme.kokaGreen
import io.github.moseszz007.kokaremote.ui.theme.kokaRed

@Composable
fun KokaCard(
	modifier: Modifier = Modifier,
	onClick: (() -> Unit)? = null,
	content: @Composable ColumnScope.() -> Unit
) {
	val clickable = if (onClick != null) Modifier.clickable { onClick() } else Modifier
	Card(
		modifier = modifier.then(clickable),
		colors = CardDefaults.cardColors(
			containerColor = MaterialTheme.colorScheme.surface,
			contentColor = MaterialTheme.colorScheme.onSurface
		),
		border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
		shape = MaterialTheme.shapes.large
	) {
		Column(
			modifier = Modifier.padding(16.dp),
			content = content
		)
	}
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
	Row(
		modifier = modifier.fillMaxWidth(),
		verticalAlignment = Alignment.CenterVertically
	) {
		Box(
			modifier = Modifier
				.size(7.dp)
				.background(MaterialTheme.colorScheme.primary, CircleShape)
		)
		Spacer(Modifier.width(8.dp))
		Text(
			text = text.uppercase(),
			style = MaterialTheme.typography.labelSmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
	}
}

@Composable
fun StatusPill(
	online: Boolean,
	textOn: String = "онлайн",
	textOff: String = "нет связи",
	modifier: Modifier = Modifier,
	tint: Color? = null
) {
	val color = tint ?: if (online) kokaGreen() else kokaRed()
	val dotAlpha = if (online) {
		val transition = rememberInfiniteTransition(label = "status-dot")
		val pulse by transition.animateFloat(
			initialValue = 0.45f,
			targetValue = 1f,
			animationSpec = infiniteRepeatable(
				animation = tween(1600),
				repeatMode = RepeatMode.Reverse
			),
			label = "dot-alpha"
		)
		pulse
	} else {
		1f
	}
	Row(
		modifier = modifier
			.background(color.copy(alpha = 0.14f), CircleShape)
			.padding(horizontal = 10.dp, vertical = 4.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Box(
			modifier = Modifier
				.size(7.dp)
				.background(color.copy(alpha = dotAlpha), CircleShape)
		)
		Spacer(Modifier.width(6.dp))
		Text(
			text = if (online) textOn else textOff,
			style = MaterialTheme.typography.labelSmall,
			color = color,
			maxLines = 1
		)
	}
}

/** Переключатель с контрастным треком: виден и на тёмной, и на светлой теме. */
@Composable
fun KokaSwitch(
	checked: Boolean,
	onCheckedChange: ((Boolean) -> Unit)?,
	modifier: Modifier = Modifier,
	enabled: Boolean = true
) {
	Switch(
		checked = checked,
		onCheckedChange = onCheckedChange,
		modifier = modifier,
		enabled = enabled,
		colors = SwitchDefaults.colors(
			checkedThumbColor = Color.White,
			checkedTrackColor = MaterialTheme.colorScheme.primary,
			checkedBorderColor = MaterialTheme.colorScheme.primary,
			checkedIconColor = MaterialTheme.colorScheme.primary,
			uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
			uncheckedTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f),
			uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.70f),
			uncheckedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
			disabledUncheckedTrackColor = MaterialTheme.colorScheme.outlineVariant,
			disabledUncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
			disabledUncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
		)
	)
}

@Composable
fun LabelValue(label: String, value: String, mono: Boolean = true) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(vertical = 3.dp),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.Top
	) {
		Text(
			text = label,
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
		Spacer(Modifier.width(12.dp))
		Text(
			text = value,
			style = if (mono) MaterialTheme.typography.bodySmall.copy(
				fontFamily = FontFamily.Monospace,
				fontWeight = FontWeight.SemiBold
			) else MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.onSurface,
			modifier = Modifier.weight(1f),
			textAlign = TextAlign.End,
			maxLines = 2,
			overflow = TextOverflow.Ellipsis
		)
	}
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
	Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
		CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
	}
}

@Composable
fun ErrorState(message: String, onRetry: (() -> Unit)? = null, modifier: Modifier = Modifier) {
	Column(
		modifier = modifier
			.fillMaxWidth()
			.padding(24.dp),
		horizontalAlignment = Alignment.CenterHorizontally
	) {
		Text(
			text = message,
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.error
		)
		if (onRetry != null) {
			Spacer(Modifier.height(12.dp))
			Button(onClick = onRetry) { Text("Повторить") }
		}
	}
}

@Composable
fun EmptyState(title: String, text: String? = null, modifier: Modifier = Modifier) {
	Column(
		modifier = modifier
			.fillMaxWidth()
			.padding(28.dp),
		horizontalAlignment = Alignment.CenterHorizontally
	) {
		Text(
			text = title,
			style = MaterialTheme.typography.titleMedium,
			color = MaterialTheme.colorScheme.onSurface
		)
		if (text != null) {
			Spacer(Modifier.height(6.dp))
			Text(
				text = text,
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
	}
}

@Composable
fun ConfirmDialog(
	title: String,
	text: String,
	confirmLabel: String = "Подтвердить",
	danger: Boolean = false,
	onConfirm: () -> Unit,
	onDismiss: () -> Unit
) {
	AlertDialog(
		onDismissRequest = onDismiss,
		title = { Text(title) },
		text = { Text(text) },
		confirmButton = {
			Button(
				onClick = {
					onConfirm()
					onDismiss()
				},
				colors = androidx.compose.material3.ButtonDefaults.buttonColors(
					containerColor = if (danger) MaterialTheme.colorScheme.error
					else MaterialTheme.colorScheme.primary
				)
			) { Text(confirmLabel) }
		},
		dismissButton = {
			TextButton(onClick = onDismiss) { Text("Отмена") }
		}
	)
}

fun formatUptime(seconds: Long): String {
	if (seconds <= 0) return "—"
	val d = seconds / 86400
	val h = (seconds % 86400) / 3600
	val m = (seconds % 3600) / 60
	return buildString {
		if (d > 0) append("${d}д ")
		if (h > 0 || d > 0) append("${h}ч ")
		append("${m}м")
	}
}

fun formatBytes(value: Long): String {
	if (value <= 0) return "0 Б"
	val units = listOf("Б", "КБ", "МБ", "ГБ", "ТБ")
	var v = value.toDouble()
	var i = 0
	while (v >= 1024 && i < units.lastIndex) {
		v /= 1024
		i++
	}
	return if (i == 0) "${value} ${units[i]}" else "%.1f %s".format(v, units[i])
}

fun tintFor(online: Boolean): Color = if (online) KokaGreenColor else KokaRedColor
