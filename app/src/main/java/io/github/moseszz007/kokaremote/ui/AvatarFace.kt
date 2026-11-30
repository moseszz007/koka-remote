package io.github.moseszz007.kokaremote.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp

/**
 * Рисованные животные-аватары в стиле Koka.
 * Координаты заданы в сетке 0..100 и масштабируются под размер Canvas.
 */
@Composable
fun RouterAvatarArt(avatar: RouterAvatar, modifier: Modifier = Modifier) {
	Canvas(modifier) {
		val s = size.minDimension
		val u = s / 100f
		val cx = size.width / 2f
		val cy = size.height / 2f
		val scope = this

		val ink = Color(0xFF15253D)
		val paper = Color(0xFFFFF8EC)
		val pink = Color(0xFFFF8FA3)
		val orange = Color(0xFFFF9F1C)
		val dark = lerp(avatar.color, ink, 0.32f)
		val light = lerp(avatar.color, Color.White, 0.42f)

		fun p(x: Float, y: Float) = Offset(cx + (x - 50f) * u, cy + (y - 50f) * u)
		fun d(v: Float) = v * u

		drawCircle(
			brush = Brush.linearGradient(
				colors = listOf(
					lerp(avatar.color, Color.White, 0.24f),
					avatar.color,
					lerp(avatar.color, Color(0xFF0B1220), 0.16f)
				),
				start = Offset(cx - s / 2f, cy - s / 2f),
				end = Offset(cx + s / 2f, cy + s / 2f)
			),
			radius = s / 2f,
			center = Offset(cx, cy)
		)
		drawCircle(
			color = Color.White.copy(alpha = 0.16f),
			radius = s * 0.34f,
			center = Offset(cx - s * 0.10f, cy - s * 0.12f)
		)

		fun eye(x: Float, y: Float, r: Float = 4.4f) {
			scope.drawCircle(ink, d(r), p(x, y))
			scope.drawCircle(Color.White.copy(alpha = 0.82f), d(r * 0.34f), p(x - r * 0.32f, y - r * 0.34f))
		}

		fun arc(
			x: Float,
			y: Float,
			w: Float,
			h: Float,
			start: Float = 20f,
			sweep: Float = 140f,
			stroke: Float = 4.5f,
			color: Color = ink
		) {
			scope.drawArc(
				color = color,
				startAngle = start,
				sweepAngle = sweep,
				useCenter = false,
				topLeft = p(x - w / 2f, y - h / 2f),
				size = Size(d(w), d(h)),
				style = Stroke(width = d(stroke), cap = StrokeCap.Round)
			)
		}

		fun mouth(x: Float = 50f, y: Float = 52f, w: Float = 30f, h: Float = 26f) =
			arc(x, y, w, h, 20f, 140f, 4.5f)

		fun triangle(ax: Float, ay: Float, bx: Float, by: Float, cx0: Float, cy0: Float, color: Color = ink) {
			val path = Path().apply {
				val a = p(ax, ay)
				moveTo(a.x, a.y)
				val b = p(bx, by)
				lineTo(b.x, b.y)
				val c = p(cx0, cy0)
				lineTo(c.x, c.y)
				close()
			}
			scope.drawPath(path, color)
		}

		fun oval(x: Float, y: Float, w: Float, h: Float, color: Color = ink) {
			scope.drawOval(color, topLeft = p(x, y), size = Size(d(w), d(h)))
		}

		fun roundedRect(x: Float, y: Float, w: Float, h: Float, radius: Float, color: Color) {
			scope.drawRoundRect(
				color = color,
				topLeft = p(x, y),
				size = Size(d(w), d(h)),
				cornerRadius = CornerRadius(d(radius))
			)
		}

		fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float = 3f, color: Color = ink) {
			scope.drawLine(color, p(x1, y1), p(x2, y2), d(width), StrokeCap.Round)
		}

		fun blush(x: Float, y: Float) {
			scope.drawCircle(pink.copy(alpha = 0.35f), d(4.5f), p(x, y))
		}

		when (avatar.style) {
			AnimalStyle.CAT -> {
				triangle(22f, 30f, 31f, 12f, 45f, 27f)
				triangle(78f, 30f, 69f, 12f, 55f, 27f)
				triangle(28f, 26f, 32f, 18f, 39f, 25f, pink.copy(alpha = 0.75f))
				triangle(72f, 26f, 68f, 18f, 61f, 25f, pink.copy(alpha = 0.75f))
				blush(27f, 58f)
				blush(73f, 58f)
				eye(37f, 46f)
				eye(63f, 46f)
				triangle(46f, 55f, 54f, 55f, 50f, 60f, pink)
				arc(45f, 64f, 9f, 7f, 20f, 140f, 2.6f)
				arc(55f, 64f, 9f, 7f, 20f, 140f, 2.6f)
				line(30f, 55f, 18f, 52f, 2f, ink.copy(alpha = 0.7f))
				line(30f, 59f, 18f, 61f, 2f, ink.copy(alpha = 0.7f))
				line(70f, 55f, 82f, 52f, 2f, ink.copy(alpha = 0.7f))
				line(70f, 59f, 82f, 61f, 2f, ink.copy(alpha = 0.7f))
			}

			AnimalStyle.FOX -> {
				triangle(22f, 32f, 30f, 13f, 46f, 28f)
				triangle(78f, 32f, 70f, 13f, 54f, 28f)
				triangle(28f, 27f, 31f, 19f, 40f, 26f, pink.copy(alpha = 0.7f))
				triangle(72f, 27f, 69f, 19f, 60f, 26f, pink.copy(alpha = 0.7f))
				eye(36f, 45f)
				eye(64f, 45f)
				oval(36f, 52f, 28f, 20f, paper.copy(alpha = 0.95f))
				drawCircle(ink, d(3.2f), p(50f, 58f))
				arc(50f, 63f, 12f, 8f, 20f, 140f, 2.6f)
				blush(26f, 57f)
				blush(74f, 57f)
			}

			AnimalStyle.PANDA -> {
				drawCircle(ink, d(11f), p(28f, 26f))
				drawCircle(ink, d(11f), p(72f, 26f))
				oval(28f, 36f, 20f, 17f)
				oval(52f, 36f, 20f, 17f)
				drawCircle(Color.White, d(4.2f), p(38f, 44f))
				drawCircle(Color.White, d(4.2f), p(62f, 44f))
				drawCircle(ink, d(2.2f), p(38f, 44f))
				drawCircle(ink, d(2.2f), p(62f, 44f))
				oval(46f, 57f, 8f, 5f)
				arc(50f, 64f, 10f, 7f, 20f, 140f, 2.4f)
			}

			AnimalStyle.BUNNY -> {
				oval(31f, 6f, 13f, 35f, paper)
				oval(56f, 6f, 13f, 35f, paper)
				oval(34f, 11f, 7f, 24f, pink.copy(alpha = 0.8f))
				oval(59f, 11f, 7f, 24f, pink.copy(alpha = 0.8f))
				blush(28f, 57f)
				blush(72f, 57f)
				eye(39f, 50f)
				eye(61f, 50f)
				triangle(47f, 56f, 53f, 56f, 50f, 60f, pink)
				arc(46f, 64f, 8f, 6f, 20f, 140f, 2.4f)
				arc(54f, 64f, 8f, 6f, 20f, 140f, 2.4f)
				roundedRect(47f, 65f, 3f, 5f, 1f, paper)
				roundedRect(50f, 65f, 3f, 5f, 1f, paper)
				line(31f, 58f, 19f, 55f, 1.8f, ink.copy(alpha = 0.55f))
				line(31f, 62f, 19f, 64f, 1.8f, ink.copy(alpha = 0.55f))
				line(69f, 58f, 81f, 55f, 1.8f, ink.copy(alpha = 0.55f))
				line(69f, 62f, 81f, 64f, 1.8f, ink.copy(alpha = 0.55f))
			}

			AnimalStyle.BEAR -> {
				drawCircle(lerp(avatar.color, ink, 0.22f), d(11f), p(28f, 25f))
				drawCircle(lerp(avatar.color, ink, 0.22f), d(11f), p(72f, 25f))
				drawCircle(light, d(6f), p(28f, 25f))
				drawCircle(light, d(6f), p(72f, 25f))
				eye(38f, 45f)
				eye(62f, 45f)
				oval(36f, 52f, 28f, 20f, paper.copy(alpha = 0.95f))
				oval(46f, 56f, 8f, 5f)
				arc(50f, 64f, 10f, 7f, 20f, 140f, 2.4f)
				blush(27f, 57f)
				blush(73f, 57f)
			}

			AnimalStyle.OWL -> {
				triangle(20f, 30f, 29f, 8f, 41f, 26f, dark)
				triangle(80f, 30f, 71f, 8f, 59f, 26f, dark)
				drawCircle(paper, d(14f), p(33f, 43f))
				drawCircle(paper, d(14f), p(67f, 43f))
				drawCircle(ink, d(6.5f), p(34f, 44f))
				drawCircle(ink, d(6.5f), p(66f, 44f))
				drawCircle(Color.White.copy(alpha = 0.85f), d(2.6f), p(32f, 41f))
				drawCircle(Color.White.copy(alpha = 0.85f), d(2.6f), p(64f, 41f))
				triangle(44f, 56f, 56f, 56f, 50f, 67f, orange)
				arc(50f, 74f, 16f, 8f, 20f, 140f, 2.4f)
			}

			AnimalStyle.FROG -> {
				drawCircle(paper, d(11f), p(32f, 35f))
				drawCircle(paper, d(11f), p(68f, 35f))
				drawCircle(ink, d(4.6f), p(32f, 35f))
				drawCircle(ink, d(4.6f), p(68f, 35f))
				drawCircle(Color.White.copy(alpha = 0.7f), d(1.6f), p(30f, 33f))
				drawCircle(Color.White.copy(alpha = 0.7f), d(1.6f), p(66f, 33f))
				arc(50f, 48f, 44f, 36f, 15f, 150f, 4.5f)
				drawCircle(ink.copy(alpha = 0.7f), d(1.6f), p(46f, 52f))
				drawCircle(ink.copy(alpha = 0.7f), d(1.6f), p(54f, 52f))
				blush(24f, 60f)
				blush(76f, 60f)
			}

			AnimalStyle.RACCOON -> {
				drawCircle(dark, d(10f), p(27f, 26f))
				drawCircle(dark, d(10f), p(73f, 26f))
				drawCircle(light, d(5f), p(27f, 26f))
				drawCircle(light, d(5f), p(73f, 26f))
				roundedRect(22f, 36f, 56f, 18f, 9f, dark)
				drawCircle(Color.White, d(4.5f), p(37f, 45f))
				drawCircle(Color.White, d(4.5f), p(63f, 45f))
				drawCircle(ink, d(2.4f), p(37f, 45f))
				drawCircle(ink, d(2.4f), p(63f, 45f))
				oval(38f, 56f, 24f, 16f, paper.copy(alpha = 0.95f))
				oval(47f, 59f, 6f, 4f)
				arc(50f, 65f, 10f, 7f, 20f, 140f, 2.4f)
			}

			AnimalStyle.TIGER -> {
				drawCircle(dark, d(10f), p(28f, 25f))
				drawCircle(dark, d(10f), p(72f, 25f))
				drawCircle(light, d(5f), p(28f, 25f))
				drawCircle(light, d(5f), p(72f, 25f))
				line(44f, 26f, 44f, 34f, 2.6f)
				line(50f, 23f, 50f, 33f, 2.6f)
				line(56f, 26f, 56f, 34f, 2.6f)
				line(28f, 43f, 18f, 39f, 2.4f)
				line(28f, 48f, 17f, 48f, 2.4f)
				line(28f, 53f, 18f, 57f, 2.4f)
				line(72f, 43f, 82f, 39f, 2.4f)
				line(72f, 48f, 83f, 48f, 2.4f)
				line(72f, 53f, 82f, 57f, 2.4f)
				eye(39f, 46f)
				eye(61f, 46f)
				oval(36f, 54f, 28f, 17f, paper.copy(alpha = 0.95f))
				oval(46f, 57f, 8f, 5f, ink)
				arc(50f, 64f, 10f, 7f, 20f, 140f, 2.4f)
			}

			AnimalStyle.PENGUIN -> {
				drawCircle(lerp(avatar.color, ink, 0.62f), d(35f), p(50f, 51f))
				oval(35f, 34f, 30f, 44f, paper.copy(alpha = 0.97f))
				eye(42f, 48f)
				eye(58f, 48f)
				triangle(45f, 55f, 55f, 55f, 50f, 63f, orange)
				blush(31f, 58f)
				blush(69f, 58f)
			}

			AnimalStyle.DOG -> {
				oval(13f, 34f, 13f, 28f, dark)
				oval(74f, 34f, 13f, 28f, dark)
				eye(38f, 44f)
				eye(62f, 44f)
				oval(34f, 50f, 32f, 22f, paper.copy(alpha = 0.95f))
				oval(47f, 55f, 6f, 4f)
				roundedRect(47f, 62f, 6f, 9f, 3f, pink)
				arc(50f, 63f, 10f, 7f, 20f, 140f, 2.4f)
				blush(24f, 52f)
				blush(76f, 52f)
			}

			AnimalStyle.KOALA -> {
				drawCircle(light, d(15f), p(22f, 34f))
				drawCircle(light, d(15f), p(78f, 34f))
				drawCircle(lerp(avatar.color, Color.White, 0.62f), d(9f), p(22f, 34f))
				drawCircle(lerp(avatar.color, Color.White, 0.62f), d(9f), p(78f, 34f))
				eye(38f, 48f)
				eye(62f, 48f)
				oval(43f, 53f, 14f, 11f, ink)
				drawCircle(Color.White.copy(alpha = 0.55f), d(1.8f), p(47f, 56f))
				arc(50f, 68f, 12f, 7f, 20f, 140f, 2.4f)
			}
		}
	}
}
