package io.github.fernandoscarabeli.uflamobile

import android.app.Application
import io.github.fernandoscarabeli.uflamobile.data.StudentRepository
import io.github.fernandoscarabeli.uflamobile.data.local.ThemeSetting

class UflaMobileApp : Application() {
    val repository: StudentRepository by lazy { StudentRepository.create(this) }
    val theme: ThemeSetting by lazy { ThemeSetting(this) }
}
