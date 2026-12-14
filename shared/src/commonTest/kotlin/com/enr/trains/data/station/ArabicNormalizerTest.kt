package com.enr.trains.data.station

import kotlin.test.Test
import kotlin.test.assertEquals

class ArabicNormalizerTest {

    @Test
    fun normalizesAlefTaaMarbutaAlefMaqsuraAndHarakat() {
        assertEquals("الاسكندريه", normalizeArabic("الإسكندرية"))
        assertEquals("القاهره", normalizeArabic("القاهرة"))
        assertEquals("اسوان", normalizeArabic("أسوان"))
        assertEquals("المعادي", normalizeArabic("المعادى"))
        assertEquals("طنطا", normalizeArabic("طَنْطَا"))
        assertEquals("محطه رمسيس", normalizeArabic("  مَحَطَّة   رَمْسِـيس  "))
    }

    @Test
    fun handlesLatinCaseAndBlankInput() {
        assertEquals("cairo", normalizeArabic("  Cairo  "))
        assertEquals("sidi gaber", normalizeArabic("Sidi   Gaber"))
        assertEquals("", normalizeArabic("   "))
    }
}
