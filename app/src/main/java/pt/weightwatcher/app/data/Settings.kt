package pt.weightwatcher.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class UserSettings(
    val heightCm: Double? = null,
    val goalWeightKg: Double? = null,
    val dailyKcalGoal: Int = 2000,
    val proteinGoalG: Int? = null,
    val activeProgramId: String = "fullbody",
    val restSeconds: Int = 90,
    /** "system", "light" ou "dark". */
    val themeMode: String = "system",
    val palette: String = "astra",
    /** Repositório GitHub com as versões ("utilizador/repositório"). */
    val updateRepo: String = "",
    val lastUpdateCheck: Long = 0,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<UserSettings> = _state

    private fun read() = UserSettings(
        heightCm = prefs.getString("heightCm", null)?.toDoubleOrNull(),
        goalWeightKg = prefs.getString("goalWeightKg", null)?.toDoubleOrNull(),
        dailyKcalGoal = prefs.getInt("dailyKcalGoal", 2000),
        proteinGoalG = prefs.getInt("proteinGoalG", -1).takeIf { it > 0 },
        activeProgramId = prefs.getString("activeProgramId", null) ?: "fullbody",
        restSeconds = prefs.getInt("restSeconds", 90),
        themeMode = prefs.getString("themeMode", null) ?: "system",
        palette = prefs.getString("palette", null) ?: "astra",
        updateRepo = prefs.getString("updateRepo", null) ?: pt.weightwatcher.app.update.Updater.DEFAULT_REPO,
        lastUpdateCheck = prefs.getLong("lastUpdateCheck", 0),
    )

    fun save(s: UserSettings) {
        prefs.edit()
            .putString("heightCm", s.heightCm?.toString())
            .putString("goalWeightKg", s.goalWeightKg?.toString())
            .putInt("dailyKcalGoal", s.dailyKcalGoal)
            .putInt("proteinGoalG", s.proteinGoalG ?: -1)
            .putString("activeProgramId", s.activeProgramId)
            .putInt("restSeconds", s.restSeconds)
            .putString("themeMode", s.themeMode)
            .putString("palette", s.palette)
            .putString("updateRepo", s.updateRepo)
            .putLong("lastUpdateCheck", s.lastUpdateCheck)
            .apply()
        _state.value = s
    }
}
