package fenvor.financa.core.designsystem.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.core.content.edit

/**
 * The user's light/dark choice, kept on the device. Dark unless the user picks light; the phone's
 * own dark mode setting is ignored.
 */
class ThemeSetting(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var isDark: Boolean
        get() = prefs.getBoolean(KEY_DARK, true)
        set(value) {
            prefs.edit { putBoolean(KEY_DARK, value) }
            syncSystem(value)
        }

    /**
     * Android 12+ remembers a per-app night mode, which the system splash and the -night resources
     * follow, so the app opens in the chosen colors. The activity handles uiMode changes itself
     * (manifest), so this does not recreate it. Older versions keep the phone's mode for the splash.
     */
    fun syncSystem(dark: Boolean = isDark) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(UiModeManager::class.java)
                .setApplicationNightMode(if (dark) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO)
        }
    }

    private companion object {
        const val KEY_DARK = "dark_theme"
    }
}
