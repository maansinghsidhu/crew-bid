package com.northfield.crewbid.data.local

import android.content.Context
import com.northfield.crewbid.domain.BuildingBid
import com.northfield.crewbid.domain.IssaBidCalculator
import com.northfield.crewbid.domain.IssaProductionRates
import com.northfield.crewbid.widget.CrewBidWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class BidRepository(
    private val context: Context,
    private val dao: CrewBidDao,
    private val prefsRepo: UserPreferencesRepository,
) {
    val bidsFlow: Flow<List<BuildingBid>> = dao.observeBidsWithRooms()
        .map { rows -> rows.map(BidEntityMapper::toDomain) }

    suspend fun ensureSeededIfEmpty() {
        withContext(Dispatchers.IO) {
            if (dao.countBids() == 0) {
                val sample = SampleWalkthroughFactory.createInitialBid()
                val (bidEntity, roomEntities) = BidEntityMapper.toEntities(sample)
                dao.saveFullBid(bidEntity, roomEntities)
                prefsRepo.setActiveBidId(sample.id)
                refreshWidgetMetrics()
            }
        }
    }

    suspend fun saveBid(bid: BuildingBid) {
        withContext(Dispatchers.IO) {
            val stamped = bid.copy(updatedAtEpochMs = System.currentTimeMillis())
            val (bidEntity, roomEntities) = BidEntityMapper.toEntities(stamped)
            dao.saveFullBid(bidEntity, roomEntities)
            refreshWidgetMetrics()
        }
    }

    suspend fun deleteBid(bidId: String) {
        withContext(Dispatchers.IO) {
            dao.deleteBidById(bidId)
            refreshWidgetMetrics()
        }
    }

    suspend fun deleteRoom(roomId: String) {
        withContext(Dispatchers.IO) {
            dao.deleteRoomById(roomId)
            refreshWidgetMetrics()
        }
    }

    suspend fun importBids(imported: List<BuildingBid>) {
        withContext(Dispatchers.IO) {
            for (bid in imported) {
                val (bidEntity, roomEntities) = BidEntityMapper.toEntities(
                    bid.copy(updatedAtEpochMs = System.currentTimeMillis()),
                )
                dao.saveFullBid(bidEntity, roomEntities)
            }
            refreshWidgetMetrics()
        }
    }

    suspend fun getAllBidsOnce(): List<BuildingBid> =
        withContext(Dispatchers.IO) {
            dao.getAllBidsWithRooms().map(BidEntityMapper::toDomain)
        }

    suspend fun refreshWidgetMetrics(ratesOverride: IssaProductionRates? = null) {
        withContext(Dispatchers.IO) {
            val bids = dao.getAllBidsWithRooms().map(BidEntityMapper::toDomain)
            val rates = ratesOverride ?: prefsRepo.getSnapshot().customRates
            val analytics = IssaBidCalculator.computePipelineAnalytics(bids, rates)
            prefsRepo.saveWidgetSnapshot(
                monthlyPipeline = analytics.activeMonthlyPipeline,
                avgMarginPercent = analytics.averageGrossMarginPercent,
                bidCount = analytics.totalBids,
            )
            CrewBidWidgetUpdater.requestUpdate(context)
        }
    }
}
