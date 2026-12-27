package com.northfield.crewbid.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

@Serializable
data class CrewBidBackupEnvelope(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long,
    val bids: List<BuildingBid>,
)

object ScopeExportCodec {
    const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
    const val MAX_IMPORT_BIDS = 100
    const val MAX_ROOMS_PER_BID = 250

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val formulaPrefixes = charArrayOf('=', '+', '-', '@', '\t', '\r')

    fun sanitizeCsvCell(raw: String): String {
        val cleaned = raw.replace("\u0000", "")
        val neutralized = if (cleaned.isNotEmpty() && cleaned[0] in formulaPrefixes) {
            "'$cleaned"
        } else {
            cleaned
        }
        val needsQuoting = neutralized.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuoting) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }

    fun exportBidToCsv(
        bid: BuildingBid,
        ledger: BidLedgerResult,
        rates: IssaProductionRates = IssaProductionRates(),
    ): String {
        val sb = StringBuilder()
        sb.appendLine(
            "Building,Client,Zone,Room,FloorType,SqFt,Toilets,Urinals,Sinks,Desks,GlassDoors," +
                "FrequencyPerWeek,VisitMinutes,MonthlyHours,Tasks",
        )
        for (room in bid.rooms) {
            val calc = ledger.roomCalculations[room.id]
                ?: IssaBidCalculator.computeRoomCalculation(room, rates, bid.weeksPerMonth)
            val row = listOf(
                sanitizeCsvCell(bid.buildingName),
                sanitizeCsvCell(bid.clientName),
                sanitizeCsvCell(room.zoneName),
                sanitizeCsvCell(room.name),
                sanitizeCsvCell(room.floorType.displayName),
                room.cleanableSqFt.toString(),
                room.fixtures.toilets.toString(),
                room.fixtures.urinals.toString(),
                room.fixtures.sinks.toString(),
                room.fixtures.desks.toString(),
                room.fixtures.glassDoors.toString(),
                room.frequencyPerWeek.toString(),
                formatDecimal(calc.totalMinutesPerVisit, 1),
                formatDecimal(calc.monthlyHours, 2),
                sanitizeCsvCell(room.tasks.joinToString("; ")),
            )
            sb.appendLine(row.joinToString(","))
        }
        sb.appendLine()
        sb.appendLine("SummaryMetric,Value")
        sb.appendLine("TotalCleanableSqFt,${ledger.totalCleanableSqFt}")
        sb.appendLine("MonthlyLaborHours,${formatDecimal(ledger.monthlyLaborHours, 2)}")
        sb.appendLine("DirectLaborCost,${formatDecimal(ledger.directLaborCost, 2)}")
        sb.appendLine("PayrollBurdenCost,${formatDecimal(ledger.payrollBurdenCost, 2)}")
        sb.appendLine("ChemicalSupplyCost,${formatDecimal(ledger.supplyCost, 2)}")
        sb.appendLine("NetProfit,${formatDecimal(ledger.netProfit, 2)}")
        sb.appendLine("MonthlyContractPrice,${formatDecimal(ledger.monthlyContractPrice, 2)}")
        sb.appendLine("GrossMarginPercent,${formatDecimal(ledger.actualMarginPercent, 1)}")
        return sb.toString()
    }

    fun exportBidToPlainText(
        bid: BuildingBid,
        ledger: BidLedgerResult,
        rates: IssaProductionRates = IssaProductionRates(),
    ): String {
        val sb = StringBuilder()
        sb.appendLine("CREWBID COMMERCIAL CLEANING SCOPE & ESTIMATE")
        sb.appendLine("Building: ${bid.buildingName}")
        if (bid.clientName.isNotBlank()) {
            sb.appendLine("Client: ${bid.clientName}")
        }
        sb.appendLine("Facility Type: ${bid.facilityType}")
        sb.appendLine("Status: ${bid.status.label}")
        sb.appendLine("----------------------------------------")
        sb.appendLine("Monthly Contract Price: $${formatDecimal(ledger.monthlyContractPrice, 2)}")
        sb.appendLine("Gross Margin: ${formatDecimal(ledger.actualMarginPercent, 1)}%")
        sb.appendLine("Cleanable Area: ${ledger.totalCleanableSqFt} sq ft")
        sb.appendLine("Monthly Labor Hours: ${formatDecimal(ledger.monthlyLaborHours, 1)} hrs")
        sb.appendLine("Crew Hours / Night: ${formatDecimal(ledger.crewHoursPerVisitNight, 2)} hrs")
        sb.appendLine(
            "Cost Breakdown -> Labor $${formatDecimal(ledger.directLaborCost, 2)} | " +
                "Burden $${formatDecimal(ledger.payrollBurdenCost, 2)} | " +
                "Supplies $${formatDecimal(ledger.supplyCost, 2)} | " +
                "Profit $${formatDecimal(ledger.netProfit, 2)}",
        )
        sb.appendLine("----------------------------------------")
        sb.appendLine("ROOM-BY-ROOM SCOPE (${bid.rooms.size} rooms):")
        for (room in bid.rooms) {
            val calc = ledger.roomCalculations[room.id]
                ?: IssaBidCalculator.computeRoomCalculation(room, rates, bid.weeksPerMonth)
            sb.appendLine(
                "- [${room.zoneName}] ${room.name} | ${room.cleanableSqFt} sq ft | " +
                    "${room.floorType.shortCode} | ${room.frequencyPerWeek}x/wk | " +
                    "${formatDecimal(calc.totalMinutesPerVisit, 1)} min/visit",
            )
            for (task in room.tasks) {
                sb.appendLine("    * $task")
            }
        }
        return sb.toString()
    }

    fun exportBidsToJson(
        bids: List<BuildingBid>,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): String {
        val envelope = CrewBidBackupEnvelope(
            schemaVersion = 1,
            exportedAtEpochMs = nowEpochMs,
            bids = bids.take(MAX_IMPORT_BIDS),
        )
        return json.encodeToString(envelope)
    }

    fun importBidsFromJson(rawJson: String): Result<List<BuildingBid>> =
        when {
            rawJson.isBlank() -> Result.failure(IllegalArgumentException("Backup file is empty."))
            rawJson.toByteArray(Charsets.UTF_8).size > MAX_IMPORT_BYTES -> Result.failure(
                IllegalArgumentException("Backup exceeds 2 MB safety limit."),
            )
            else -> runCatching {
                val envelope = json.decodeFromString<CrewBidBackupEnvelope>(rawJson)
                require(envelope.bids.size <= MAX_IMPORT_BIDS) {
                    "Backup contains more than $MAX_IMPORT_BIDS bids."
                }
                envelope.bids.map { bid ->
                    require(bid.rooms.size <= MAX_ROOMS_PER_BID) {
                        "Bid '${bid.buildingName}' exceeds $MAX_ROOMS_PER_BID rooms limit."
                    }
                    bid.copy(
                        buildingName = bid.buildingName.trim().ifBlank { "Untitled Building" }.take(100),
                        clientName = bid.clientName.trim().take(100),
                        hourlyWage = bid.hourlyWage.coerceIn(5.0, 150.0),
                        payrollBurdenPercent = bid.payrollBurdenPercent.coerceIn(0.0, 100.0),
                        supplyPercent = bid.supplyPercent.coerceIn(0.0, 100.0),
                        targetGrossMarginPercent = bid.targetGrossMarginPercent.coerceIn(0.0, 85.0),
                        rooms = bid.rooms.map { room ->
                            room.copy(
                                name = room.name.trim().ifBlank { "Room" }.take(80),
                                zoneName = room.zoneName.trim().ifBlank { "Floor 1" }.take(60),
                                cleanableSqFt = room.cleanableSqFt.coerceIn(0, 500_000),
                                frequencyPerWeek = room.frequencyPerWeek.coerceIn(1, 7),
                            )
                        },
                    )
                }
            }
        }

    private fun formatDecimal(value: Double, decimals: Int): String =
        String.format(Locale.US, "%.${decimals}f", value)
}
