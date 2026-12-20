package pt.weightwatcher.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import pt.weightwatcher.app.ui.theme.AstraColors
import pt.weightwatcher.app.ui.theme.Ink
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Expressões da Estrela, a mascote da Astra. */
enum class Mood { HAPPY, PROUD, WOW, WINK, SLEEPY, FIRED }

/** A Estrela: uma estrela amarela com cara, desenhada à mão (sem imagens). */
@Composable
fun Buddy(mood: Mood, modifier: Modifier = Modifier, size: Dp = 56.dp, body: Color = AstraColors.Gold, tilt: Float = -8f) {
    Canvas(modifier.size(size)) {
        val ink = Ink.light
        rotate(tilt) {
            val c = Offset(this.size.width / 2, this.size.height * 0.54f)
            val r = this.size.minDimension * 0.47f
            val star = roundedStar(c, r, r * 0.56f)
            // sombra dura
            drawPath(roundedStar(c + Offset(r * 0.06f, r * 0.09f), r, r * 0.56f), ink)
            drawPath(star, body)
            drawPath(star, ink, style = Stroke(width = r * 0.075f))
            face(c, r, mood, ink)
            if (mood == Mood.PROUD) sparkles(c, r)
        }
    }
}

private fun roundedStar(c: Offset, outer: Float, inner: Float): Path {
    val pts = (0 until 10).map { i ->
        val a = -PI / 2 + i * PI / 5
        val rr = if (i % 2 == 0) outer else inner
        Offset(c.x + (rr * cos(a)).toFloat(), c.y + (rr * sin(a)).toFloat())
    }
    fun mix(a: Offset, b: Offset, t: Float) = Offset(lerp(a.x, b.x, t), lerp(a.y, b.y, t))
    val p = Path()
    val n = pts.size
    for (i in 0..n) {
        val cur = pts[i % n]
        val prev = pts[(i - 1 + n) % n]
        val next = pts[(i + 1) % n]
        val t = if (i % 2 == 0) 0.22f else 0.16f
        val a = mix(cur, prev, t)
        val b = mix(cur, next, t)
        if (i == 0) p.moveTo(b.x, b.y) else { p.lineTo(a.x, a.y); p.quadraticTo(cur.x, cur.y, b.x, b.y) }
    }
    p.close()
    return p
}

private fun DrawScope.face(c: Offset, r: Float, mood: Mood, ink: Color) {
    val eyeY = c.y - r * 0.02f
    val dx = r * 0.2f
    val eyeW = r * 0.11f
    val eyeH = r * 0.16f
    val line = Stroke(width = r * 0.07f, cap = StrokeCap.Round)
    fun openEye(x: Float) {
        drawOval(ink, Offset(x - eyeW / 2, eyeY - eyeH / 2), Size(eyeW, eyeH))
        drawCircle(Color.White, eyeW * 0.22f, Offset(x + eyeW * 0.15f, eyeY - eyeH * 0.2f))
    }
    fun closedEye(x: Float, up: Boolean) {
        val p = Path().apply {
            moveTo(x - eyeW * 0.8f, eyeY)
            quadraticTo(x, eyeY + (if (up) -1 else 1) * eyeH * 0.6f, x + eyeW * 0.8f, eyeY)
        }
        drawPath(p, ink, style = line)
    }
    when (mood) {
        Mood.WINK -> { openEye(c.x - dx); closedEye(c.x + dx, up = true) }
        Mood.SLEEPY -> { closedEye(c.x - dx, up = false); closedEye(c.x + dx, up = false) }
        Mood.PROUD -> { closedEye(c.x - dx, up = true); closedEye(c.x + dx, up = true) }
        else -> { openEye(c.x - dx); openEye(c.x + dx) }
    }
    if (mood == Mood.FIRED) {
        drawLine(ink, Offset(c.x - dx - eyeW, eyeY - eyeH * 1.0f), Offset(c.x - dx + eyeW * 0.6f, eyeY - eyeH * 0.65f), r * 0.06f, StrokeCap.Round)
        drawLine(ink, Offset(c.x + dx + eyeW, eyeY - eyeH * 1.0f), Offset(c.x + dx - eyeW * 0.6f, eyeY - eyeH * 0.65f), r * 0.06f, StrokeCap.Round)
    }
    // bochechas
    val cheek = Color(0xFFFF7AB6).copy(alpha = 0.75f)
    drawOval(cheek, Offset(c.x - dx * 2.05f - r * 0.06f, eyeY + r * 0.08f), Size(r * 0.16f, r * 0.09f))
    drawOval(cheek, Offset(c.x + dx * 2.05f - r * 0.1f, eyeY + r * 0.08f), Size(r * 0.16f, r * 0.09f))
    // boca
    val my = eyeY + r * 0.2f
    when (mood) {
        Mood.WOW -> {
            drawOval(ink, Offset(c.x - r * 0.06f, my - r * 0.02f), Size(r * 0.12f, r * 0.15f))
        }
        Mood.PROUD, Mood.FIRED -> {
            val p = Path().apply {
                moveTo(c.x - r * 0.15f, my - r * 0.01f)
                quadraticTo(c.x, my + r * 0.26f, c.x + r * 0.15f, my - r * 0.01f)
                close()
            }
            drawPath(p, ink)
            drawOval(Color(0xFFFF6B7A), Offset(c.x - r * 0.06f, my + r * 0.06f), Size(r * 0.12f, r * 0.06f))
        }
        Mood.SLEEPY -> drawLine(ink, Offset(c.x - r * 0.06f, my + r * 0.03f), Offset(c.x + r * 0.06f, my + r * 0.03f), r * 0.06f, StrokeCap.Round)
        else -> {
            val p = Path().apply {
                moveTo(c.x - r * 0.12f, my)
                quadraticTo(c.x, my + r * 0.15f, c.x + r * 0.12f, my)
            }
            drawPath(p, ink, style = line)
        }
    }
}

private fun DrawScope.sparkles(c: Offset, r: Float) {
    listOf(Offset(c.x + r * 1.0f, c.y - r * 0.85f) to r * 0.16f, Offset(c.x - r * 1.0f, c.y - r * 0.6f) to r * 0.11f).forEach { (p, s) ->
        val path = Path().apply {
            moveTo(p.x, p.y - s); quadraticTo(p.x, p.y, p.x + s, p.y); quadraticTo(p.x, p.y, p.x, p.y + s)
            quadraticTo(p.x, p.y, p.x - s, p.y); quadraticTo(p.x, p.y, p.x, p.y - s); close()
        }
        drawPath(path, Color(0xFFFF7AB6))
    }
}

/** A Estrela a dizer alguma coisa, num balão de banda desenhada. */
@Composable
fun BuddySays(text: String, mood: Mood, modifier: Modifier = Modifier, title: String? = null, size: Dp = 58.dp) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Buddy(mood, size = size)
        Column(
            Modifier.weight(1f).sticker(RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp), shadow = 3.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleSmall)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
