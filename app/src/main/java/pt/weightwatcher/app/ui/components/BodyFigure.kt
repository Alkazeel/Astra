package pt.weightwatcher.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import pt.weightwatcher.app.data.MeasurementType

/** Silhueta simples que assinala onde se tira cada medida (usada quando não há fotografia). */
@Composable
fun BodyFigure(highlight: MeasurementType?, modifier: Modifier = Modifier) {
    val body = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    val mark = MaterialTheme.colorScheme.tertiary
    Canvas(modifier) {
        val h = size.height
        val w = size.width
        val cx = w / 2
        val u = h // unidade = altura
        fun r(x: Float, y: Float, ww: Float, hh: Float, rad: Float = 0.03f) =
            drawRoundRect(body, Offset(cx + x * u - ww * u / 2, y * u), Size(ww * u, hh * u), CornerRadius(rad * u))
        drawCircle(body, 0.065f * u, Offset(cx, 0.08f * u))          // cabeça
        r(0f, 0.14f, 0.07f, 0.05f, 0.01f)                              // pescoço
        r(0f, 0.19f, 0.30f, 0.35f, 0.06f)                              // tronco
        r(0f, 0.47f, 0.32f, 0.10f, 0.05f)                              // anca
        r(-0.19f, 0.20f, 0.08f, 0.32f, 0.04f)                          // braço esq.
        r(0.19f, 0.20f, 0.08f, 0.32f, 0.04f)                           // braço dir.
        r(-0.08f, 0.53f, 0.13f, 0.45f, 0.05f)                          // perna esq.
        r(0.08f, 0.53f, 0.13f, 0.45f, 0.05f)                           // perna dir.

        highlight?.let { t ->
            val y = t.bodyY * u
            val half = t.bodyWidth * u / 2 + 0.02f * u
            val x = when (t) {
                MeasurementType.BRACO -> cx + 0.19f * u
                MeasurementType.COXA, MeasurementType.GEMEO -> cx + 0.08f * u
                else -> cx
            }
            drawLine(mark, Offset(x - half, y), Offset(x + half, y), strokeWidth = 0.018f * u,
                cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.03f * u, 0.015f * u)))
        }
    }
}
