package com.vipuljha.brim.designsystem

import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.designsystem.components.DayWindowSegment
import com.vipuljha.brim.designsystem.components.clampStep
import com.vipuljha.brim.designsystem.components.hourWheelValues
import com.vipuljha.brim.designsystem.components.minuteWheelValues
import com.vipuljha.brim.designsystem.components.snapToStep
import com.vipuljha.brim.designsystem.components.windowSegments
import com.vipuljha.brim.designsystem.water.isTextOnWater
import com.vipuljha.brim.designsystem.water.surfaceY
import org.junit.Test

class DesignMathTest {
    @Test
    fun waterNeverRisesIntoTheTextZone() {
        assertThat(surfaceY(level = 0f, height = 320f, textZone = 118f)).isEqualTo(320f)
        assertThat(surfaceY(level = 1f, height = 320f, textZone = 118f)).isEqualTo(118f)
        assertThat(surfaceY(level = 1.6f, height = 320f, textZone = 118f)).isEqualTo(118f)
        assertThat(surfaceY(level = 0.75f, height = 320f, textZone = 118f)).isWithin(0.01f).of(168.5f)
    }

    @Test
    fun bottomTextTurnsWhiteOnceSeventyDpOfWaterIsUnderIt() {
        assertThat(isTextOnWater(surfaceY = 168f, height = 320f)).isTrue()
        assertThat(isTextOnWater(surfaceY = 260f, height = 320f)).isFalse()
    }

    @Test
    fun stepperClampsToItsRange() {
        assertThat(clampStep(value = 2000, delta = 250, min = 500, max = 6000)).isEqualTo(2250)
        assertThat(clampStep(value = 5900, delta = 250, min = 500, max = 6000)).isEqualTo(6000)
        assertThat(clampStep(value = 600, delta = -250, min = 500, max = 6000)).isEqualTo(500)
    }

    @Test
    fun sliderSnapsToFiftyMillilitres() {
        assertThat(snapToStep(raw = 412f, step = 50, min = 50, max = 1000)).isEqualTo(400)
        assertThat(snapToStep(raw = 426f, step = 50, min = 50, max = 1000)).isEqualTo(450)
        assertThat(snapToStep(raw = -30f, step = 50, min = 50, max = 1000)).isEqualTo(50)
        assertThat(snapToStep(raw = 1300f, step = 50, min = 50, max = 1000)).isEqualTo(1000)
    }

    @Test
    fun timeWheelOffersFiveMinuteStepsAndTwelveOrTwentyFourHours() {
        assertThat(minuteWheelValues()).containsExactly(0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55).inOrder()
        assertThat(hourWheelValues(is24Hour = true)).hasSize(24)
        assertThat(hourWheelValues(is24Hour = false)).containsExactly(12, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11).inOrder()
    }

    @Test
    fun activeHoursBarSplitsOvernightWindows() {
        assertThat(windowSegments(startMinute = 7 * 60 + 30, endMinute = 22 * 60 + 30))
            .containsExactly(DayWindowSegment(450f / 1440f, 1350f / 1440f))
        assertThat(windowSegments(startMinute = 22 * 60, endMinute = 6 * 60))
            .containsExactly(DayWindowSegment(0f, 360f / 1440f), DayWindowSegment(1320f / 1440f, 1f))
    }
}
