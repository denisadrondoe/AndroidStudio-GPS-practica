package com.example.gps_practica

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface LocationDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(location: LocationEntity)

    @Query("SELECT * FROM locations ORDER BY id ASC")
    fun getAllLocations(): LiveData<List<LocationEntity>>

    @Query("SELECT * FROM locations WHERE deviceId = :deviceId ORDER BY id ASC")
    fun getLocationsForDevice(deviceId: Int): LiveData<List<LocationEntity>>

    // ➕ NOU: toate device-urile distincte existente în DB
    @Query("SELECT DISTINCT deviceId FROM locations ORDER BY deviceId ASC")
    fun getDistinctDeviceIds(): LiveData<List<Int>>

    // ➕ NOU: locații pentru o listă de dispozitive (multi-select)
    @Query("SELECT * FROM locations WHERE deviceId IN (:deviceIds) ORDER BY id ASC")
    fun getLocationsForDevices(deviceIds: List<Int>): LiveData<List<LocationEntity>>

    @Query("DELETE FROM locations")
    suspend fun clearAll()
}


