package io.github.fernandoscarabeli.uflamobile

import android.app.Application
import io.github.fernandoscarabeli.uflamobile.data.StudentRepository
import io.github.fernandoscarabeli.uflamobile.data.local.ThemeSetting
import io.github.fernandoscarabeli.uflamobile.notifications.NotificationSettings
import io.github.fernandoscarabeli.uflamobile.notifications.Notifier

class UflaMobileApp : Application() {
    val repository: StudentRepository by lazy { StudentRepository.create(this) }
    val theme: ThemeSetting by lazy { ThemeSetting(this) }
    val notificationSettings: NotificationSettings by lazy { NotificationSettings(this) }
    val notifier: Notifier by lazy {
        Notifier(
            this,
            notificationSettings,
            repository.student,
            repository.expiredUsername,
            repository::check,
            repository::checkMenus
        )
    }
}
