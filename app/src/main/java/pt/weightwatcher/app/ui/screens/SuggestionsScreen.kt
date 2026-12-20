package pt.weightwatcher.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Restaurant
import pt.weightwatcher.app.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.weightwatcher.app.suggestions.Alternative
import pt.weightwatcher.app.suggestions.HealthySuggestions
import pt.weightwatcher.app.ui.AppViewModel
import pt.weightwatcher.app.ui.theme.color
import pt.weightwatcher.app.ui.components.SectionCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuggestionsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val result by vm.suggestions.collectAsStateWithLifecycle()
    val days by vm.suggestionDays.collectAsStateWithLifecycle()

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Sugestões saudáveis") },
            navigationIcon = { androidx.compose.material3.IconButton(onClick = onBack) { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
        )
    }) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()),
            contentPadding = ScreenPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                val opts = listOf(7, 14, 30)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Com base nos últimos", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    pt.weightwatcher.app.ui.components.Segmented(opts.map { "$it dias" }, opts.indexOf(days), pt.weightwatcher.app.ui.theme.Area.SUGESTOES.color()) {
                        vm.suggestionDays.value = opts[it]
                    }
                }
            }
            val r = result
            if (r == null || r.daysLogged == 0) {
                item {
                    SectionCard("Ainda sem registos de alimentação") {
                        Text("Regista o que comes no separador Comida. Quanto mais registares, mais certeiras ficam as sugestões. Para já, algumas ideias:")
                    }
                }
            } else {
                items(r.tips) { tip ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Lightbulb, null)
                            Column {
                                Text(tip.title, fontWeight = FontWeight.SemiBold)
                                Text(tip.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                if (r.foods.isNotEmpty()) item { Text("Trocas para o que costumas comer", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp)) }
                items(r.foods, key = { it.rule.id }) { s ->
                    SectionCard(s.rule.label) {
                        Text(
                            "${s.timesEaten}× · média ${s.avgKcal} kcal · ex.: ${s.examples.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (s.savingPerTime > 50) Text("Poupas até ~${s.savingPerTime} kcal de cada vez (≈ ${s.savingPerTime * s.timesEaten} kcal neste período).",
                            color = pt.weightwatcher.app.ui.theme.Area.PROTEINA.color(), style = MaterialTheme.typography.bodyMedium)
                        s.rule.alternatives.forEach { AlternativeRow(it) }
                    }
                }
            }
            item { Text("Ideias de pratos equilibrados", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp)) }
            item { SectionCard(null) { HealthySuggestions.generalIdeas.forEach { AlternativeRow(it) } } }
            item {
                Text("Valores de calorias aproximados. Não substitui o acompanhamento de um nutricionista.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AlternativeRow(a: Alternative) {
    Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Default.Restaurant, null, tint = pt.weightwatcher.app.ui.theme.Area.COMIDA.color())
        Column {
            Text(a.name + if (a.kcal > 0) "  · ~${a.kcal} kcal" else "", fontWeight = FontWeight.Medium)
            Text(a.how, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
