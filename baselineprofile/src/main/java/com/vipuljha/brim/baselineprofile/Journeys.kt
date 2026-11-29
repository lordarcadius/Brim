package com.vipuljha.brim.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

const val PACKAGE = "com.vipuljha.brim"
private const val WAIT_MILLIS = 5_000L

/** Finishes onboarding if a fresh install shows it, so every journey starts on Home. */
fun MacrobenchmarkScope.skipOnboarding() {
    if (device.wait(Until.hasObject(By.text("Get started")), 1_500L) != true) return
    device.findObject(By.text("Get started")).click()
    repeat(2) {
        device.wait(Until.hasObject(By.text("Continue")), WAIT_MILLIS)
        device.findObject(By.text("Continue"))?.click()
    }
    device.wait(Until.hasObject(By.text("Skip for now")), WAIT_MILLIS)
    device.findObject(By.text("Skip for now"))?.click()
    device.wait(Until.hasObject(By.text("Home")), WAIT_MILLIS)
}

/** Taps a tab. Screen titles repeat the tab's label, so it picks the match lowest on screen. */
fun MacrobenchmarkScope.openTab(label: String) {
    device.wait(Until.hasObject(By.text(label)), WAIT_MILLIS)
    device.findObjects(By.text(label)).maxByOrNull { it.visibleBounds.top }?.click()
    device.waitForIdle()
}

/** Opens a sheet from the control labelled [label] and closes it with Back. */
fun MacrobenchmarkScope.openAndCloseSheet(label: String) {
    device.findObject(By.text(label))?.click() ?: return
    device.waitForIdle()
    device.pressBack()
    device.waitForIdle()
}

/** Swipes the screen up and back down. Coordinates, not nodes: Compose replaces nodes mid-gesture. */
fun MacrobenchmarkScope.scrollScreen() {
    device.waitForIdle()
    val x = device.displayWidth / 2
    val top = device.displayHeight / 4
    val bottom = device.displayHeight * 3 / 4
    device.swipe(x, bottom, x, top, SWIPE_STEPS)
    device.waitForIdle()
    device.swipe(x, top, x, bottom, SWIPE_STEPS)
    device.waitForIdle()
}

private const val SWIPE_STEPS = 30
