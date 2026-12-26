package io.github.fernandoscarabeli.uflamobile.ui.schedule

import io.github.fernandoscarabeli.uflamobile.domain.ClassSession
import io.github.fernandoscarabeli.uflamobile.ui.components.ClassMoment
import io.github.fernandoscarabeli.uflamobile.ui.minutesUntil
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

private const val SOON_MINUTES = 60

/** Só as aulas de hoje têm andamento. Online não tem hora marcada de verdade, então nunca está "agora". */
fun ClassSession.momentOn(day: LocalDate, now: LocalDateTime): ClassMoment {
    if (isOnline || day != now.toLocalDate()) return ClassMoment.Later
    val startsAt = day.atTime(start)
    val endsAt = day.atTime(end)
    return when {
        now >= endsAt -> ClassMoment.Past

        now >= startsAt -> {
            val progress =
                Duration.between(startsAt, now).seconds.toFloat() / Duration.between(startsAt, endsAt).seconds
            ClassMoment.Now(progress, now.minutesUntil(endsAt))
        }

        now.minutesUntil(startsAt) < SOON_MINUTES -> ClassMoment.Soon(now.minutesUntil(startsAt))

        else -> ClassMoment.Later
    }
}
