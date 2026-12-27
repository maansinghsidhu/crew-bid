package com.northfield.crewbid.domain

data class RoomCalculation(
    val roomId: String,
    val floorMinutesPerVisit: Double,
    val fixtureMinutesPerVisit: Double,
    val totalMinutesPerVisit: Double,
    val weeklyMinutes: Double,
    val monthlyHours: Double,
)

data class BidLedgerResult(
    val totalCleanableSqFt: Int,
    val totalFixtures: Int,
    val roomCalculations: Map<String, RoomCalculation>,
    val weeklyHours: Double,
    val monthlyLaborHours: Double,
    val crewHoursPerVisitNight: Double,
    val maxFrequencyPerWeek: Int,
    val directLaborCost: Double,
    val payrollBurdenCost: Double,
    val supplyCost: Double,
    val totalOperatingCost: Double,
    val netProfit: Double,
    val monthlyContractPrice: Double,
    val actualMarginPercent: Double,
    val effectiveHourlyBillRate: Double,
    val pricePerSqFt: Double,
    val totalShiftHeadcount: Int,
    val hoursPerWorkerPerNight: Double,
)

data class PipelineAnalytics(
    val totalBids: Int,
    val activeMonthlyPipeline: Double,
    val wonMonthlyRevenue: Double,
    val averageGrossMarginPercent: Double,
    val winRatePercent: Double,
)

object IssaBidCalculator {
    fun computeRoomCalculation(
        room: RoomSpec,
        rates: IssaProductionRates = IssaProductionRates(),
        weeksPerMonth: Double = 4.33,
    ): RoomCalculation {
        val safeSqFt = room.cleanableSqFt.coerceAtLeast(0)
        val sqFtPerHour = rates.sqFtPerHourFor(room.floorType)
        val floorMinutes = (safeSqFt / sqFtPerHour) * 60.0

        val fx = room.fixtures
        val fixtureMinutes = (
            fx.toilets.coerceAtLeast(0) * rates.minutesPerToilet +
                fx.urinals.coerceAtLeast(0) * rates.minutesPerUrinal +
                fx.sinks.coerceAtLeast(0) * rates.minutesPerSink +
                fx.desks.coerceAtLeast(0) * rates.minutesPerDesk +
                fx.glassDoors.coerceAtLeast(0) * rates.minutesPerGlassDoor
            ).coerceAtLeast(0.0)

        val visitMinutes = floorMinutes + fixtureMinutes
        val frequency = room.frequencyPerWeek.coerceIn(1, 7)
        val weeklyMinutes = visitMinutes * frequency
        val monthlyHours = (weeklyMinutes / 60.0) * weeksPerMonth.coerceIn(1.0, 5.0)

        return RoomCalculation(
            roomId = room.id,
            floorMinutesPerVisit = floorMinutes,
            fixtureMinutesPerVisit = fixtureMinutes,
            totalMinutesPerVisit = visitMinutes,
            weeklyMinutes = weeklyMinutes,
            monthlyHours = monthlyHours,
        )
    }

    fun computeBidLedger(
        bid: BuildingBid,
        rates: IssaProductionRates = IssaProductionRates(),
    ): BidLedgerResult {
        val weeks = bid.weeksPerMonth.coerceIn(1.0, 5.0)
        val calcs = bid.rooms.associate { room ->
            room.id to computeRoomCalculation(room, rates, weeks)
        }
        val totalSqFt = bid.rooms.sumOf { it.cleanableSqFt.coerceAtLeast(0) }
        val totalFixtures = bid.rooms.sumOf { it.fixtures.totalFixtures }
        val weeklyHours = calcs.values.sumOf { it.weeklyMinutes } / 60.0
        val monthlyHours = calcs.values.sumOf { it.monthlyHours }
        val maxFrequency = bid.rooms.maxOfOrNull { it.frequencyPerWeek.coerceIn(1, 7) } ?: 0
        val crewHoursPerVisitNight = if (maxFrequency > 0) weeklyHours / maxFrequency else 0.0

        val directLabor = monthlyHours * bid.hourlyWage.coerceAtLeast(0.0)
        val burdenCost = directLabor * (bid.payrollBurdenPercent.coerceIn(0.0, 100.0) / 100.0)
        val loadedLabor = directLabor + burdenCost
        val supplyCost = loadedLabor * (bid.supplyPercent.coerceIn(0.0, 100.0) / 100.0)
        val totalOperatingCost = loadedLabor + supplyCost

        val marginFraction = bid.targetGrossMarginPercent.coerceIn(0.0, 85.0) / 100.0
        val contractPrice = totalOperatingCost / (1.0 - marginFraction)
        val netProfit = contractPrice - totalOperatingCost
        val actualMargin = if (contractPrice > 0.0) (netProfit / contractPrice) * 100.0 else 0.0
        val effectiveHourlyRate = if (monthlyHours > 0.0) contractPrice / monthlyHours else 0.0
        val pricePerSqFt = if (totalSqFt > 0) contractPrice / totalSqFt else 0.0

        val shiftHeadcount = bid.shifts.sumOf { it.headcount.coerceAtLeast(1) }.coerceAtLeast(1)
        val hoursPerWorker = crewHoursPerVisitNight / shiftHeadcount

        return BidLedgerResult(
            totalCleanableSqFt = totalSqFt,
            totalFixtures = totalFixtures,
            roomCalculations = calcs,
            weeklyHours = weeklyHours,
            monthlyLaborHours = monthlyHours,
            crewHoursPerVisitNight = crewHoursPerVisitNight,
            maxFrequencyPerWeek = maxFrequency,
            directLaborCost = directLabor,
            payrollBurdenCost = burdenCost,
            supplyCost = supplyCost,
            totalOperatingCost = totalOperatingCost,
            netProfit = netProfit,
            monthlyContractPrice = contractPrice,
            actualMarginPercent = actualMargin,
            effectiveHourlyBillRate = effectiveHourlyRate,
            pricePerSqFt = pricePerSqFt,
            totalShiftHeadcount = shiftHeadcount,
            hoursPerWorkerPerNight = hoursPerWorker,
        )
    }

    fun computePipelineAnalytics(
        bids: List<BuildingBid>,
        rates: IssaProductionRates = IssaProductionRates(),
    ): PipelineAnalytics {
        if (bids.isEmpty()) {
            return PipelineAnalytics(
                totalBids = 0,
                activeMonthlyPipeline = 0.0,
                wonMonthlyRevenue = 0.0,
                averageGrossMarginPercent = 0.0,
                winRatePercent = 0.0,
            )
        }
        val ledgers = bids.map { it to computeBidLedger(it, rates) }
        val activePipeline = ledgers
            .filter { it.first.status != BidStatus.LOST }
            .sumOf { it.second.monthlyContractPrice }
        val wonRevenue = ledgers
            .filter { it.first.status == BidStatus.WON }
            .sumOf { it.second.monthlyContractPrice }
        val avgMargin = ledgers.map { it.second.actualMarginPercent }.average()
        val decided = bids.count { it.status == BidStatus.WON || it.status == BidStatus.LOST }
        val wonCount = bids.count { it.status == BidStatus.WON }
        val winRate = if (decided > 0) (wonCount.toDouble() / decided) * 100.0 else 0.0

        return PipelineAnalytics(
            totalBids = bids.size,
            activeMonthlyPipeline = activePipeline,
            wonMonthlyRevenue = wonRevenue,
            averageGrossMarginPercent = avgMargin,
            winRatePercent = winRate,
        )
    }
}
