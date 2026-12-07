package com.enr.trains

import com.enr.trains.domain.model.OperatingRules
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GreetingTest {
    @Test
    fun greetingContainsAppTitle() {
        assertTrue(Greeting().greet().contains("قطارات مصر"))
    }

    @Test
    fun operatingRulesBlockFridayWhenDisabled() {
        val rules = OperatingRules(runsOnFridays = false, runsOnHolidays = false)
        assertFalse(rules.operatesOn(isFriday = true, isHoliday = false, isEveOfHoliday = false))
        assertTrue(rules.operatesOn(isFriday = false, isHoliday = false, isEveOfHoliday = false))
    }

    @Test
    fun operatingRulesSupportFridayOnlyTrains() {
        val rules = OperatingRules(onlyFridaysAndHolidays = true)
        assertTrue(rules.operatesOn(isFriday = true, isHoliday = false, isEveOfHoliday = false))
        assertFalse(rules.operatesOn(isFriday = false, isHoliday = false, isEveOfHoliday = false))
    }
}
