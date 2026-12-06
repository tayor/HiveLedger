package app.hiveledger.android

import app.hiveledger.android.core.export.CsvWriter
import app.hiveledger.android.data.model.QueenMarkingColor
import app.hiveledger.android.data.model.UnitSystem
import app.hiveledger.android.data.model.VarroaMethod
import app.hiveledger.android.data.model.VarroaSeverity
import app.hiveledger.android.domain.ApicultureCalculators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ApicultureDomainUnitTest {

    @Test
    fun `varroa alcohol wash computes percentage and threshold severity`() {
        val low = ApicultureCalculators.calculateVarroa(VarroaMethod.ALCOHOL_WASH, 2, 300, null)
        assertEquals(0.67f, low.percent!!, 0.01f)
        assertEquals(VarroaSeverity.LOW, low.severity)

        val caution = ApicultureCalculators.calculateVarroa(VarroaMethod.ALCOHOL_WASH, 6, 300, null)
        assertEquals(2.0f, caution.percent!!, 0.01f)
        assertEquals(VarroaSeverity.CAUTION, caution.severity)

        val action = ApicultureCalculators.calculateVarroa(VarroaMethod.SUGAR_ROLL, 9, 300, null)
        assertEquals(3.0f, action.percent!!, 0.01f)
        assertEquals(VarroaSeverity.ACTION_REQUIRED, action.severity)
    }

    @Test
    fun `varroa sticky board normalizes daily drop over 24 hours`() {
        val caution = ApicultureCalculators.calculateVarroa(VarroaMethod.STICKY_BOARD, 15, null, 48f)
        assertEquals(7.5f, caution.dailyDrop!!, 0.01f)
        assertEquals(VarroaSeverity.CAUTION, caution.severity)

        val action = ApicultureCalculators.calculateVarroa(VarroaMethod.STICKY_BOARD, 36, null, 72f)
        assertEquals(12.0f, action.dailyDrop!!, 0.01f)
        assertEquals(VarroaSeverity.ACTION_REQUIRED, action.severity)
    }

    @Test
    fun `international five-year queen marking color code matches standard`() {
        assertEquals(QueenMarkingColor.WHITE, QueenMarkingColor.forYear(2021))
        assertEquals(QueenMarkingColor.YELLOW, QueenMarkingColor.forYear(2022))
        assertEquals(QueenMarkingColor.RED, QueenMarkingColor.forYear(2023))
        assertEquals(QueenMarkingColor.GREEN, QueenMarkingColor.forYear(2024))
        assertEquals(QueenMarkingColor.BLUE, QueenMarkingColor.forYear(2025))
        assertEquals(QueenMarkingColor.WHITE, QueenMarkingColor.forYear(2026))
    }

    @Test
    fun `southern hemisphere season rollover buckets february into prior start year`() {
        val feb2026 = Calendar.getInstance().apply {
            set(2026, Calendar.FEBRUARY, 15, 12, 0, 0)
        }.timeInMillis
        val seasonYear = ApicultureCalculators.getSeasonYearForTimestamp(feb2026, seasonStartMonth = 8)
        assertEquals(2025, seasonYear)
        val range = ApicultureCalculators.getSeasonRange(2025, seasonStartMonth = 8)
        assertEquals("2025–26", range.label)
        assertTrue(feb2026 in range.startMillis..range.endMillis)
    }

    @Test
    fun `metric and imperial conversions preserve canonical gram storage`() {
        val grams = ApicultureCalculators.harvestInputToGrams(10f, "lbs")
        assertEquals(4535.92f, grams, 0.5f)
        assertEquals("4.5 kg", ApicultureCalculators.formatWeight(grams, UnitSystem.METRIC))
        assertEquals("10.0 lbs", ApicultureCalculators.formatWeight(grams, UnitSystem.IMPERIAL))
        assertEquals("68°F", ApicultureCalculators.formatTemperature(20f, UnitSystem.IMPERIAL))
    }

    @Test
    fun `rfc4180 csv writer escapes commas quotes and newlines with utf8 bom`() {
        val csv = CsvWriter.formatCsv(
            headers = listOf("Hive", "Notes"),
            rows = listOf(listOf("H-01", "Strong, \"calm\"\nReady for super")),
            includeBom = true
        )
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"Strong, \"\"calm\"\"\nReady for super\""))
    }
}
