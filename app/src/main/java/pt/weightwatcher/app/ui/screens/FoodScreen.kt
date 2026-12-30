package pt.weightwatcher.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.FoodEntry
import pt.weightwatcher.app.data.Meal
import pt.weightwatcher.app.ui.components.Pill
import pt.weightwatcher.app.ui.theme.Area
import pt.weightwatcher.app.ui.theme.color
import androidx.compose.material.icons.filled.FreeBreakfast
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.Icecream
import androidx.compose.material.icons.filled.Restaurant
import pt.weightwatcher.app.data.clean
import pt.weightwatcher.app.data.fmt
import pt.weightwatcher.app.data.toDecimal
import pt.weightwatcher.app.nutrition.NutritionItem
import pt.weightwatcher.app.nutrition.NutritionTable
import pt.weightwatcher.app.nutrition.OpenFoodFacts
import pt.weightwatcher.app.nutrition.Portion
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import pt.weightwatcher.app.suggestions.HealthySuggestions
import pt.weightwatcher.app.suggestions.normalized
import pt.weightwatcher.app.ui.AppViewModel
import pt.weightwatcher.app.ui.components.ConfirmDelete
import pt.weightwatcher.app.ui.components.DecimalField
import pt.weightwatcher.app.ui.components.SectionCard
import pt.weightwatcher.app.ui.components.StatRow
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodScreen(vm: AppViewModel, nav: NavHostController, startAdding: Boolean) {
    var dayEpoch by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    val day = LocalDate.ofEpochDay(dayEpoch)
    val foods by remember(dayEpoch) { vm.foodsForDay(day) }.collectAsState(initial = emptyList())
    val plan by vm.plan.collectAsStateWithLifecycle()
    // se estavas a ver "Hoje" e entretanto mudou o dia, passa para o novo dia
    val today by vm.day.collectAsStateWithLifecycle()
    var seenToday by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    LaunchedEffect(today) { if (dayEpoch == seenToday) dayEpoch = today.toEpochDay(); seenToday = today.toEpochDay() }
    // atalho do Início: abre logo o ecrã de adicionar (só uma vez)
    var autoOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(startAdding) {
        if (startAdding && !autoOpened) { autoOpened = true; nav.navigate("food/add/$dayEpoch") }
    }
    var toDelete by remember { mutableStateOf<FoodEntry?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { dayEpoch-- }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Dia anterior") }
                    Text(if (day == today) "Hoje" else Dates.dayName(day), Modifier.weight(1f), maxLines = 1)
                    IconButton(enabled = day < today, onClick = { dayEpoch++ }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Dia seguinte") }
                }
            }, actions = {
                IconButton(onClick = { nav.navigate("tips") }) { Icon(Icons.Default.Lightbulb, "Sugestões saudáveis", tint = Area.SUGESTOES.color()) }
            })
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { nav.navigate("food/add/$dayEpoch") }, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Adicionar") },
                containerColor = Area.COMIDA.color(), contentColor = pt.weightwatcher.app.ui.components.onAccent())
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()),
            contentPadding = ScreenPadding,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                SectionCard("Resumo do dia", icon = Icons.Default.Restaurant, accent = Area.COMIDA.color()) {
                    val kcal = foods.sumOf { it.calories }
                    val goal = plan.day(day).kcal
                    StatRow("kcal" to "$kcal / $goal", (if (kcal <= goal) "Restam" else "Acima") to "${kotlin.math.abs(goal - kcal)}")
                    LinearProgressIndicator(
                        progress = { (kcal.toFloat() / goal).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(),
                        color = if (kcal > goal) MaterialTheme.colorScheme.error else Area.COMIDA.color(),
                        trackColor = Area.COMIDA.color().copy(alpha = 0.15f),
                    )
                    // só mostra os macros que foram mesmo registados (antes aparecia "0 g" enganador)
                    val macros = listOfNotNull(
                        foods.mapNotNull { it.proteinG }.takeIf { it.isNotEmpty() }?.let { "Proteína" to "${it.sum().fmt(0)} g" },
                        foods.mapNotNull { it.carbsG }.takeIf { it.isNotEmpty() }?.let { "Hidratos" to "${it.sum().fmt(0)} g" },
                        foods.mapNotNull { it.fatG }.takeIf { it.isNotEmpty() }?.let { "Gordura" to "${it.sum().fmt(0)} g" },
                    )
                    if (macros.isNotEmpty()) StatRow(*macros.toTypedArray())
                }
            }
            if (foods.isEmpty()) item {
                Text("Nada registado neste dia.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Meal.entries.forEach { meal ->
                val list = foods.filter { Meal.of(it.meal) == meal }
                if (list.isNotEmpty()) item(key = "m_${meal.name}") {
                    SectionCard(meal.label, icon = mealIcon(meal), accent = mealColor(meal), action = { Pill("${list.sumOf { it.calories }} kcal", mealColor(meal)) }) {
                        list.forEachIndexed { i, e ->
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            val alt = HealthySuggestions.ruleFor(e.name)?.alternatives?.firstOrNull()
                            Row(
                                Modifier.clip(MaterialTheme.shapes.small).clickable { nav.navigate("food/edit/${e.id}") },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(e.name, style = MaterialTheme.typography.bodyLarge)
                                    val macros = listOfNotNull(e.quantity, e.proteinG?.let { "P ${it.fmt(0)} g" }, e.carbsG?.let { "HC ${it.fmt(0)} g" }, e.fatG?.let { "G ${it.fmt(0)} g" })
                                    if (macros.isNotEmpty()) Text(macros.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (alt != null) Row(
                                        Modifier.clickable { nav.navigate("tips") }.padding(top = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Default.Lightbulb, null, tint = Area.SUGESTOES.color(), modifier = Modifier.padding(end = 4.dp))
                                        Text("Alternativa: ${alt.name}" + if (alt.kcal > 0) " (~${alt.kcal} kcal)" else "",
                                            style = MaterialTheme.typography.bodySmall, color = Area.SUGESTOES.color())
                                    }
                                }
                                Text("${e.calories}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 10.dp))
                                IconButton(onClick = { nav.navigate("food/edit/${e.id}") }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Default.Edit, "Editar", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { toDelete = e }, modifier = Modifier.size(40.dp)) { Icon(Icons.Default.DeleteOutline, "Apagar", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                            }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { e -> ConfirmDelete("${e.name} (${e.calories} kcal)", { vm.deleteFood(e) }, { toDelete = null }) }
}

/** Texto da quantidade guardado no registo, ex.: "2 × 1 ovo (110 g)" ou "150 g". */
private fun quantityText(item: NutritionItem, amount: Double, portion: Portion?, grams: Double) =
    if (portion == null) "${amount.clean()} ${item.unit}"
    else "${if (amount == 1.0) "" else "${amount.clean()} × "}${portion.label} (${grams.clean()} ${item.unit})"

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddFoodScreen(vm: AppViewModel, day: LocalDate, onDismiss: () -> Unit, editing: FoodEntry? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recent by vm.recentFoods.collectAsStateWithLifecycle()
    // rememberSaveable: o que já escreveste não se perde ao rodar o ecrã
    // ao editar, começa com os valores do registo
    var meal by rememberSaveable { mutableStateOf(editing?.let { Meal.of(it.meal) } ?: Meal.forNow(LocalTime.now().hour)) }
    var name by rememberSaveable { mutableStateOf(editing?.name ?: "") }
    var kcal by rememberSaveable { mutableStateOf(editing?.calories?.toString() ?: "") }
    var protein by rememberSaveable { mutableStateOf(editing?.proteinG?.clean() ?: "") }
    var carbs by rememberSaveable { mutableStateOf(editing?.carbsG?.clean() ?: "") }
    var fat by rememberSaveable { mutableStateOf(editing?.fatG?.clean() ?: "") }
    var qty by rememberSaveable { mutableStateOf(editing?.quantity ?: "") }
    var closed by rememberSaveable { mutableStateOf(editing != null) } // escolheu algo da lista: esconde as sugestões
    var item by remember { mutableStateOf<NutritionItem?>(null) }
    var amount by rememberSaveable { mutableStateOf("") }
    var portionIdx by rememberSaveable { mutableIntStateOf(-1) } // -1 = gramas/ml
    var online by remember { mutableStateOf<List<NutritionItem>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val accent = Area.COMIDA.color()

    fun choose(it: NutritionItem) {
        item = it; name = it.displayName; closed = true; online = null; message = null
        if (it.portions.isNotEmpty()) { portionIdx = 0; amount = "1" } else { portionIdx = -1; amount = "100" }
    }
    fun lookup(block: suspend () -> Unit) = scope.launch {
        loading = true; message = null
        try { block() } catch (e: OpenFoodFacts.OfflineException) {
            message = "Sem ligação à internet. Escolhe da lista ou escreve as calorias à mão."
        } catch (e: OpenFoodFacts.TimeoutException) {
            message = "A Open Food Facts está a demorar a responder. Tenta outra vez daqui a pouco."
        } catch (e: OpenFoodFacts.ServerException) {
            message = if (e.code == 429 || e.code >= 500) "A Open Food Facts está ocupada (erro ${e.code}). Tenta outra vez daqui a um minuto."
            else "A Open Food Facts deu um erro (${if (e.code > 0) e.code else "ligação interrompida"}). Tenta outra vez."
        } catch (e: Exception) {
            message = "Não foi possível pesquisar agora. Tenta outra vez daqui a pouco."
        } finally { loading = false }
    }

    // quantidade → calorias e macros (o utilizador pode corrigir os valores depois)
    val portion = item?.portions?.getOrNull(portionIdx)
    val amountNum = amount.toDecimal()
    val grams = amountNum?.let { it * (portion?.grams ?: 1.0) }
    LaunchedEffect(item, amount, portionIdx) {
        val it = item ?: return@LaunchedEffect
        val g = grams ?: return@LaunchedEffect
        val n = it.forGrams(g)
        kcal = n.kcal.toString()
        protein = n.protein?.clean() ?: ""; carbs = n.carbs?.clean() ?: ""; fat = n.fat?.clean() ?: ""
        qty = quantityText(it, amountNum, portion, g)
    }

    val mine = remember(name, recent, closed) {
        if (closed || name.trim().length < 2) emptyList()
        else { val q = name.normalized(); recent.filter { it.name.normalized().contains(q) }.take(3) }
    }
    val table = remember(name, closed) { if (closed) emptyList() else NutritionTable.search(name, 6) }
    val rule = remember(name) { HealthySuggestions.ruleFor(name) }

    val k = kcal.toIntOrNull()
    val canSave = name.isNotBlank() && k != null && k in 0..10000
    var saved by remember { mutableStateOf(false) } // dois toques rápidos não gravam a refeição duas vezes
    val save: () -> Unit = save@{
        if (saved) return@save
        saved = true
        vm.addFood(FoodEntry(
            id = editing?.id ?: 0L, // mesmo id: substitui o registo em vez de criar outro
            timestamp = editing?.timestamp
                ?: if (day == LocalDate.now()) System.currentTimeMillis() else Dates.at(day, meal.usualHour),
            meal = meal.name, name = name.trim(), calories = k!!,
            proteinG = protein.toDecimal(), carbsG = carbs.toDecimal(), fatG = fat.toDecimal(), quantity = qty.ifBlank { null },
        ))
        onDismiss()
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { pt.weightwatcher.app.ui.components.AutoSizeText(if (editing == null) "Adicionar alimento" else "Editar registo", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
                actions = { TextButton(enabled = canSave, onClick = save) { Text("Guardar") } },
            )
        },
    ) { pad ->
            Column(
                Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).imePadding().verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (day != LocalDate.now()) Text(Dates.dayName(day), style = MaterialTheme.typography.labelLarge, color = accent)
                // começa já na refeição escolhida: ao jantar, o botão "Jantar" ficava fora do ecrã
                LazyRow(
                    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp),
                    state = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = (meal.ordinal - 1).coerceAtLeast(0)),
                ) {
                    items(Meal.entries.size) { i ->
                        val m = Meal.entries[i]
                        val c = mealColor(m)
                        FilterChip(
                            selected = meal == m, onClick = { meal = m }, label = { Text(m.label, maxLines = 1) },
                            leadingIcon = { Icon(mealIcon(m), null, Modifier.size(18.dp), tint = c) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = c.copy(alpha = 0.18f), selectedLabelColor = c),
                        )
                    }
                }
                OutlinedTextField(
                    name, { name = it; closed = false; item = null; online = null; message = null },
                    label = { Text("O que comeste?") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = {
                            val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(
                                Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E,
                            ).enableAutoZoom().build()
                            GmsBarcodeScanning.getClient(context, options).startScan()
                                .addOnSuccessListener { code ->
                                    val raw = code.rawValue ?: return@addOnSuccessListener
                                    lookup {
                                        when (val r = OpenFoodFacts.byBarcode(raw)) {
                                            is OpenFoodFacts.BarcodeResult.Found -> choose(r.item)
                                            is OpenFoodFacts.BarcodeResult.NoNutrition -> {
                                                name = r.name; closed = true
                                                message = "Encontrei \"${r.name}\", mas sem calorias na Open Food Facts. Vê o rótulo e escreve-as à mão."
                                            }
                                            OpenFoodFacts.BarcodeResult.NotFound ->
                                                message = "O código $raw ainda não está na Open Food Facts. Procura pelo nome ou escreve as calorias à mão."
                                        }
                                    }
                                }
                                .addOnFailureListener { message = "Não foi possível abrir o leitor de códigos de barras neste telemóvel." }
                        }) { Icon(Icons.Default.QrCodeScanner, "Ler código de barras", tint = accent) }
                    },
                )

                // Sugestões: os teus registos, a tabela offline e a pesquisa online
                mine.forEach { e ->
                    FoodOption(e.name, "${e.calories} kcal" + (e.quantity?.let { " · $it" } ?: "") + " · já registaste", Icons.Default.History, accent) {
                        name = e.name; kcal = e.calories.toString(); qty = e.quantity ?: ""
                        protein = e.proteinG?.clean() ?: ""; carbs = e.carbsG?.clean() ?: ""; fat = e.fatG?.clean() ?: ""
                        item = null; closed = true
                    }
                }
                table.forEach { t ->
                    val p = t.portions.firstOrNull()
                    val caption = (p?.let { "${it.label} (${it.grams.clean()} ${t.unit}) ≈ ${t.forGrams(it.grams).kcal} kcal · " } ?: "") +
                        "${t.kcal100.fmt(0)} kcal/100 ${t.unit}"
                    FoodOption(t.name, caption, Icons.Default.MenuBook, accent) { choose(t) }
                }
                if (!closed && name.trim().length >= 2) {
                    if (online == null) TextButton(enabled = !loading, onClick = { lookup { online = OpenFoodFacts.search(name) } }) {
                        Icon(Icons.Default.Public, null, Modifier.size(18.dp)); Text("  Procurar \"${name.trim()}\" online")
                    }
                    online?.let { list ->
                        if (list.isEmpty()) Text("Nada encontrado online. Podes escrever as calorias à mão.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        list.take(10).forEach { o ->
                            FoodOption(o.displayName, "${o.kcal100.fmt(0)} kcal/100 ${o.unit} · Open Food Facts", Icons.Default.Public, accent) { choose(o) }
                        }
                    }
                }
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = accent)
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }

                // Quantidade (quando o alimento tem valores por 100 g)
                item?.let { it ->
                    Column(
                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(accent.copy(alpha = 0.10f)).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(it.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "100 ${it.unit}: ${it.kcal100.fmt(0)} kcal" + listOfNotNull(
                                        it.protein100?.let { v -> "P ${v.fmt(1)}" }, it.carbs100?.let { v -> "HC ${v.fmt(1)}" }, it.fat100?.let { v -> "G ${v.fmt(1)}" },
                                    ).joinToString(" · ", prefix = " · ") + " · ${it.source}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { item = null; closed = false }) { Icon(Icons.Default.Close, "Trocar alimento") }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val chip = FilterChipDefaults.filterChipColors(selectedContainerColor = accent, selectedLabelColor = pt.weightwatcher.app.ui.components.onAccent())
                            it.portions.forEachIndexed { i, p ->
                                FilterChip(colors = chip, selected = portionIdx == i, onClick = {
                                    if (portionIdx == -1) amount = "1"
                                    portionIdx = i
                                }, label = { Text("${p.label} · ${p.grams.clean()} ${it.unit}") })
                            }
                            FilterChip(colors = chip, selected = portionIdx == -1, onClick = {
                                if (portionIdx != -1) amount = (grams ?: 100.0).clean()
                                portionIdx = -1
                            }, label = { Text(if (it.liquid) "em ml" else "em gramas") })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DecimalField(amount, { v -> amount = v }, if (portion == null) "Quantidade" else "Quantas?", Modifier.weight(1f),
                                suffix = if (portion == null) it.unit else null)
                            grams?.let { g ->
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${it.forGrams(g).kcal} kcal", style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
                                    Text("${g.clean()} ${it.unit}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                rule?.alternatives?.firstOrNull()?.let { a ->
                    Text("💡 Mais leve: ${a.name}" + if (a.kcal > 0) " (~${a.kcal} kcal)" else "", style = MaterialTheme.typography.bodySmall, color = Area.SUGESTOES.color())
                }
                DecimalField(kcal, { kcal = it }, "Calorias", Modifier.fillMaxWidth(), suffix = "kcal", integer = true)
                OutlinedTextField(qty, { qty = it }, label = { Text("Descrição da quantidade (opcional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DecimalField(protein, { protein = it }, "Prot.", Modifier.weight(1f), suffix = "g")
                    DecimalField(carbs, { carbs = it }, "HC", Modifier.weight(1f), suffix = "g")
                    DecimalField(fat, { fat = it }, "Gord.", Modifier.weight(1f), suffix = "g")
                }
                if (item == null) Text(
                    "Escolhe um alimento da lista para as calorias serem calculadas pela quantidade, lê o código de barras de um produto, ou escreve os valores à mão.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = save, enabled = canSave, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = pt.weightwatcher.app.ui.components.onAccent())) {
                    Text(if (k != null && canSave) "Guardar · $k kcal" else "Guardar")
                }
            }
    }
}

@Composable
private fun FoodOption(title: String, caption: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClick = onClick).padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = color)
        Column(Modifier.padding(start = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun mealColor(m: Meal): androidx.compose.ui.graphics.Color = when (m) {
    Meal.PEQUENO_ALMOCO -> Area.SUGESTOES.color()
    Meal.ALMOCO -> Area.COMIDA.color()
    Meal.LANCHE -> Area.PROTEINA.color()
    Meal.JANTAR -> Area.PESO.color()
    Meal.SNACK -> Area.TREINO.color()
}

fun mealIcon(m: Meal) = when (m) {
    Meal.PEQUENO_ALMOCO -> Icons.Default.FreeBreakfast
    Meal.ALMOCO -> Icons.Default.LunchDining
    Meal.LANCHE -> Icons.Default.BakeryDining
    Meal.JANTAR -> Icons.Default.DinnerDining
    Meal.SNACK -> Icons.Default.Icecream
}
