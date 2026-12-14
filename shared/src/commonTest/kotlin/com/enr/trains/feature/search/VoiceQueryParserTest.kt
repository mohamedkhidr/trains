package com.enr.trains.feature.search

import com.enr.trains.data.station.Station
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class VoiceQueryParserTest {

    private val cairo = Station(19100L, "القاهرة", "القاهره", "Cairo", 30.063, 31.247)
    private val alexandria = Station(21100L, "الإسكندرية", "الاسكندريه", "Alexandria", 31.193, 29.906)
    private val asyut = Station(11800L, "أسيوط", "اسيوط", "Asyut", 27.180, 31.183)
    private val aswan = Station(500L, "أسوان", "اسوان", "Aswan", 24.099, 32.902)
    private val tanta = Station(20200L, "طنطا", "طنطا", "Tanta", 30.786, 31.000)
    private val stations = listOf(cairo, alexandria, asyut, aswan, tanta)

    @Test
    fun parsesSpokenTrainNumberInArabicAndEnglish() {
        val r1 = parseVoiceQuery("قطار 989", stations)
        assertIs<ParsedVoiceQuery.TrainNumber>(r1)
        assertEquals("989", r1.normalizedNumber)

        val r2 = parseVoiceQuery("رقم ٢٠٠٧", stations)
        assertIs<ParsedVoiceQuery.TrainNumber>(r2)
        assertEquals("2007", r2.normalizedNumber)

        val r3 = parseVoiceQuery("train 713_701", stations)
        assertIs<ParsedVoiceQuery.TrainNumber>(r3)
        assertEquals("713_701", r3.normalizedNumber)
    }

    @Test
    fun parsesFormalAndColloquialArabicStationRoutes() {
        val formal = parseVoiceQuery("من القاهرة إلى الإسكندرية", stations)
        assertIs<ParsedVoiceQuery.StationRoute>(formal)
        assertEquals(cairo, formal.departure)
        assertEquals(alexandria, formal.arrival)

        val colloquial = parseVoiceQuery("من اسيوط لاسوان", stations)
        assertIs<ParsedVoiceQuery.StationRoute>(colloquial)
        assertEquals(asyut, colloquial.departure)
        assertEquals(aswan, colloquial.arrival)

        val attachedAl = parseVoiceQuery("من القاهره للاسكندريه", stations)
        assertIs<ParsedVoiceQuery.StationRoute>(attachedAl)
        assertEquals(cairo, attachedAl.departure)
        assertEquals(alexandria, attachedAl.arrival)
    }

    @Test
    fun parsesSingleStationAndUnrecognizedTranscripts() {
        val single = parseVoiceQuery("محطة طنطا", stations)
        assertIs<ParsedVoiceQuery.SingleStation>(single)
        assertEquals(tanta, single.station)

        val unknown = parseVoiceQuery("مرحبا كيف الحال", stations)
        assertIs<ParsedVoiceQuery.Unrecognized>(unknown)
    }
}
