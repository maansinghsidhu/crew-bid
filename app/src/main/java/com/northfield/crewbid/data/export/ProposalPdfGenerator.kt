package com.northfield.crewbid.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.northfield.crewbid.domain.BidLedgerResult
import com.northfield.crewbid.domain.BuildingBid
import com.northfield.crewbid.domain.IssaBidCalculator
import com.northfield.crewbid.domain.IssaProductionRates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProposalPdfGenerator(
    private val context: Context,
) {
    suspend fun generateProposalPdf(
        bid: BuildingBid,
        ledger: BidLedgerResult,
        rates: IssaProductionRates,
    ): File =
        withContext(Dispatchers.IO) {
            val outDir = File(context.cacheDir, "proposals").apply { mkdirs() }
            val safeName = bid.buildingName.replace(Regex("[^A-Za-z0-9_-]"), "_").take(40)
                .ifBlank { "Proposal" }
            val outFile = File(outDir, "CrewBid_${safeName}.pdf")

            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(612, 792, 1).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas
            var y = drawHeader(canvas, bid, ledger)

            val roomPaint = Paint().apply {
                color = Color.parseColor("#0F172A")
                textSize = 9.5f
            }
            val metaPaint = Paint().apply {
                color = Color.parseColor("#475569")
                textSize = 8.5f
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1f
            }

            for (room in bid.rooms) {
                if (y > 685f) {
                    document.finishPage(page)
                    val nextPageInfo = PdfDocument.PageInfo.Builder(612, 792, document.pages.size + 1).create()
                    page = document.startPage(nextPageInfo)
                    canvas = page.canvas
                    y = 52f
                }
                val calc = ledger.roomCalculations[room.id]
                    ?: IssaBidCalculator.computeRoomCalculation(room, rates, bid.weeksPerMonth)
                canvas.drawText(
                    "${room.zoneName} · ${room.name}".take(42),
                    40f,
                    y,
                    roomPaint,
                )
                canvas.drawText(
                    "${room.cleanableSqFt} sf · ${room.floorType.shortCode} · ${room.frequencyPerWeek}x/wk",
                    315f,
                    y,
                    metaPaint,
                )
                canvas.drawText(
                    String.format(Locale.US, "%.1f min", calc.totalMinutesPerVisit),
                    515f,
                    y,
                    roomPaint,
                )
                y += 14f
                val taskSummary = room.tasks.take(2).joinToString(" | ").take(88)
                if (taskSummary.isNotBlank()) {
                    canvas.drawText(taskSummary, 50f, y, metaPaint)
                    y += 12f
                }
                canvas.drawLine(40f, y, 572f, y, linePaint)
                y += 14f
            }

            drawSignatureBlock(canvas, y.coerceAtLeast(660f), bid)
            document.finishPage(page)

            FileOutputStream(outFile).use { stream ->
                document.writeTo(stream)
            }
            document.close()
            outFile
        }

    private fun drawHeader(
        canvas: Canvas,
        bid: BuildingBid,
        ledger: BidLedgerResult,
    ): Float {
        val bannerPaint = Paint().apply { color = Color.parseColor("#0F172A") }
        canvas.drawRect(0f, 0f, 612f, 96f, bannerPaint)

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#2DD4BF")
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("CREWBID COMMERCIAL CLEANING PROPOSAL", 40f, 42f, titlePaint)
        val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
        canvas.drawText(
            "ISSA 612 SCOPE MATRIX  |  $dateStr  |  ${bid.facilityType.uppercase(Locale.US)}",
            40f,
            66f,
            subtitlePaint,
        )

        val bodyPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#0F766E")
            textSize = 15f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("Facility: ${bid.buildingName}", 40f, 124f, bodyPaint)
        if (bid.clientName.isNotBlank()) {
            canvas.drawText("Prepared For: ${bid.clientName}", 40f, 142f, bodyPaint)
        }
        canvas.drawText(
            String.format(
                Locale.US,
                "Monthly Contract Price: $%,.2f / mo   |   Cleanable Area: %,d sq ft   |   %.1f hrs/mo",
                ledger.monthlyContractPrice,
                ledger.totalCleanableSqFt,
                ledger.monthlyLaborHours,
            ),
            40f,
            170f,
            boldPaint,
        )

        val headerPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("ZONE & ROOM", 40f, 202f, headerPaint)
        canvas.drawText("SPECS & FREQUENCY", 315f, 202f, headerPaint)
        canvas.drawText("ISSA TIME", 515f, 202f, headerPaint)
        val divider = Paint().apply {
            color = Color.parseColor("#0F766E")
            strokeWidth = 1.5f
        }
        canvas.drawLine(40f, 209f, 572f, 209f, divider)
        return 226f
    }

    private fun drawSignatureBlock(
        canvas: Canvas,
        startY: Float,
        bid: BuildingBid,
    ) {
        val labelPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#475569")
            strokeWidth = 1f
        }
        val y = startY.coerceAtMost(715f)
        canvas.drawText("AUTHORIZATION & ACCEPTANCE (${bid.buildingName.take(28)})", 40f, y, labelPaint)
        canvas.drawLine(40f, y + 32f, 270f, y + 32f, linePaint)
        canvas.drawText("Client Signature & Date", 40f, y + 44f, labelPaint)
        canvas.drawLine(320f, y + 32f, 560f, y + 32f, linePaint)
        canvas.drawText("Contractor Representative & Date", 320f, y + 44f, labelPaint)
    }
}
