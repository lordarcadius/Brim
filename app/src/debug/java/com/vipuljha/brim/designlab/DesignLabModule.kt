package com.vipuljha.brim.designlab

import com.vipuljha.brim.data.ClockShift
import com.vipuljha.brim.ui.DebugPanel
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
abstract class DesignLabModule {
    @Binds
    @IntoSet
    abstract fun designLab(panel: DesignLabPanel): DebugPanel

    @Binds
    abstract fun clockShift(shift: DebugClockShift): ClockShift
}
