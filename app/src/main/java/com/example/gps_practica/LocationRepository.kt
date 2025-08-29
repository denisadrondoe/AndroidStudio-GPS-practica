package com.example.gps_practica
import androidx.lifecycle.LiveData

class LocationRepository(private val locationDao: LocationDao) {

    val allLocations: LiveData<List<LocationEntity>> = locationDao.getAllLocations()

    suspend fun insert(location: LocationEntity) {
        locationDao.insert(location)
    }

    // Returnează locațiile pentru un anumit device
    fun getLocationsForDevice(deviceId: Int): LiveData<List<LocationEntity>> {
        return locationDao.getLocationsForDevice(deviceId)
    }
    // ➕ NOU: device-uri distincte
    fun getDistinctDeviceIds(): LiveData<List<Int>> {
        return locationDao.getDistinctDeviceIds()
    }

    // ➕ NOU: locații pentru mai multe device-uri
    fun getLocationsForDevices(deviceIds: List<Int>): LiveData<List<LocationEntity>> {
        return locationDao.getLocationsForDevices(deviceIds)
    }

    // Inserare cu deviceId
    suspend fun insert(latitude: Double, longitude: Double, timestamp: String, deviceId: Int) {
        val location = LocationEntity(
            latitude = latitude,
            longitude = longitude,
            timestamp = timestamp,
            deviceId = deviceId
        )
        locationDao.insert(location)
    }
    suspend fun clearAll() {
        locationDao.clearAll()
    }
}
