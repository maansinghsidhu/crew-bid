package com.northfield.crewbid.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScopeExportCodecTest {
    @Test
    fun sanitizeCsvCell_neutralizesFormulaInjectionWithoutOverQuoting() {
        assertEquals("'=SUM(A1:A2)", ScopeExportCodec.sanitizeCsvCell("=SUM(A1:A2)"))
        assertEquals("'+1+1", ScopeExportCodec.sanitizeCsvCell("+1+1"))
        assertEquals("'-cmd", ScopeExportCodec.sanitizeCsvCell("-cmd"))
        assertEquals("'@IMPORT", ScopeExportCodec.sanitizeCsvCell("@IMPORT"))
        assertEquals("\"'=A1,B2\"", ScopeExportCodec.sanitizeCsvCell("=A1,B2"))
        assertEquals("Main Lobby", ScopeExportCodec.sanitizeCsvCell("Main Lobby"))
    }

    @Test
    fun exportBidToCsv_includesRoomsAndEscapesBuildingFormula() {
        val bid = BuildingBid(
            id = "b1",
            buildingName = "=EVIL",
            clientName = "Acme, LLC",
            rooms = listOf(
                RoomSpec(
                    id = "r1",
                    bidId = "b1",
                    zoneName = "Floor 1",
                    name = "Lobby",
                    cleanableSqFt = 900,
                ),
            ),
        )
        val ledger = IssaBidCalculator.computeBidLedger(bid)
        val csv = ScopeExportCodec.exportBidToCsv(bid, ledger)
        assertTrue(csv.contains("'=EVIL,\"Acme, LLC\",Floor 1,Lobby"))
        assertTrue(csv.contains("MonthlyContractPrice,"))
    }

    @Test
    fun jsonRoundtrip_preservesBidsAndRejectsOversizedImport() {
        val bid = BuildingBid(
            id = "b1",
            buildingName = "Northfield HQ",
            rooms = listOf(
                RoomSpec(id = "r1", bidId = "b1", zoneName = "F1", name = "Suite A", cleanableSqFt = 1200),
            ),
        )
        val json = ScopeExportCodec.exportBidsToJson(listOf(bid))
        val parsed = ScopeExportCodec.importBidsFromJson(json)
        assertTrue(parsed.isSuccess)
        assertEquals("Northfield HQ", parsed.getOrThrow().first().buildingName)

        val oversized = "x".repeat(ScopeExportCodec.MAX_IMPORT_BYTES + 100)
        val rejected = ScopeExportCodec.importBidsFromJson(oversized)
        assertTrue(rejected.isFailure)
        assertFalse(ScopeExportCodec.importBidsFromJson("").isSuccess)
    }
}
