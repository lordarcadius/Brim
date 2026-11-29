package com.vipuljha.brim.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Records the startup path and the main journeys: logging, every tab, and the Reminders screen. */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(packageName = PACKAGE, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        skipOnboarding()
        device.findObject(By.textStartsWith("Log "))?.click()
        device.waitForIdle()
        openAndCloseSheet("Other")
        openTab("Dashboard")
        scrollScreen()
        openTab("History")
        scrollScreen()
        openTab("Settings")
        device.findObject(By.textStartsWith("On · every"))?.click()
        device.waitForIdle()
        scrollScreen()
        device.pressBack()
        openTab("Home")
    }
}
