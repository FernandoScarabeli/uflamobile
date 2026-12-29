package io.github.fernandoscarabeli.uflamobile.ui

import io.github.fernandoscarabeli.uflamobile.data.RefreshResult
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.data.StudentEditor
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityKind
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StudentViewModelTest {
    private val student = MutableStateFlow<StudentData?>(null)
    private var now = Instant.parse("2030-03-04T12:00:00Z")
    private var downloads = 0
    private var menuAnswer: suspend (LocalDate) -> SourceError? = { null }
    private var answer: suspend () -> RefreshResult = { RefreshResult(null, null) }

    private val clock = object : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC

        override fun withZone(zone: ZoneId) = this

        override fun instant() = now
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val changes = mutableListOf<String>()
    private val editor = object : StudentEditor {
        override suspend fun setAbsence(enrollmentId: String, day: LocalDate, isAbsent: Boolean) {
            changes += "falta $enrollmentId $isAbsent"
        }

        override suspend fun createActivity(activity: Activity) {
            changes += "criou ${activity.title}"
        }

        override suspend fun editActivity(original: Activity, edited: Activity) {
            changes += "${original.title} virou ${edited.title}"
        }

        override suspend fun deleteActivity(activity: Activity) {
            changes += "apagou ${activity.id}"
        }

        override suspend fun restoreActivity(id: String) {
            changes += "restaurou $id"
        }

        override suspend fun setHandedIn(id: String, isHandedIn: Boolean) {
            changes += "entregou $id $isHandedIn"
        }

        override suspend fun resolveChangedDue(activity: Activity, useNewDue: Boolean) {
            changes += "data nova $useNewDue"
        }
    }

    private fun newViewModel() = StudentViewModel(
        student,
        download = {
            downloads++
            answer()
        },
        downloadMenus = { menuAnswer(it) },
        eraseSession = { student.value = null },
        editor = editor,
        clock = clock
    )

    @Test
    fun `updates once when someone signs in, not when the data changes`() {
        val viewModel = newViewModel()
        assertEquals(Session.SignedOut, viewModel.session.value)
        assertEquals(0, downloads)

        student.value = NewStudent
        student.value = SampleStudent

        assertEquals(Session.SignedIn(SampleStudent), viewModel.session.value)
        assertEquals(1, downloads)
    }

    @Test
    fun `keeps the error of each site until the next try`() {
        student.value = SampleStudent
        answer = { RefreshResult(null, SourceError.UNAVAILABLE) }
        val viewModel = newViewModel()
        assertEquals(UpdateState(moodleError = SourceError.UNAVAILABLE), viewModel.update.value)

        val response = CompletableDeferred<RefreshResult>()
        answer = { response.await() }
        viewModel.refresh()
        viewModel.refresh()

        assertEquals(UpdateState(isUpdating = true), viewModel.update.value)
        assertEquals(2, downloads)
    }

    @Test
    fun `coming back to the app updates only old data`() {
        student.value = SampleStudent
        val viewModel = newViewModel()

        now += Duration.ofMinutes(14)
        viewModel.refreshIfStale()
        assertEquals(1, downloads)

        now += Duration.ofMinutes(1)
        viewModel.refreshIfStale()
        assertEquals(2, downloads)
    }

    @Test
    fun `reopening the app soon after an update does not download again`() {
        student.value = SampleStudent.copy(sigUpdatedAt = now, moodleUpdatedAt = now)
        now += Duration.ofMinutes(5)
        val viewModel = newViewModel()
        assertEquals(0, downloads)
        assertEquals(UpdateState(), viewModel.update.value)

        now += Duration.ofMinutes(10)
        viewModel.refreshIfStale()
        assertEquals(1, downloads)
    }

    @Test
    fun `one site without a recent update is enough to download`() {
        student.value = SampleStudent.copy(sigUpdatedAt = now, moodleUpdatedAt = null)
        newViewModel()
        assertEquals(1, downloads)
    }

    @Test
    fun `signing out stops the update in progress`() {
        student.value = SampleStudent
        val response = CompletableDeferred<RefreshResult>()
        answer = { response.await() }
        val viewModel = newViewModel()

        viewModel.signOut()
        response.complete(RefreshResult(SourceError.OFFLINE, null))
        now += Duration.ofHours(1)
        viewModel.refreshIfStale()

        assertEquals(Session.SignedOut, viewModel.session.value)
        assertEquals(UpdateState(), viewModel.update.value)
        assertEquals(1, downloads)
    }

    @Test
    fun `sends each change to the right place`() {
        val viewModel = newViewModel()
        val exam = Activity("1", ActivityKind.EXAM, "Prova", null, null)

        viewModel.setAbsence("77", LocalDate.of(2030, 3, 4), isAbsent = true)
        viewModel.saveActivity(null, exam)
        viewModel.saveActivity(exam, exam.copy(title = "Provão"))
        viewModel.setActivityDeleted(exam, isDeleted = true)
        viewModel.setActivityDeleted(exam, isDeleted = false)
        viewModel.setHandedIn(exam, isHandedIn = true)
        viewModel.resolveChangedDue(exam, useNewDue = true)

        assertEquals(
            listOf(
                "falta 77 true",
                "criou Prova",
                "Prova virou Provão",
                "apagou 1",
                "restaurou 1",
                "entregou 1 true",
                "data nova true"
            ),
            changes
        )
    }

    @Test
    fun `a week of menus fails without touching the rest`() {
        val viewModel = newViewModel()
        menuAnswer = { SourceError.OFFLINE }
        viewModel.loadMenus(LocalDate.of(2030, 3, 11))
        assertEquals(UpdateState(restaurantError = SourceError.OFFLINE), viewModel.update.value)

        menuAnswer = { null }
        viewModel.loadMenus(LocalDate.of(2030, 3, 18))
        assertEquals(UpdateState(), viewModel.update.value)
    }
}
