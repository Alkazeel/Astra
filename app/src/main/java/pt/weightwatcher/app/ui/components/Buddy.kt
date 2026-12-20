package pt.weightwatcher.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pt.weightwatcher.app.ui.theme.Area
import pt.weightwatcher.app.ui.theme.OverlineStyle
import pt.weightwatcher.app.ui.theme.color

/** Tom da mensagem do dia/semana (define a cor e o ícone do cartão). */
enum class Mood { HAPPY, PROUD, WOW, WINK, SLEEPY, FIRED }

@Composable
private fun Mood.tint(): Color = when (this) {
    Mood.PROUD -> Area.PROTEINA.color()
    Mood.FIRED -> Area.TREINO.color()
    Mood.WOW -> Area.SUGESTOES.color()
    Mood.SLEEPY -> Area.PESO.color()
    else -> MaterialTheme.colorScheme.primary
}

private fun Mood.icon(): ImageVector = when (this) {
    Mood.PROUD -> Icons.Default.EmojiEvents
    Mood.FIRED -> Icons.Default.Bolt
    Mood.WOW -> Icons.Default.PriorityHigh
    Mood.SLEEPY -> Icons.Default.Bedtime
    else -> Icons.Default.Insights
}

/** Nota curta do "treinador": barra de cor à esquerda, ícone e texto. Sóbria, sem bonecos. */
@Composable
fun BuddySays(text: String, mood: Mood, modifier: Modifier = Modifier, title: String? = null, @Suppress("UNUSED_PARAMETER") size: Dp = 0.dp) {
    val c = mood.tint()
    Row(
        modifier.height(IntrinsicSize.Min).sticker(MaterialTheme.shapes.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(c))
        Box(
            Modifier.padding(start = 14.dp).size(32.dp).clip(RoundedCornerShape(8.dp)).background(c.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) { Icon(mood.icon(), null, Modifier.size(18.dp), tint = c) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text((title ?: "Nota do dia").uppercase(), style = OverlineStyle, color = c)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
