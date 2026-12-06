package app.hiveledger.android.domain

import app.hiveledger.android.data.model.UnitSystem
import app.hiveledger.android.data.model.VarroaMethod
import app.hiveledger.android.data.model.VarroaSeverity
import java.util.Calendar
import kotlin.math.roundToInt
import java.util.Locale

data class VarroaThresholds(
    val washCautionPercent: Float = 2.0f,
    val washActionPercent: Float = 3.0f,
    val stickyCautionDaily: Float = 5.0f,
    val stickyActionDaily: Float = 10.0f
)

data class VarroaCalculationResult(
    val percent: Float?,
    val dailyDrop: Float?,
    val severity: VarroaSeverity,
    val formattedMetric: String
)

data class SeasonRange(
    val seasonYear: Int,
    val label: String,
    val startMillis: Long,
    val endMillis: Long
)

object ApicultureCalculators {

    const val GRAMS_PER_KG = 1000f
    const val GRAMS_PER_LB = 453.59237f
    const val HONEY_GRAMS_PER_LITER = 1420f
    const val HONEY_GRAMS_PER_GALLON = 5375.28f

    fun calculateVarroa(
        method: VarroaMethod,
        mitesCounted: Int,
        sampleSizeBees: Int?,
        durationHours: Float?,
        thresholds: VarroaThresholds = VarroaThresholds()
    ): VarroaCalculationResult {
        val safeMites = mitesCounted.coerceAtLeast(0)
        return when {
            method.isStickyBoard -> {
                val hours = (durationHours ?: 24f).coerceAtLeast(1f)
                val daily = ((safeMites.toFloat() / hours) * 24f * 100f).roundToInt() / 100f
                val severity = when {
                    daily > thresholds.stickyActionDaily -> VarroaSeverity.ACTION_REQUIRED
                    daily >= thresholds.stickyCautionDaily -> VarroaSeverity.CAUTION
                    else -> VarroaSeverity.LOW
                }
                VarroaCalculationResult(
                    percent = null,
                    dailyDrop = daily,
                    severity = severity,
                    formattedMetric = String.format(Locale.US, "%.1f / 24h", daily)
                )
            }
            method == VarroaMethod.VISUAL_UNCAPPING -> {
                val severity = when {
                    safeMites >= 5 -> VarroaSeverity.ACTION_REQUIRED
                    safeMites >= 2 -> VarroaSeverity.CAUTION
                    else -> VarroaSeverity.LOW
                }
                VarroaCalculationResult(
                    percent = null,
                    dailyDrop = null,
                    severity = severity,
                    formattedMetric = "$safeMites mites"
                )
            }
            else -> {
                val bees = (sampleSizeBees ?: 300).coerceAtLeast(1)
                val pct = ((safeMites.toFloat() / bees.toFloat()) * 100f * 100f).roundToInt() / 100f
                val severity = when {
                    pct >= thresholds.washActionPercent -> VarroaSeverity.ACTION_REQUIRED
                    pct >= thresholds.washCautionPercent -> VarroaSeverity.CAUTION
                    else -> VarroaSeverity.LOW
                }
                VarroaCalculationResult(
                    percent = pct,
                    dailyDrop = null,
                    severity = severity,
                    formattedMetric = String.format(Locale.US, "%.2f%%", pct)
                )
            }
        }
    }

    fun formatWeight(grams: Float, unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.METRIC -> String.format(Locale.US, "%.1f kg", grams / GRAMS_PER_KG)
            UnitSystem.IMPERIAL -> String.format(Locale.US, "%.1f lbs", grams / GRAMS_PER_LB)
        }
    }

    fun weightToDisplayValue(grams: Float, unitSystem: UnitSystem): Float {
        return when (unitSystem) {
            UnitSystem.METRIC -> grams / GRAMS_PER_KG
            UnitSystem.IMPERIAL -> grams / GRAMS_PER_LB
        }
    }

    fun displayWeightUnit(unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.METRIC -> "kg"
            UnitSystem.IMPERIAL -> "lbs"
        }
    }

    fun harvestInputToGrams(amount: Float, unitLabel: String): Float {
        return when (unitLabel.lowercase()) {
            "kg" -> amount * GRAMS_PER_KG
            "lbs", "lb" -> amount * GRAMS_PER_LB
            "l" -> amount * HONEY_GRAMS_PER_LITER
            "gal" -> amount * HONEY_GRAMS_PER_GALLON
            else -> amount * GRAMS_PER_KG
        }
    }

    fun formatTemperature(tempC: Float, unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.METRIC -> "${tempC.roundToInt()}°C"
            UnitSystem.IMPERIAL -> "${((tempC * 9f / 5f) + 32f).roundToInt()}°F"
        }
    }

    fun celsiusToFahrenheit(c: Float): Float = (c * 9f / 5f) + 32f
    fun fahrenheitToCelsius(f: Float): Float = (f - 32f) * 5f / 9f

    /**
     * Computes season start/end bounds for a given seasonYear and seasonStartMonth (1..12).
     * When seasonStartMonth == 1 (Northern Hemisphere default): Jan 1 seasonYear -> Dec 31 seasonYear.
     * When seasonStartMonth == 8 (e.g. Southern Hemisphere): Aug 1 seasonYear -> Jul 31 (seasonYear + 1).
     */
    fun getSeasonRange(seasonYear: Int, seasonStartMonth: Int): SeasonRange {
        val monthIndex = (seasonStartMonth.coerceIn(1, 12)) - 1
        val startCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, seasonYear)
            set(Calendar.MONTH, monthIndex)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.YEAR, 1)
            add(Calendar.MILLISECOND, -1)
        }
        val label = if (seasonStartMonth == 1) {
            "$seasonYear"
        } else {
            "$seasonYear–${(seasonYear + 1).toString().takeLast(2)}"
        }
        return SeasonRange(
            seasonYear = seasonYear,
            label = label,
            startMillis = startCal.timeInMillis,
            endMillis = endCal.timeInMillis
        )
    }

    fun getSeasonYearForTimestamp(timestampMillis: Long, seasonStartMonth: Int): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return if (month >= seasonStartMonth.coerceIn(1, 12)) year else year - 1
    }

    fun calculateYoYDeltaPercent(currentGrams: Float, previousGrams: Float): Float? {
        if (previousGrams <= 0f) return null
        return ((currentGrams - previousGrams) / previousGrams) * 100f
    }

    fun calculateSurvivalRatePercent(activeOrSurvivedCount: Int, deadoutCount: Int): Float? {
        val total = activeOrSurvivedCount + deadoutCount
        if (total == 0) return null
        return (activeOrSurvivedCount.toFloat() / total.toFloat()) * 100f
    }

    fun formatCoordinates(lat: Double, lon: Double, accuracyMeters: Float? = null): String {
        val latDir = if (lat >= 0) "N" else "S"
        val lonDir = if (lon >= 0) "E" else "W"
        val base = String.format(Locale.US, "%.4f° %s, %.4f° %s", kotlin.math.abs(lat), latDir, kotlin.math.abs(lon), lonDir)
        return if (accuracyMeters != null) {
            "$base • ±${accuracyMeters.roundToInt()}m"
        } else {
            base
        }
    }
}
