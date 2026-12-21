package devblock.tech.lotus_connect_android.ui.theme

/**
 * Supported theme modes in Lotus Connect, matching Flutter's `AppThemeMode`.
 */
enum class AppThemeMode(
    val storageKey: String,
    val displayName: String
) {
    LIGHT(storageKey = "light", displayName = "Light"),
    DARK(storageKey = "dark", displayName = "Dark"),
    SEPIA(storageKey = "sepia", displayName = "Sepia");

    val isDark: Boolean
        get() = this == DARK

    companion object {
        val DEFAULT: AppThemeMode = DARK

        fun fromStorageKey(raw: String?): AppThemeMode {
            if (raw.isNullOrBlank()) return DEFAULT
            return entries.firstOrNull { it.storageKey.equals(raw.trim(), ignoreCase = true) }
                ?: DEFAULT
        }
    }
}
