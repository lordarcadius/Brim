package com.vipuljha.brim.di

import com.vipuljha.brim.ui.DebugPanel
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
abstract class DebugPanelsModule {
    /** Empty in release; the debug source set adds the Design Lab. */
    @Multibinds
    abstract fun debugPanels(): Set<DebugPanel>
}
