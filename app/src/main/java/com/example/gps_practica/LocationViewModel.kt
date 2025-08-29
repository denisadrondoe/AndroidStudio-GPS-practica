package com.example.gps_practica

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel


class LocationViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: LocationRepository
    val allLocations: LiveData<List<LocationEntity>>

    // ➕ NOU: listă de device-uri distincte (pt TopBar/UI)
    val deviceIds: LiveData<List<Int>>

    init {
        val dao = LocationDatabase.getDatabase(application).locationDao()
        repository = LocationRepository(dao)
        allLocations = repository.allLocations
        deviceIds = repository.getDistinctDeviceIds()
    }

    fun addLocation(latitude: Double, longitude: Double, timestamp: String, deviceId: Int) {
        viewModelScope.launch {
            repository.insert(
                LocationEntity(
                    latitude = latitude,
                    longitude = longitude,
                    timestamp = timestamp,
                    deviceId = deviceId
                )
            )
        }
    }

    fun getLocationsForDevice(deviceId: Int): LiveData<List<LocationEntity>> {
        return repository.getLocationsForDevice(deviceId)
    }

    // ➕ util pentru multi-select (dacă vei vrea)
    fun getLocationsForDevices(deviceIds: List<Int>): LiveData<List<LocationEntity>> {
        return repository.getLocationsForDevices(deviceIds)
    }
    fun clearAll() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }
}
