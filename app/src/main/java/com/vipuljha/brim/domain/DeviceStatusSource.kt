package com.vipuljha.brim.domain

import com.vipuljha.brim.model.DeviceStatus
import kotlinx.coroutines.flow.StateFlow

/** The phone's reminder-related permissions. Call [refresh] when the user may have changed them. */
interface DeviceStatusSource {
    val status: StateFlow<DeviceStatus>

    fun refresh()
}
