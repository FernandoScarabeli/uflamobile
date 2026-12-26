package io.github.fernandoscarabeli.uflamobile.ui

import io.github.fernandoscarabeli.uflamobile.data.RefreshResult
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import java.time.Clock
import java.time.Duration
import java.time.Instant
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

    private fun newViewModel() = StudentViewModel(
        student,
        download = {
            downloads++
            answer()
        },
        eraseSession = { student.value = null },
        saveAbsence = { _, _, _ -> },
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
}
