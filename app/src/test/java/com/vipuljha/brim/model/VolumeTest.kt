package com.vipuljha.brim.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class VolumeTest {
    @Test
    fun oneFluidOunce_is29Point5735Millilitres() {
        assertThat(Volume.ofFlOz(1.0).ml).isEqualTo(30)
        assertThat(Volume(2000).flOz).isWithin(0.001).of(67.628)
    }

    @Test
    fun fromFluidOunces_roundsToTheNearestMillilitre() {
        assertThat(Volume.ofFlOz(8.0)).isEqualTo(Volume(237))
        assertThat(Volume.ofFlOz(67.6)).isEqualTo(Volume(1999))
    }

    @Test
    fun inUnit_returnsTheAmountInThatUnit() {
        assertThat(Volume(250).inUnit(VolumeUnit.ML)).isEqualTo(250.0)
        assertThat(Volume(250).inUnit(VolumeUnit.FL_OZ)).isWithin(0.001).of(8.454)
    }

    @Test
    fun of_convertsFromEitherUnit() {
        assertThat(Volume.of(330.0, VolumeUnit.ML)).isEqualTo(Volume(330))
        assertThat(Volume.of(16.0, VolumeUnit.FL_OZ)).isEqualTo(Volume(473))
    }

    @Test
    fun arithmeticAndComparison() {
        assertThat(Volume(250) + Volume(330)).isEqualTo(Volume(580))
        assertThat(Volume(500) - Volume(150)).isEqualTo(Volume(350))
        assertThat(Volume(500)).isGreaterThan(Volume(499))
        assertThat(listOf(Volume(1), Volume(2), Volume(3)).sum()).isEqualTo(Volume(6))
        assertThat(emptyList<Volume>().sum()).isEqualTo(Volume.ZERO)
    }
}
