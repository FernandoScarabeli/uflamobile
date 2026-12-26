package io.github.fernandoscarabeli.uflamobile

import android.app.Application
import io.github.fernandoscarabeli.uflamobile.data.StudentRepository

class UflaMobileApp : Application() {
    val repository: StudentRepository by lazy { StudentRepository.create(this) }
}
