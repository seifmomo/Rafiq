package com.rafiq.app.domain.repository

import com.rafiq.app.data.local.EquippedPlaceEntity
import kotlinx.coroutines.flow.Flow

interface PlaceRepository {
    fun getAllPlaces(): Flow<List<EquippedPlaceEntity>>
    suspend fun getPlaceById(id: String): EquippedPlaceEntity?
    suspend fun insertPlace(place: EquippedPlaceEntity)
    suspend fun deletePlace(place: EquippedPlaceEntity)
}
