package io.github.fernandoscarabeli.uflamobile.data.local

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** [SYSTEM] segue o celular. */
enum class ThemeChoice { SYSTEM, LIGHT, DARK }

private const val KEY = "theme"

/** O tema escolhido. É do aparelho, então continua depois de sair. Lido na hora, pra tela não piscar ao abrir. */
class ThemeSetting(private val context: Context) {
    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _choice = MutableStateFlow(
        ThemeChoice.entries.find { it.name == preferences.getString(KEY, null) } ?: ThemeChoice.SYSTEM
    )
    val choice: StateFlow<ThemeChoice> = _choice.asStateFlow()

    fun choose(choice: ThemeChoice) {
        preferences.edit { putString(KEY, choice.name) }
        _choice.value = choice
        // Do Android 12 em diante, a tela de abertura também acompanha.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(UiModeManager::class.java).setApplicationNightMode(
                when (choice) {
                    ThemeChoice.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                    ThemeChoice.LIGHT -> UiModeManager.MODE_NIGHT_NO
                    ThemeChoice.DARK -> UiModeManager.MODE_NIGHT_YES
                }
            )
        }
    }
}
