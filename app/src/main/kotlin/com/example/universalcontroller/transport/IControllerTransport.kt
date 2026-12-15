package com.example.universalcontroller.transport

import com.example.universalcontroller.model.ControllerProfile
import com.example.universalcontroller.model.ControllerState
import kotlinx.coroutines.flow.StateFlow

interface IControllerTransport {
    val mode: TransportMode
    val isConnected: StateFlow<Boolean>
    val latencyMs: StateFlow<Int>
    val statusMessage: StateFlow<String>

    fun start()
    fun stop()
    fun sendState(state: ControllerState, profile: ControllerProfile)
    fun setRumbleCallback(callback: (largeMotor: Int, smallMotor: Int) -> Unit)
}
