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
 * Рисованные «мордашки» для аватаров роутеров.
 * Все координаты заданы в сетке 0..100, масштабируются под размер Canvas.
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
			stroke: Float = 4.5f
		) {
			scope.drawArc(
				color = ink,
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

		fun star(cx0: Float, cy0: Float, outer: Float, inner: Float) {
			val path = Path()
			for (i in 0 until 10) {
				val radius = if (i % 2 == 0) outer else inner
				val angle = Math.toRadians((-90.0 + i * 36.0))
				val x = cx0 + (radius * kotlin.math.cos(angle)).toFloat()
				val y = cy0 + (radius * kotlin.math.sin(angle)).toFloat()
				val point = p(x, y)
				if (i == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
			}
			path.close()
			scope.drawPath(path, ink)
		}

		when (avatar.style) {
			FaceStyle.SMILE -> {
				eye(36f, 43f)
				eye(64f, 43f)
				drawCircle(Color.White.copy(alpha = 0.22f), d(6.5f), p(27f, 58f))
				drawCircle(Color.White.copy(alpha = 0.22f), d(6.5f), p(73f, 58f))
				mouth()
			}

			FaceStyle.WINK -> {
				eye(36f, 43f)
				arc(64f, 43f, 12f, 9f, 200f, 140f, 3.5f)
				arc(48f, 54f, 28f, 20f, 30f, 120f, 4.5f)
			}

			FaceStyle.COOL -> {
				drawRoundRect(
					color = ink,
					topLeft = p(26f, 34f),
					size = Size(d(20f), d(15f)),
					cornerRadius = CornerRadius(d(5f))
				)
				drawRoundRect(
					color = ink,
					topLeft = p(54f, 34f),
					size = Size(d(20f), d(15f)),
					cornerRadius = CornerRadius(d(5f))
				)
				drawLine(ink, p(46f, 41f), p(54f, 41f), d(3f))
				drawLine(ink, p(26f, 38f), p(17f, 35f), d(3f), StrokeCap.Round)
				drawLine(ink, p(74f, 38f), p(83f, 35f), d(3f), StrokeCap.Round)
				drawCircle(Color.White.copy(alpha = 0.75f), d(2.2f), p(32f, 38f))
				drawCircle(Color.White.copy(alpha = 0.75f), d(2.2f), p(60f, 38f))
				arc(50f, 54f, 26f, 20f, 20f, 140f, 4.5f)
			}

			FaceStyle.GRIN -> {
				eye(36f, 40f)
				eye(64f, 40f)
				arc(50f, 42f, 38f, 44f, 15f, 150f, 6.5f)
				drawCircle(Color.White.copy(alpha = 0.18f), d(5f), p(28f, 55f))
				drawCircle(Color.White.copy(alpha = 0.18f), d(5f), p(72f, 55f))
			}

			FaceStyle.WOW -> {
				eye(36f, 42f, 5f)
				eye(64f, 42f, 5f)
				drawCircle(ink, d(6f), p(50f, 64f))
				drawCircle(Color.White.copy(alpha = 0.35f), d(1.8f), p(48f, 62f))
			}

			FaceStyle.CAT -> {
				triangle(22f, 30f, 31f, 12f, 45f, 27f)
				triangle(78f, 30f, 69f, 12f, 55f, 27f)
				triangle(28f, 26f, 32f, 18f, 39f, 25f, Color(0xFFFFD9E2))
				triangle(72f, 26f, 68f, 18f, 61f, 25f, Color(0xFFFFD9E2))
				eye(37f, 46f)
				eye(63f, 46f)
				triangle(46f, 55f, 54f, 55f, 50f, 60f)
				arc(45f, 64f, 9f, 7f, 20f, 140f, 2.6f)
				arc(55f, 64f, 9f, 7f, 20f, 140f, 2.6f)
				drawLine(ink.copy(alpha = 0.72f), p(30f, 55f), p(18f, 52f), d(2f), StrokeCap.Round)
				drawLine(ink.copy(alpha = 0.72f), p(30f, 59f), p(18f, 61f), d(2f), StrokeCap.Round)
				drawLine(ink.copy(alpha = 0.72f), p(70f, 55f), p(82f, 52f), d(2f), StrokeCap.Round)
				drawLine(ink.copy(alpha = 0.72f), p(70f, 59f), p(82f, 61f), d(2f), StrokeCap.Round)
			}

			FaceStyle.FOX -> {
				triangle(22f, 32f, 30f, 13f, 46f, 28f)
				triangle(78f, 32f, 70f, 13f, 54f, 28f)
				triangle(28f, 27f, 31f, 19f, 40f, 26f, Color(0xFFFFE3D0))
				triangle(72f, 27f, 69f, 19f, 60f, 26f, Color(0xFFFFE3D0))
				eye(36f, 45f)
				eye(64f, 45f)
				oval(36f, 52f, 28f, 20f, paper.copy(alpha = 0.92f))
				drawCircle(ink, d(3.2f), p(50f, 58f))
				arc(50f, 63f, 12f, 8f, 20f, 140f, 2.6f)
			}

			FaceStyle.PANDA -> {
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

			FaceStyle.FROG -> {
				drawCircle(paper, d(11f), p(32f, 35f))
				drawCircle(paper, d(11f), p(68f, 35f))
				drawCircle(ink, d(4.6f), p(32f, 35f))
				drawCircle(ink, d(4.6f), p(68f, 35f))
				drawCircle(Color.White.copy(alpha = 0.7f), d(1.6f), p(30f, 33f))
				drawCircle(Color.White.copy(alpha = 0.7f), d(1.6f), p(66f, 33f))
				arc(50f, 48f, 44f, 36f, 15f, 150f, 4.5f)
				drawCircle(ink.copy(alpha = 0.7f), d(1.6f), p(46f, 52f))
				drawCircle(ink.copy(alpha = 0.7f), d(1.6f), p(54f, 52f))
			}

			FaceStyle.ALIEN -> {
				oval(28f, 35f, 18f, 26f)
				oval(54f, 35f, 18f, 26f)
				drawCircle(Color.White.copy(alpha = 0.85f), d(2.6f), p(35f, 42f))
				drawCircle(Color.White.copy(alpha = 0.85f), d(2.6f), p(61f, 42f))
				arc(50f, 63f, 14f, 9f, 20f, 140f, 3f)
			}

			FaceStyle.CYCLOPS -> {
				drawCircle(paper, d(14f), p(50f, 42f))
				drawCircle(ink, d(7f), p(50f, 42f))
				drawCircle(Color.White.copy(alpha = 0.85f), d(2.8f), p(47f, 38.5f))
				mouth(50f, 57f, 26f, 18f)
			}

			FaceStyle.STAR -> {
				star(36f, 43f, 8f, 3.6f)
				star(64f, 43f, 8f, 3.6f)
				arc(50f, 46f, 34f, 30f, 10f, 160f, 5f)
			}

			FaceStyle.GRUMPY -> {
				drawLine(ink, p(31f, 36f), p(43f, 41f), d(4f), StrokeCap.Round)
				drawLine(ink, p(69f, 36f), p(57f, 41f), d(4f), StrokeCap.Round)
				eye(36f, 48f)
				eye(64f, 48f)
				drawLine(ink, p(43f, 62f), p(57f, 62f), d(4.5f), StrokeCap.Round)
			}
		}
	}
}
