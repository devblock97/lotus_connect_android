package devblock.tech.lotus_connect_android.ui.theme

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local SharedPreferences storage for the selected [AppThemeMode].
 */
class ThemePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadThemeMode(): AppThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, null)
        return AppThemeMode.fromStorageKey(raw)
    }

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.storageKey).apply()
    }

    companion object {
        private const val PREFS_NAME = "lotus_theme_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}

/**
 * App-scoped reactive holder for [AppThemeMode].
 */
object ThemeController {
    private var preferences: ThemePreferences? = null
    private val _themeMode = MutableStateFlow(AppThemeMode.DEFAULT)
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    fun initialize(context: Context) {
        val prefs = ThemePreferences(context)
        preferences = prefs
        _themeMode.value = prefs.loadThemeMode()
    }

    fun setThemeMode(mode: AppThemeMode) {
        if (_themeMode.value == mode) return
        _themeMode.value = mode
        preferences?.saveThemeMode(mode)
    }
}
