package io.github.fernandoscarabeli.uflamobile.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.annotation.StringRes
import androidx.core.content.edit
import io.github.fernandoscarabeli.uflamobile.R
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Os avisos que o aluno liga e desliga. Cada um é também um canal nas configurações do Android. */
enum class NotificationKind(val channelId: String, @param:StringRes val label: Int, @param:StringRes val detail: Int) {
    NEWS("news", R.string.notifications_news, R.string.notifications_news_detail),
    REMINDERS("reminders", R.string.notifications_reminders, R.string.notifications_reminders_detail),
    MENU("menu", R.string.notifications_menu, R.string.notifications_menu_detail)
}

private const val ASKED_KEY = "notifications_asked"
private const val REMINDED_KEY = "notifications_reminded_on"

/** O que o aluno escolheu, que continua depois de sair, e o que o Android deixa. */
class NotificationSettings(context: Context) {
    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val _chosen =
        MutableStateFlow(NotificationKind.entries.filter { preferences.getBoolean(it.channelId, true) }.toSet())
    val chosen: StateFlow<Set<NotificationKind>> = _chosen.asStateFlow()

    /** Último dia em que o lembrete já foi conferido. */
    var remindedOn: LocalDate?
        get() = preferences.getString(REMINDED_KEY, null)?.let(LocalDate::parse)
        set(value) = preferences.edit { putString(REMINDED_KEY, value?.toString()) }

    init {
        manager.createNotificationChannels(
            NotificationKind.entries.map {
                NotificationChannel(it.channelId, context.getString(it.label), NotificationManager.IMPORTANCE_DEFAULT)
            }
        )
    }

    fun choose(kinds: Set<NotificationKind>) {
        preferences.edit { NotificationKind.entries.forEach { putBoolean(it.channelId, it in kinds) } }
        _chosen.value = kinds
    }

    /** Os que o Android deixa aparecer. */
    fun allowed(): Set<NotificationKind> = if (manager.areNotificationsEnabled()) {
        NotificationKind.entries.filter {
            manager.getNotificationChannel(it.channelId)?.importance != NotificationManager.IMPORTANCE_NONE
        }.toSet()
    } else {
        emptySet()
    }

    fun isOn(kind: NotificationKind) = kind in chosen.value && kind in allowed()

    /** Verdadeiro só na primeira vez: a permissão é pedida sem o aluno tocar em nada uma vez só. */
    fun takeFirstAsk(): Boolean {
        val isFirst = !preferences.getBoolean(ASKED_KEY, false)
        if (isFirst) preferences.edit { putBoolean(ASKED_KEY, true) }
        return isFirst
    }
}
