package com.vipuljha.brim.model

import kotlin.math.roundToInt

enum class VolumeUnit { ML, FL_OZ }

/** An amount of water, stored as whole millilitres. */
@JvmInline
value class Volume(val ml: Int) : Comparable<Volume> {
    val flOz: Double get() = ml / ML_PER_FL_OZ

    fun inUnit(unit: VolumeUnit): Double = when (unit) {
        VolumeUnit.ML -> ml.toDouble()
        VolumeUnit.FL_OZ -> flOz
    }

    operator fun plus(other: Volume) = Volume(ml + other.ml)

    operator fun minus(other: Volume) = Volume(ml - other.ml)

    override fun compareTo(other: Volume) = ml.compareTo(other.ml)

    override fun toString() = "$ml ml"

    companion object {
        /** One US fluid ounce. */
        const val ML_PER_FL_OZ = 29.5735

        val ZERO = Volume(0)

        fun ofFlOz(flOz: Double) = Volume((flOz * ML_PER_FL_OZ).roundToInt())

        fun of(amount: Double, unit: VolumeUnit): Volume = when (unit) {
            VolumeUnit.ML -> Volume(amount.roundToInt())
            VolumeUnit.FL_OZ -> ofFlOz(amount)
        }
    }
}

fun Iterable<Volume>.sum(): Volume = Volume(sumOf { it.ml })
