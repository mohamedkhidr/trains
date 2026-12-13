package com.enr.trains.data.station

import com.enr.trains.data.local.AppPreferenceDao
import com.enr.trains.data.local.AppPreferenceEntity

data class SavedStationSelection(
    val departureStationId: Long? = null,
    val arrivalStationId: Long? = null,
)

interface SearchPreferencesStore {
    suspend fun loadSelection(): SavedStationSelection
    suspend fun saveSelection(departureStationId: Long?, arrivalStationId: Long?)
}

class RoomSearchPreferencesStore(
    private val preferenceDao: AppPreferenceDao,
) : SearchPreferencesStore {

    override suspend fun loadSelection(): SavedStationSelection = SavedStationSelection(
        departureStationId = preferenceDao.get(KEY_DEPARTURE_STATION_ID)?.toLongOrNull(),
        arrivalStationId = preferenceDao.get(KEY_ARRIVAL_STATION_ID)?.toLongOrNull(),
    )

    override suspend fun saveSelection(departureStationId: Long?, arrivalStationId: Long?) {
        preferenceDao.set(
            AppPreferenceEntity(
                key = KEY_DEPARTURE_STATION_ID,
                value = departureStationId?.toString().orEmpty(),
            ),
        )
        preferenceDao.set(
            AppPreferenceEntity(
                key = KEY_ARRIVAL_STATION_ID,
                value = arrivalStationId?.toString().orEmpty(),
            ),
        )
    }

    companion object {
        const val KEY_DEPARTURE_STATION_ID = "search_departure_station_id"
        const val KEY_ARRIVAL_STATION_ID = "search_arrival_station_id"
    }
}
