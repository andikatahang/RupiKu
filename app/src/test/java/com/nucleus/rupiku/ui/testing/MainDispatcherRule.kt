package com.nucleus.rupiku.ui.testing

import com.nucleus.rupiku.ui.common.minMorphLoadingMs
import com.nucleus.rupiku.ui.common.voiceErrorHoldMs
import com.nucleus.rupiku.ui.common.voiceSuccessHoldMs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        minMorphLoadingMs = 0L
        voiceSuccessHoldMs = 0L
        voiceErrorHoldMs = 0L
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
        minMorphLoadingMs = 1_000L
        voiceSuccessHoldMs = 620L
        voiceErrorHoldMs = 900L
    }
}
