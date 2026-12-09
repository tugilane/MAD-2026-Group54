package ee.ut.cs.mad.strideset.ui

import ee.ut.cs.mad.strideset.data.model.WeightUnit
import ee.ut.cs.mad.strideset.data.model.toLb
import org.junit.Assert.assertEquals
import org.junit.Test

/** Checks that weights are shown with at most two decimal places (bug #47). */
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
}
