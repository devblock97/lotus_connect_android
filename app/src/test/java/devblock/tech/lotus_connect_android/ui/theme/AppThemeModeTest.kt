package devblock.tech.lotus_connect_android.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppThemeModeTest {

    @Test
    fun fromStorageKey_parsesValidModesCaseInsensitively() {
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStorageKey("light"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStorageKey("LIGHT"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromStorageKey("dark"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromStorageKey(" Dark "))
        assertEquals(AppThemeMode.SEPIA, AppThemeMode.fromStorageKey("sepia"))
        assertEquals(AppThemeMode.SEPIA, AppThemeMode.fromStorageKey("SePiA"))
    }

    @Test
    fun fromStorageKey_fallsBackToDefaultForNullOrUnknown() {
        assertEquals(AppThemeMode.DEFAULT, AppThemeMode.fromStorageKey(null))
        assertEquals(AppThemeMode.DEFAULT, AppThemeMode.fromStorageKey(""))
        assertEquals(AppThemeMode.DEFAULT, AppThemeMode.fromStorageKey("   "))
        assertEquals(AppThemeMode.DEFAULT, AppThemeMode.fromStorageKey("midnight"))
    }

    @Test
    fun isDark_matchesExpectedBrightnessPerMode() {
        assertFalse(AppThemeMode.LIGHT.isDark)
        assertTrue(AppThemeMode.DARK.isDark)
        assertFalse(AppThemeMode.SEPIA.isDark)
    }

    @Test
    fun colorSchemes_matchFlutterPaletteTokens() {
        val light = colorSchemeFor(AppThemeMode.LIGHT)
        val dark = colorSchemeFor(AppThemeMode.DARK)
        val sepia = colorSchemeFor(AppThemeMode.SEPIA)

        // Exact primary tokens from lotus_connect/lib/app/theme/app_color.dart
        assertEquals(Color(0xFFD96B8A), light.primary)
        assertEquals(Color(0xFFF4A3B8), dark.primary)
        assertEquals(Color(0xFFA86454), sepia.primary)

        // Exact surface tokens from lotus_connect/lib/app/theme/app_color.dart
        assertEquals(Color(0xFFFFFFFF), light.surface)
        assertEquals(Color(0xFF1E222B), dark.surface)
        assertEquals(Color(0xFFFAF6EE), sepia.surface)

        // Distinct palettes across all three modes
        assertNotEquals(light.surface, dark.surface)
        assertNotEquals(light.surface, sepia.surface)
        assertNotEquals(dark.surface, sepia.surface)
    }

    @Test
    fun extraColors_matchFlutterChatAndCardTokens() {
        val light = extraColorsFor(AppThemeMode.LIGHT)
        val dark = extraColorsFor(AppThemeMode.DARK)
        val sepia = extraColorsFor(AppThemeMode.SEPIA)

        assertEquals(Color(0xFFD96B8A), light.userBubbleBg)
        assertEquals(Color(0xFF363C4A), dark.userBubbleBg)
        assertEquals(Color(0xFFA86454), sepia.userBubbleBg)

        assertEquals(Color(0xFFF4EDE0), sepia.cardSurface)
        assertEquals(Color(0xFF252A34), dark.cardSurface)
        assertEquals(Color(0xFFFFFFFF), light.cardSurface)
    }
}
