package ee.ut.cs.mad.strideset.ui

import ee.ut.cs.mad.strideset.data.model.WeightUnit
import ee.ut.cs.mad.strideset.data.model.toLb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks weight display and the weight input rule: at most two decimals. */
class WeightFormattingTest {
    @Test
    fun wholeNumbersHaveNoDecimals() {
        assertEquals("20", formatWeight(20.0))
        assertEquals("0", formatWeight(0.0))
    }

    @Test
    fun realPlateWeightsKeepTheirDecimals() {
        assertEquals("1.25", formatWeight(1.25))
        assertEquals("0.5", formatWeight(0.5))
        assertEquals("2.5", formatWeight(2.5))
    }

    @Test
    fun longDecimalsAreRoundedToTwoPlaces() {
        assertEquals("44.09", formatWeight(44.09245243697552))
        assertEquals("45.36", formatWeight(45.359237))
    }

    @Test
    fun roundingThatReachesAWholeNumberDropsTheDecimals() {
        assertEquals("100", formatWeight(99.99999999999999))
        assertEquals("100", formatWeight(100.004))
    }

    @Test
    fun twentyKilogramsInPoundsIsShortened() {
        // The exact case from the bug report: a 20 kg plan set viewed in pounds.
        val pounds = WeightUnit.POUNDS.toLb(20.0)
        assertEquals("44.09", formatWeight(pounds))
    }

    @Test
    fun storedKilogramsAreShownInTheChosenUnit() {
        assertEquals("20", formatDisplayWeight(20.0, WeightUnit.KILOGRAMS))
        assertEquals("44.09", formatDisplayWeight(20.0, WeightUnit.POUNDS))
        assertEquals("176.37", formatDisplayWeight(80.0, WeightUnit.POUNDS))
        // 100 lb is stored as 45.359237 kg and must come back as exactly "100".
        assertEquals("100", formatDisplayWeight(45.359237, WeightUnit.POUNDS))
    }

    @Test
    fun weightInputAllowsAtMostTwoDecimals() {
        assertTrue(isValidWeightInput(""))
        assertTrue(isValidWeightInput("0"))
        assertTrue(isValidWeightInput("132"))
        assertTrue(isValidWeightInput("132."))
        assertTrue(isValidWeightInput("132.5"))
        assertTrue(isValidWeightInput("132.50"))
        assertFalse(isValidWeightInput("132.502"))
        assertFalse(isValidWeightInput("132.5023"))
    }

    @Test
    fun weightInputRejectsCharactersThatAreNotANumber() {
        assertFalse(isValidWeightInput("1.2.3"))
        assertFalse(isValidWeightInput("-5"))
        assertFalse(isValidWeightInput("5,5"))
        assertFalse(isValidWeightInput("5 kg"))
    }
}
