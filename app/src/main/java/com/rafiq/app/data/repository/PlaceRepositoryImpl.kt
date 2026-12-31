package com.rafiq.app.data.repository

import com.rafiq.app.data.local.EquippedPlaceEntity
import com.rafiq.app.data.local.PlaceDao
import com.rafiq.app.domain.repository.PlaceRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class PlaceRepositoryImpl @Inject constructor(
    private val placeDao: PlaceDao
) : PlaceRepository {
    override fun getAllPlaces(): Flow<List<EquippedPlaceEntity>> {
        return placeDao.getAllPlaces()
    }

    override suspend fun getPlaceById(id: String): EquippedPlaceEntity? {
        return placeDao.getPlaceById(id)
    }

    override suspend fun insertPlace(place: EquippedPlaceEntity) {
        placeDao.insertPlace(place)
    }

    override suspend fun deletePlace(place: EquippedPlaceEntity) {
        placeDao.deletePlace(place)
    }
}
