package pt.weightwatcher.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pt.weightwatcher.app.ui.theme.AstraColors

/**
 * Estilo "autocolante": contorno de tinta e uma sombra dura deslocada (sem desfoque).
 * É o que dá à Astra o aspeto de caderno/autocolante em vez dos cartões genéricos.
 */
@Composable
fun Modifier.sticker(
    shape: Shape = MaterialTheme.shapes.large,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    shadow: Dp = 4.dp,
    border: Color = AstraColors.border,
    shadowColor: Color = AstraColors.ink,
    borderWidth: Dp = 2.dp,
): Modifier {
    return this
        .drawBehind {
            if (shadow > 0.dp) {
                val o = shadow.toPx()
                translate(o * 0.75f, o) { drawOutline(shape.createOutline(size, layoutDirection, this), shadowColor) }
            }
        }
        .clip(shape)
        .background(color)
        .border(BorderStroke(borderWidth, border), shape)
}

/**
 * Substitui o Card do Material: o mesmo uso (modifier, shape, colors), mas com o estilo autocolante.
 * Os ecrãs importam este em vez de androidx.compose.material3.Card.
 */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    colors: CardColors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border: BorderStroke? = null,
    shadow: Dp = 4.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val container = colors.containerColor
    val fg = colors.contentColor.takeIf { it != Color.Unspecified } ?: MaterialTheme.colorScheme.onSurface
    Column(
        modifier.sticker(shape, container, shadow, border?.let { b -> (b.brush as? androidx.compose.ui.graphics.SolidColor)?.value } ?: AstraColors.border),
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) { content() }
    }
}
