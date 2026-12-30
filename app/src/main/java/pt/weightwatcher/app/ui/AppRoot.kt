package pt.weightwatcher.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import pt.weightwatcher.app.ui.theme.Area
import pt.weightwatcher.app.ui.theme.AstraColors
import pt.weightwatcher.app.ui.theme.color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pt.weightwatcher.app.data.MeasurementType
import pt.weightwatcher.app.ui.screens.AddMeasurementsScreen
import pt.weightwatcher.app.ui.screens.DashboardScreen
import pt.weightwatcher.app.ui.screens.FoodScreen
import pt.weightwatcher.app.ui.screens.MeasurementDetailScreen
import pt.weightwatcher.app.ui.screens.SettingsScreen
import pt.weightwatcher.app.ui.screens.SuggestionsScreen
import pt.weightwatcher.app.ui.screens.BodyScreen
import pt.weightwatcher.app.ui.theme.AstraTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.weightwatcher.app.ui.screens.ExerciseDetailScreen
import pt.weightwatcher.app.ui.screens.ProgramsScreen
import pt.weightwatcher.app.ui.screens.RecordsScreen
import pt.weightwatcher.app.ui.screens.WorkoutScreen
import pt.weightwatcher.app.ui.screens.WorkoutSessionScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector, val area: Area?)

private val tabs = listOf(
    Tab("home", "Início", Icons.Default.Home, null),
    Tab("plan", "Semana", Icons.Default.CalendarMonth, Area.PLANO),
    Tab("weight", "Peso", Icons.Default.MonitorWeight, Area.PESO),
    Tab("food", "Comida", Icons.Default.Restaurant, Area.COMIDA),
    Tab("workout", "Treino", Icons.Default.FitnessCenter, Area.TREINO),
)

fun NavHostController.goTab(route: String, restore: Boolean = true) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = restore
}

/**
 * Voltar atrás, mas só enquanto este ecrã é o que está no topo. Sem isto, dois toques rápidos na seta
 * fechavam também o ecrã de baixo (e, no último, ficava tudo em branco).
 */
@Composable
fun rememberBack(nav: NavHostController): () -> Unit {
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current as? androidx.navigation.NavBackStackEntry
    return { if (owner == null || nav.currentBackStackEntry?.id == owner.id) nav.popBackStack() }
}

@Composable
fun AppRoot(openRoute: MutableStateFlow<String?> = MutableStateFlow(null)) {
    val vm: AppViewModel = viewModel(factory = AppViewModel.Factory)
    val settings by vm.settings.collectAsStateWithLifecycle()
    AstraTheme(settings.themeMode, settings.palette) { AppContent(vm, openRoute) }
}

@Composable
private fun AppContent(vm: AppViewModel, openRoute: MutableStateFlow<String?>) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route?.substringBefore("?")
    val pending by openRoute.collectAsStateWithLifecycle()
    LaunchedEffect(pending) {
        pending?.let { r -> nav.goTab(r, restore = false); openRoute.value = null }
    }
    // a app pode ficar aberta de um dia para o outro: o "hoje" tem de acompanhar
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            vm.autoCheckUpdate()
            while (true) { vm.refreshDay(); delay(30_000) }
        }
    }

    Scaffold(
        bottomBar = {
            if (tabs.any { it.route == current }) androidx.compose.foundation.layout.Column {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(1.dp).background(AstraColors.border))
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 0.dp) {
                    tabs.forEach { t ->
                        val c = t.area?.color() ?: MaterialTheme.colorScheme.primary
                        NavigationBarItem(
                            selected = current == t.route,
                            onClick = { nav.goTab(t.route) },
                            icon = { Icon(t.icon, null) },
                            label = { Text(t.label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall) },
                            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                indicatorColor = c,
                                selectedIconColor = pt.weightwatcher.app.ui.components.onAccent(),
                                selectedTextColor = c,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { pad ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(bottom = pad.calculateBottomPadding())) {
            composable("home") { DashboardScreen(vm, nav) }
            composable(
                "weight?add={add}&tab={tab}",
                arguments = listOf(
                    navArgument("add") { type = NavType.BoolType; defaultValue = false },
                    navArgument("tab") { type = NavType.IntType; defaultValue = 0 },
                ),
            ) { BodyScreen(vm, nav, startTab = it.arguments?.getInt("tab") ?: 0, startAdding = it.arguments?.getBoolean("add") == true) }
            composable("measures/add") { AddMeasurementsScreen(vm, onDone = rememberBack(nav)) }
            composable("measures/{type}") { e ->
                MeasurementType.of(e.arguments?.getString("type") ?: "")?.let { t ->
                    MeasurementDetailScreen(vm, t, onBack = rememberBack(nav))
                }
            }
            composable(
                "food?add={add}",
                arguments = listOf(navArgument("add") { type = NavType.BoolType; defaultValue = false }),
            ) { FoodScreen(vm, nav, startAdding = it.arguments?.getBoolean("add") == true) }
            composable("food/add/{day}", arguments = listOf(navArgument("day") { type = NavType.LongType })) {
                pt.weightwatcher.app.ui.screens.AddFoodScreen(vm, java.time.LocalDate.ofEpochDay(it.arguments?.getLong("day") ?: java.time.LocalDate.now().toEpochDay()),
                    onDismiss = rememberBack(nav))
            }
            composable("food/edit/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                val id = e.arguments?.getLong("id") ?: 0L
                val entry by androidx.compose.runtime.produceState<pt.weightwatcher.app.data.FoodEntry?>(null, id) { value = vm.food(id) }
                entry?.let { f ->
                    pt.weightwatcher.app.ui.screens.AddFoodScreen(vm, pt.weightwatcher.app.data.Dates.toDate(f.timestamp), editing = f,
                        onDismiss = rememberBack(nav))
                }
            }
            composable("tips") { SuggestionsScreen(vm, onBack = rememberBack(nav)) }
            composable("workout") { WorkoutScreen(vm, nav) }
            composable("workout/session/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                WorkoutSessionScreen(vm, nav, it.arguments?.getLong("id") ?: 0L)
            }
            composable("workout/records") { RecordsScreen(vm, nav) }
            composable(
                "workout/programs?level={level}",
                arguments = listOf(navArgument("level") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) { ProgramsScreen(vm, nav, it.arguments?.getString("level")) }
            composable("workout/exercise/{name}") { ExerciseDetailScreen(vm, nav, it.arguments?.getString("name").orEmpty()) }
            composable("settings") { SettingsScreen(vm, nav, onBack = rememberBack(nav)) }
            composable("plan") { pt.weightwatcher.app.ui.screens.PlanScreen(vm, nav) }
            composable("plan/edit") { pt.weightwatcher.app.ui.screens.PlanEditScreen(vm, onBack = rememberBack(nav)) }
            composable("reminders") { pt.weightwatcher.app.ui.screens.RemindersScreen(vm, onBack = rememberBack(nav)) }
        }
    }
}
