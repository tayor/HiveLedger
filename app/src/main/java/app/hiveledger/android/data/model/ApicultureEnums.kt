package app.hiveledger.android.data.model

import androidx.compose.ui.graphics.Color

enum class SunExposure(val label: String) {
    FULL_SUN("Full Sun"),
    PARTIAL_SHADE("Partial Shade"),
    SHADED("Shaded")
}

enum class WindExposure(val label: String) {
    SHELTERED("Sheltered"),
    MODERATE("Moderate"),
    EXPOSED("Exposed")
}

enum class HiveType(val label: String) {
    LANGSTROTH_10("Langstroth 10-Frame"),
    LANGSTROTH_8("Langstroth 8-Frame"),
    DADANT("Dadant"),
    WARRE("Warré"),
    TOP_BAR("Top-Bar"),
    FLOW_HIVE("Flow Hive"),
    NUCLEUS("Nucleus (Nuc)"),
    CUSTOM("Custom")
}

enum class ColonyOrigin(val label: String) {
    PACKAGE("Package"),
    NUCLEUS("Nucleus"),
    SPLIT("Split"),
    SWARM_CAPTURE("Swarm Capture"),
    PURCHASED_HIVE("Purchased Hive"),
    UNKNOWN("Unknown")
}

enum class ColonyStatus(val label: String) {
    ACTIVE("Active"),
    QUEENLESS("Queenless"),
    WEAK("Weak"),
    DEADOUT("Deadout"),
    COMBINED("Combined"),
    SOLD("Sold"),
    ARCHIVED("Archived")
}

enum class DeadoutCause(val label: String) {
    STARVATION("Starvation"),
    VARROA_PMS("Varroa / PMS"),
    QUEENLESS("Queenless"),
    MOISTURE_COLD("Moisture / Cold"),
    ROBBING("Robbing"),
    PESTS("Pests"),
    UNKNOWN("Unknown")
}

enum class BottomBoardType(val label: String) {
    SCREENED("Screened"),
    SOLID("Solid")
}

/**
 * International 5-Year Queen Marking Color Code:
 * Year ending in 1 or 6 = White
 * Year ending in 2 or 7 = Yellow
 * Year ending in 3 or 8 = Red
 * Year ending in 4 or 9 = Green
 * Year ending in 5 or 0 = Blue
 */
enum class QueenMarkingColor(val label: String, val hex: Long) {
    WHITE("White", 0xFFF8FAFC),
    YELLOW("Yellow", 0xFFFACC15),
    RED("Red", 0xFFDC2626),
    GREEN("Green", 0xFF16A34A),
    BLUE("Blue", 0xFF2563EB);

    companion object {
        fun forYear(year: Int): QueenMarkingColor {
            return when (Math.floorMod(year, 5)) {
                1 -> WHITE
                2 -> YELLOW
                3 -> RED
                4 -> GREEN
                else -> BLUE // 0 or 5
            }
        }
    }
}

enum class QueenOrigin(val label: String) {
    PURCHASED("Purchased"),
    WALK_AWAY_SPLIT("Walk-away Split"),
    SWARM_CELL("Swarm Cell"),
    SUPERSEDURE("Supersedure")
}

enum class BroodPattern(val label: String) {
    SOLID("Solid / Tight"),
    GOOD("Good"),
    SPOTTY("Spotty / Shotgun"),
    NONE("None")
}

enum class DroneBroodStatus(val label: String) {
    NORMAL("Normal"),
    HIGH("High"),
    DRONE_LAYER("Drone Layer")
}

enum class FoodStoreLevel(val label: String) {
    ABUNDANT("Abundant"),
    ADEQUATE("Adequate"),
    LOW("Low"),
    STARVING("Starving / Empty")
}

enum class Temperament(val label: String) {
    CALM("Calm"),
    ACTIVE("Active"),
    DEFENSIVE("Defensive"),
    AGGRESSIVE("Aggressive")
}

enum class HealthFlag(val label: String, val isAlert: Boolean) {
    HEALTHY("Healthy / No Issues", false),
    VARROA_VISIBLE("Varroa Visible", true),
    DWV("Deformed Wing Virus", true),
    SHB("Small Hive Beetle", true),
    WAX_MOTH("Wax Moth", true),
    CHALKBROOD("Chalkbrood", true),
    FOULBROOD_SUSPECT("Foulbrood Suspect", true),
    DYSENTERY_NOSEMA("Dysentery / Nosema", true),
    ROBBING("Robbing", true),
    ANTS_MICE("Ants / Mice", true)
}

enum class WeatherCondition(val label: String) {
    SUNNY("Sunny"),
    CLOUDY("Cloudy"),
    WINDY("Windy"),
    COOL("Cool"),
    WARM("Warm"),
    HOT("Hot")
}

enum class VarroaMethod(val label: String, val isStickyBoard: Boolean = false) {
    ALCOHOL_WASH("Alcohol Wash"),
    SUGAR_ROLL("Sugar Roll"),
    CO2_INJECTION("CO₂ Injection"),
    STICKY_BOARD("Sticky Board Drop", true),
    VISUAL_UNCAPPING("Brood Uncapping / Visual")
}

enum class VarroaSeverity(val label: String) {
    LOW("Low"),
    CAUTION("Caution"),
    ACTION_REQUIRED("Action Required")
}

enum class TreatmentTarget(val label: String) {
    VARROA("Varroa Mites"),
    NOSEMA("Nosema"),
    SHB("Small Hive Beetle"),
    WAX_MOTH("Wax Moth"),
    FOULBROOD("Foulbrood"),
    PREVENTATIVE("Preventative"),
    OTHER("Other")
}

enum class TreatmentStatus(val label: String) {
    ACTIVE("Active / In Hive"),
    COMPLETED("Completed / Removed")
}

enum class FeedType(val label: String, val isLiquid: Boolean) {
    SYRUP_1_1("1:1 Light Syrup", true),
    SYRUP_2_1("2:1 Heavy Syrup", true),
    INVERTED_SYRUP("Inverted Syrup", true),
    POLLEN_PATTY("Pollen Patty", false),
    FONDANT("Fondant / Candy Board", false),
    DRY_SUGAR("Dry Sugar", false),
    PROBIOTIC_ADDITIVE("Probiotic / Essential Oil", true),
    CUSTOM("Custom", false)
}

enum class FeedUnit(val label: String, val toBaseFactor: Float, val isVolume: Boolean) {
    ML("mL", 1f, true),
    L("L", 1000f, true),
    OZ("fl oz", 29.5735f, true),
    QT("qt", 946.353f, true),
    GAL("gal", 3785.41f, true),
    G("g", 1f, false),
    KG("kg", 1000f, false),
    LBS("lbs", 453.592f, false),
    PATTIES("Patties", 454f, false)
}

enum class FeederType(val label: String) {
    TOP_FEEDER("Top Feeder"),
    FRAME_FEEDER("Frame / Division Board"),
    BOARDMAN("Boardman / Entrance"),
    BUCKET_PAIL("Bucket / Pail"),
    ZIPLOCK_BAG("Ziplock Bag"),
    DIRECT_TOP_BARS("Direct on Top Bars")
}

enum class PhotoCategory(val label: String) {
    BROOD_PATTERN("Brood Pattern"),
    QUEEN("Queen"),
    PEST_DISEASE("Pest / Disease"),
    SWARM_CELL("Swarm Cell"),
    STICKY_BOARD("Sticky Board"),
    GENERAL("General")
}

enum class TaskType(val label: String, val isHighPriority: Boolean = false) {
    SCHEDULED_INSPECTION("Scheduled Inspection"),
    TREATMENT_REMOVAL("Treatment Removal", true),
    VARROA_RECHECK("Varroa Re-Check", true),
    FEEDING_CHECK("Feeding Check"),
    QUEEN_CHECK("Queen Check"),
    SUPER_CHECK("Super Check"),
    CUSTOM("Custom")
}

enum class UnitSystem(val label: String) {
    METRIC("Metric (kg, L, °C)"),
    IMPERIAL("Imperial (lbs, gal, °F)")
}

object HiveColorPalette {
    val swatches = listOf(
        "#D97706" to "Amber",
        "#15803D" to "Forest",
        "#1D4ED8" to "Cobalt",
        "#B91C1C" to "Barn Red",
        "#7C3AED" to "Lavender",
        "#0F766E" to "Teal",
        "#CA8A04" to "Mustard",
        "#334155" to "Slate",
        "#F8FAFC" to "White Box"
    )

    fun parseColor(hex: String): Color {
        return try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {
            Color(0xFFD97706)
        }
    }
}

object TreatmentPresets {
    data class Preset(
        val name: String,
        val defaultDosage: String,
        val defaultDays: Int?,
        val supersAllowed: Boolean,
        val target: TreatmentTarget = TreatmentTarget.VARROA
    )

    val all = listOf(
        Preset("Oxalic Acid Vaporization", "2g vapor", null, false),
        Preset("Oxalic Acid Dribble", "50mL dribble", null, false),
        Preset("Formic Acid (Formic Pro / MAQS)", "2 strips", 14, true),
        Preset("Thymol (Apiguard / ApiLife Var)", "1 tray", 14, false),
        Preset("Amitraz (Apivar)", "2 strips", 42, false),
        Preset("HopGuard", "2 strips", 14, true),
        Preset("Drone Brood Trapping", "1 frame", 21, true),
        Preset("Custom", "", null, false)
    )
}

object InspectionQuickTags {
    val all = listOf(
        "Reversed brood boxes",
        "Needs feeding",
        "Split candidate",
        "Ready for super",
        "Swarm prevention done",
        "Queen marked",
        "Entrance reduced",
        "Mite check needed"
    )
}

object FloralSources {
    val all = listOf(
        "Spring Wildflower",
        "Clover",
        "Basswood / Linden",
        "Blackberry",
        "Buckwheat",
        "Goldenrod / Fall",
        "Orange Blossom",
        "Acacia / Black Locust",
        "Custom"
    )
}
