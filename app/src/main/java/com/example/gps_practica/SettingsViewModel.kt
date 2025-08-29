package com.example.gps_practica

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import android.graphics.Color as AColor

class SettingsViewModel : ViewModel() {
    var minDistanceMeters = mutableStateOf(5f)

    fun updateSettings( newDistance: Float) {
        minDistanceMeters.value = newDistance
    }

    fun setMinDistance(newDistance: Float) {
        minDistanceMeters.value = newDistance
    }

    private val _selectedDeviceIds = MutableLiveData<Set<Int>>(emptySet())
    val selectedDeviceIds: LiveData<Set<Int>> = _selectedDeviceIds

    private val _deviceColors = MutableLiveData<Map<Int, Int>>(emptyMap())
    val deviceColors: LiveData<Map<Int, Int>> = _deviceColors

    val palette: List<Int> = listOf(
        AColor.RED, AColor.BLUE, AColor.GREEN, AColor.MAGENTA, AColor.CYAN,
        AColor.YELLOW, AColor.DKGRAY, AColor.BLACK
    )

    fun setSelectedDevices(newSet: Set<Int>) {
        _selectedDeviceIds.value = newSet
    }

    fun toggleDevice(id: Int, checked: Boolean) {
        val cur = _selectedDeviceIds.value ?: emptySet()
        _selectedDeviceIds.value = if (checked) cur + id else cur - id
    }

    fun getColorForDevice(deviceId: Int): Int {
        val map = _deviceColors.value ?: emptyMap()
        val existing = map[deviceId]
        if (existing != null) return existing

        val nextIndex = map.size % palette.size
        val assigned = palette[nextIndex]
        _deviceColors.value = map + (deviceId to assigned)
        return assigned
    }

    fun setColorForDevice(deviceId: Int, colorInt: Int) {
        val map = _deviceColors.value ?: emptyMap()
        _deviceColors.value = map + (deviceId to colorInt)
    }
}
