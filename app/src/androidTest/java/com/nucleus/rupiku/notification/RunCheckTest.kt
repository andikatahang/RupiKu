package com.nucleus.rupiku.notification

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

class IdleWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = Result.success()
}

@RunWith(AndroidJUnit4::class)
class RunCheckTest {
    private fun worker(attempt: Int = 0) =
        TestListenableWorkerBuilder<IdleWorker>(ApplicationProvider.getApplicationContext<Context>())
            .setRunAttemptCount(attempt)
            .build()

    @Test
    fun errorDicobaUlangLaluMenyerah() = runBlocking {
        assertEquals(ListenableWorker.Result.retry(), worker().runCheck { error("gagal") })
        assertEquals(ListenableWorker.Result.failure(), worker(attempt = 3).runCheck { error("gagal") })
    }

    @Test
    fun pembatalanDilemparUlang() = runBlocking {
        val failure = runCatching { worker().runCheck { throw CancellationException() } }.exceptionOrNull()

        assertTrue(failure is CancellationException)
    }
}
