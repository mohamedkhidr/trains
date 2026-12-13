package com.enr.trains.data.station

import com.enr.trains.data.local.AppPreferenceDao
import com.enr.trains.data.local.AppPreferenceEntity
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RoomSearchPreferencesStoreTest {

    private class InMemoryPreferenceDao : AppPreferenceDao {
        val backing = mutableMapOf<String, String>()

        override suspend fun get(key: String): String? = backing[key]

        override suspend fun set(entity: AppPreferenceEntity) {
            backing[entity.key] = entity.value
        }
    }

    @Test
    fun loadSelectionReturnsNullsWhenEmpty() = runTest {
        val store = RoomSearchPreferencesStore(InMemoryPreferenceDao())

        val selection = store.loadSelection()

        assertNull(selection.departureStationId)
        assertNull(selection.arrivalStationId)
    }

    @Test
    fun saveAndLoadSelectionRoundTripsStationIdsAndNulls() = runTest {
        val dao = InMemoryPreferenceDao()
        val store = RoomSearchPreferencesStore(dao)

        store.saveSelection(departureStationId = 19100L, arrivalStationId = 21100L)
        assertEquals("19100", dao.backing[RoomSearchPreferencesStore.KEY_DEPARTURE_STATION_ID])
        assertEquals("21100", dao.backing[RoomSearchPreferencesStore.KEY_ARRIVAL_STATION_ID])
        assertEquals(
            SavedStationSelection(departureStationId = 19100L, arrivalStationId = 21100L),
            store.loadSelection(),
        )

        store.saveSelection(departureStationId = null, arrivalStationId = 500L)
        assertEquals(
            SavedStationSelection(departureStationId = null, arrivalStationId = 500L),
            store.loadSelection(),
        )
    }
}
