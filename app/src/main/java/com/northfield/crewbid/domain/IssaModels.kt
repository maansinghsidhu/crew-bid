package com.northfield.crewbid.domain

import kotlinx.serialization.Serializable

@Serializable
enum class FloorType(
    val displayName: String,
    val shortCode: String,
    val defaultSqFtPerHour: Double,
) {
    CARPET(
        displayName = "Commercial Carpet",
        shortCode = "CPT",
        defaultSqFtPerHour = 3500.0,
    ),
    VCT(
        displayName = "VCT Vinyl Tile",
        shortCode = "VCT",
        defaultSqFtPerHour = 4200.0,
    ),
    CERAMIC_TILE(
        displayName = "Ceramic / Quarry Tile",
        shortCode = "TIL",
        defaultSqFtPerHour = 2600.0,
    ),
    HARDWOOD(
        displayName = "Sealed Hardwood",
        shortCode = "HWD",
        defaultSqFtPerHour = 3800.0,
    ),
    CONCRETE(
        displayName = "Polished Concrete",
        shortCode = "CON",
        defaultSqFtPerHour = 4800.0,
    ),
}

@Serializable
enum class RoomPreset(
    val displayName: String,
    val defaultFloorType: FloorType,
    val defaultSqFt: Int,
    val defaultFixtures: FixtureCounts,
    val defaultFrequency: Int,
    val defaultTasks: List<String>,
) {
    OFFICE_SUITE(
        displayName = "Office Suite",
        defaultFloorType = FloorType.CARPET,
        defaultSqFt = 1800,
        defaultFixtures = FixtureCounts(desks = 12, glassDoors = 2),
        defaultFrequency = 5,
        defaultTasks = listOf(
            "Empty trash & replace liners",
            "Vacuum traffic lanes & edge corners",
            "Wipe desks, phones & glass partitions",
        ),
    ),
    RESTROOM(
        displayName = "Restroom",
        defaultFloorType = FloorType.CERAMIC_TILE,
        defaultSqFt = 320,
        defaultFixtures = FixtureCounts(toilets = 4, urinals = 2, sinks = 4, glassDoors = 1),
        defaultFrequency = 5,
        defaultTasks = listOf(
            "Sanitize toilets, urinals & flush valves",
            "Scrub sinks, counters & polish chrome",
            "Refill soap, paper towels & tissue",
            "Disinfect wet-mop tile floor",
        ),
    ),
    LOBBY_RECEPTION(
        displayName = "Lobby / Reception",
        defaultFloorType = FloorType.VCT,
        defaultSqFt = 950,
        defaultFixtures = FixtureCounts(desks = 2, glassDoors = 4),
        defaultFrequency = 5,
        defaultTasks = listOf(
            "Spot-clean entry glass & door hardware",
            "Dust reception desk & seating",
            "Damp-mop entry hard floor",
        ),
    ),
    EXAM_ROOM(
        displayName = "Medical Exam",
        defaultFloorType = FloorType.VCT,
        defaultSqFt = 240,
        defaultFixtures = FixtureCounts(sinks = 1, desks = 1, glassDoors = 1),
        defaultFrequency = 5,
        defaultTasks = listOf(
            "Hospital-grade disinfectant wipe-down",
            "Sanitize sink & touchpoints",
            "Microfiber damp-mop with germicidal solution",
        ),
    ),
    CLASSROOM(
        displayName = "Classroom",
        defaultFloorType = FloorType.VCT,
        defaultSqFt = 880,
        defaultFixtures = FixtureCounts(desks = 24, sinks = 1, glassDoors = 1),
        defaultFrequency = 5,
        defaultTasks = listOf(
            "Empty waste & recycling bins",
            "Spot-wipe student desks & marker tray",
            "Dust-mop & damp-mop VCT lanes",
        ),
    ),
    BREAKROOM(
        displayName = "Breakroom",
        defaultFloorType = FloorType.VCT,
        defaultSqFt = 420,
        defaultFixtures = FixtureCounts(sinks = 2, desks = 4, glassDoors = 1),
        defaultFrequency = 5,
        defaultTasks = listOf(
            "Sanitize tables, counters & microwave exterior",
            "Clean sink basin & polish faucet",
            "Sweep & damp-mop spill zones",
        ),
    ),
    RETAIL_FLOOR(
        displayName = "Retail Sales Floor",
        defaultFloorType = FloorType.CONCRETE,
        defaultSqFt = 2600,
        defaultFixtures = FixtureCounts(desks = 2, glassDoors = 3),
        defaultFrequency = 6,
        defaultTasks = listOf(
            "Clean storefront entry glass",
            "Dust display ledges & checkout counter",
            "Auto-scrub / dust-mop sales aisles",
        ),
    ),
    CONFERENCE_ROOM(
        displayName = "Conference Room",
        defaultFloorType = FloorType.HARDWOOD,
        defaultSqFt = 540,
        defaultFixtures = FixtureCounts(desks = 1, glassDoors = 2),
        defaultFrequency = 3,
        defaultTasks = listOf(
            "Polish conference table & wipe chair arms",
            "Clean interior glass wall smudges",
            "Dust-mop hardwood & spot-vacuum rug",
        ),
    ),
}

@Serializable
data class FixtureCounts(
    val toilets: Int = 0,
    val urinals: Int = 0,
    val sinks: Int = 0,
    val desks: Int = 0,
    val glassDoors: Int = 0,
) {
    val totalFixtures: Int
        get() = toilets.coerceAtLeast(0) +
            urinals.coerceAtLeast(0) +
            sinks.coerceAtLeast(0) +
            desks.coerceAtLeast(0) +
            glassDoors.coerceAtLeast(0)
}

@Serializable
data class IssaProductionRates(
    val carpetSqFtPerHr: Double = FloorType.CARPET.defaultSqFtPerHour,
    val vctSqFtPerHr: Double = FloorType.VCT.defaultSqFtPerHour,
    val tileSqFtPerHr: Double = FloorType.CERAMIC_TILE.defaultSqFtPerHour,
    val hardwoodSqFtPerHr: Double = FloorType.HARDWOOD.defaultSqFtPerHour,
    val concreteSqFtPerHr: Double = FloorType.CONCRETE.defaultSqFtPerHour,
    val minutesPerToilet: Double = 3.0,
    val minutesPerUrinal: Double = 2.0,
    val minutesPerSink: Double = 1.75,
    val minutesPerDesk: Double = 0.85,
    val minutesPerGlassDoor: Double = 1.25,
) {
    fun sqFtPerHourFor(floorType: FloorType): Double =
        when (floorType) {
            FloorType.CARPET -> carpetSqFtPerHr
            FloorType.VCT -> vctSqFtPerHr
            FloorType.CERAMIC_TILE -> tileSqFtPerHr
            FloorType.HARDWOOD -> hardwoodSqFtPerHr
            FloorType.CONCRETE -> concreteSqFtPerHr
        }.coerceAtLeast(250.0)
}

@Serializable
data class RoomSpec(
    val id: String,
    val bidId: String,
    val zoneName: String,
    val name: String,
    val preset: RoomPreset = RoomPreset.OFFICE_SUITE,
    val floorType: FloorType = FloorType.CARPET,
    val cleanableSqFt: Int = 1000,
    val fixtures: FixtureCounts = FixtureCounts(),
    val frequencyPerWeek: Int = 5,
    val tasks: List<String> = emptyList(),
    val sortOrder: Int = 0,
)

@Serializable
data class ShiftAssignment(
    val id: String,
    val label: String,
    val headcount: Int = 1,
    val shiftStartTime: String = "18:30",
)

@Serializable
enum class BidStatus(val label: String) {
    DRAFT("Draft"),
    SENT("Proposed"),
    WON("Won"),
    LOST("Lost"),
}

@Serializable
data class BuildingBid(
    val id: String,
    val buildingName: String,
    val clientName: String = "",
    val facilityType: String = "Commercial Office",
    val status: BidStatus = BidStatus.DRAFT,
    val hourlyWage: Double = 19.50,
    val payrollBurdenPercent: Double = 22.0,
    val supplyPercent: Double = 6.5,
    val targetGrossMarginPercent: Double = 32.0,
    val weeksPerMonth: Double = 4.33,
    val rooms: List<RoomSpec> = emptyList(),
    val shifts: List<ShiftAssignment> = listOf(
        ShiftAssignment(id = "shift-evening", label = "Evening Crew", headcount = 2),
    ),
    val notes: String = "",
    val updatedAtEpochMs: Long = 0L,
)
