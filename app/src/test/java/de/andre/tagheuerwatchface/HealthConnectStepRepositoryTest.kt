package de.andre.tagheuerwatchface

import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HealthConnectStepRepositoryTest {
    @Test
    fun `error clears cached value so sensor fallback is used`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val values = mutableListOf<Long?>()
        var now = 0L
        var calls = 0
        val source = FakeSource {
            calls++
            if (calls == 1) 100L else throw IllegalStateException("error")
        }
        val repository = repository(scope, values, source) { now }

        repository.refreshIfDue(date(29))
        now += 61_000L
        repository.refreshIfDue(date(29))

        assertEquals(listOf(100L, null), values)
        scope.cancel()
    }

    @Test
    fun `date change supersedes an in-flight request`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val values = mutableListOf<Long?>()
        val firstGate = CompletableDeferred<Long?>()
        var calls = 0
        val source = FakeSource {
            calls++
            if (calls == 1) firstGate.await() else 200L
        }
        val repository = repository(scope, values, source) { 0L }

        repository.refreshIfDue(date(29))
        repository.refreshIfDue(date(30))
        firstGate.complete(100L)
        yield()

        assertEquals(listOf(200L), values)
        scope.cancel()
    }

    @Test
    fun `cancellation does not emit a result`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val values = mutableListOf<Long?>()
        val gate = CompletableDeferred<Long?>()
        val source = FakeSource { gate.await() }
        val repository = repository(scope, values, source) { 0L }

        repository.refreshIfDue(date(29))
        scope.cancel()
        gate.complete(100L)
        yield()

        assertTrue(values.isEmpty())
    }

    private fun repository(
        scope: CoroutineScope,
        values: MutableList<Long?>,
        source: HealthConnectStepSource,
        clock: () -> Long
    ) = HealthConnectStepRepository(
        context = RuntimeEnvironment.getApplication(),
        scope = scope,
        onStepsChanged = { values += it },
        source = source,
        nowElapsedRealtime = clock
    )

    private fun date(day: Int): ZonedDateTime =
        ZonedDateTime.of(2026, 12, day, 12, 0, 0, 0, ZoneId.of("Europe/Berlin"))

    private class FakeSource(
        private val block: suspend (ZonedDateTime) -> Long?
    ) : HealthConnectStepSource {
        override suspend fun readStepsToday(dateTime: ZonedDateTime): Long? = block(dateTime)
    }
}
