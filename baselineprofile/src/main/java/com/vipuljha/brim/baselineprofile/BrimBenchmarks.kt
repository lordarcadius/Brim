package com.vipuljha.brim.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Cold start, switching to the Dashboard, and scrolling Settings, without and with the baseline
 * profile. Numbers from an emulator only show the difference the profile makes.
 */
@RunWith(AndroidJUnit4::class)
class BrimBenchmarks {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test fun coldStartWithoutProfile() = coldStart(CompilationMode.None())

    @Test fun coldStartWithProfile() = coldStart(CompilationMode.Partial(BaselineProfileMode.Require))

    @Test fun openDashboardWithoutProfile() = openDashboard(CompilationMode.None())

    @Test fun openDashboardWithProfile() = openDashboard(CompilationMode.Partial(BaselineProfileMode.Require))

    // Settings is always long enough to scroll; a fresh install's Dashboard is not.
    @Test fun scrollSettingsWithProfile() = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(BaselineProfileMode.Require),
        iterations = ITERATIONS,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            skipOnboarding()
            openTab("Settings")
        }
    ) { scrollScreen() }

    private fun coldStart(mode: CompilationMode) = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = mode,
        startupMode = StartupMode.COLD,
        iterations = ITERATIONS,
        setupBlock = { pressHome() }
    ) { startActivityAndWait() }

    private fun openDashboard(mode: CompilationMode) = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = mode,
        iterations = ITERATIONS,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            skipOnboarding()
            openTab("Home")
        }
    ) {
        openTab("Dashboard")
        openTab("Home")
    }

    private companion object {
        const val ITERATIONS = 5
    }
}
