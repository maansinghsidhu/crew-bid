package com.northfield.crewbid.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IssaBidCalculatorTest {
    @Test
    fun computeRoomCalculation_combinesFloorAndFixturesWithFrequency() {
        val room = RoomSpec(
            id = "r1",
            bidId = "b1",
            zoneName = "Floor 1",
            name = "Restroom",
            preset = RoomPreset.RESTROOM,
            floorType = FloorType.CERAMIC_TILE, // 2600 sq ft/hr -> 260 sq ft = 6.0 min
            cleanableSqFt = 260,
            fixtures = FixtureCounts(toilets = 2, urinals = 1, sinks = 2), // 6 + 2 + 3.5 = 11.5 min
            frequencyPerWeek = 5,
        )

        val calc = IssaBidCalculator.computeRoomCalculation(room, IssaProductionRates(), weeksPerMonth = 4.33)
        assertEquals(6.0, calc.floorMinutesPerVisit, 0.01)
        assertEquals(11.5, calc.fixtureMinutesPerVisit, 0.01)
        assertEquals(17.5, calc.totalMinutesPerVisit, 0.01)
        assertEquals(87.5, calc.weeklyMinutes, 0.01)
        assertEquals((87.5 / 60.0) * 4.33, calc.monthlyHours, 0.01)
    }

    @Test
    fun computeBidLedger_appliesBurdenSupplyAndTargetGrossMargin() {
        val room = RoomSpec(
            id = "r1",
            bidId = "b1",
            zoneName = "Floor 1",
            name = "Office",
            floorType = FloorType.CARPET, // 3500 sf/hr -> 3500 sf = 60 min/visit
            cleanableSqFt = 3500,
            fixtures = FixtureCounts(),
            frequencyPerWeek = 5,
        )
        val bid = BuildingBid(
            id = "b1",
            buildingName = "Test Tower",
            hourlyWage = 20.0,
            payrollBurdenPercent = 20.0,
            supplyPercent = 10.0,
            targetGrossMarginPercent = 25.0,
            weeksPerMonth = 4.0,
            rooms = listOf(room),
        )

        val ledger = IssaBidCalculator.computeBidLedger(bid)
        assertEquals(20.0, ledger.monthlyLaborHours, 0.01)
        assertEquals(400.0, ledger.directLaborCost, 0.01)
        assertEquals(80.0, ledger.payrollBurdenCost, 0.01)
        assertEquals(48.0, ledger.supplyCost, 0.01)
        assertEquals(528.0, ledger.totalOperatingCost, 0.01)
        assertEquals(704.0, ledger.monthlyContractPrice, 0.01) // 528 / (1 - 0.25)
        assertEquals(176.0, ledger.netProfit, 0.01)
        assertEquals(25.0, ledger.actualMarginPercent, 0.01)
    }

    @Test
    fun computeBidLedger_handlesEmptyRoomsWithoutNaN() {
        val emptyBid = BuildingBid(id = "empty", buildingName = "Empty", rooms = emptyList())
        val ledger = IssaBidCalculator.computeBidLedger(emptyBid)
        assertEquals(0, ledger.totalCleanableSqFt)
        assertEquals(0.0, ledger.monthlyContractPrice, 0.001)
        assertFalse(ledger.effectiveHourlyBillRate.isNaN())
        assertFalse(ledger.pricePerSqFt.isNaN())
    }

    @Test
    fun computePipelineAnalytics_tracksWonLostAndActivePipeline() {
        val room = RoomSpec(id = "r", bidId = "b", zoneName = "F1", name = "Suite", cleanableSqFt = 1000)
        val won = BuildingBid(id = "b1", buildingName = "Won", status = BidStatus.WON, rooms = listOf(room))
        val lost = BuildingBid(id = "b2", buildingName = "Lost", status = BidStatus.LOST, rooms = listOf(room))
        val draft = BuildingBid(id = "b3", buildingName = "Draft", status = BidStatus.DRAFT, rooms = listOf(room))

        val analytics = IssaBidCalculator.computePipelineAnalytics(listOf(won, lost, draft))
        assertEquals(3, analytics.totalBids)
        assertEquals(50.0, analytics.winRatePercent, 0.01)
        assertTrue(analytics.activeMonthlyPipeline > analytics.wonMonthlyRevenue)
    }
}
