package com.northfield.crewbid.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.northfield.crewbid.domain.BidStatus
import com.northfield.crewbid.domain.BuildingBid
import com.northfield.crewbid.domain.FixtureCounts
import com.northfield.crewbid.domain.FloorType
import com.northfield.crewbid.domain.RoomPreset
import com.northfield.crewbid.domain.RoomSpec
import com.northfield.crewbid.domain.ShiftAssignment
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.WeakHashMap

@Entity(tableName = "bids")
data class BidEntity(
    @PrimaryKey val id: String,
    val buildingName: String,
    val clientName: String,
    val facilityType: String,
    val statusName: String,
    val hourlyWage: Double,
    val payrollBurdenPercent: Double,
    val supplyPercent: Double,
    val targetGrossMarginPercent: Double,
    val weeksPerMonth: Double,
    val shiftsJson: String,
    val notes: String,
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "rooms",
    foreignKeys = [
        ForeignKey(
            entity = BidEntity::class,
            parentColumns = ["id"],
            childColumns = ["bidId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("bidId")],
)
data class RoomEntity(
    @PrimaryKey val id: String,
    val bidId: String,
    val zoneName: String,
    val name: String,
    val presetName: String,
    val floorTypeName: String,
    val cleanableSqFt: Int,
    val toilets: Int,
    val urinals: Int,
    val sinks: Int,
    val desks: Int,
    val glassDoors: Int,
    val frequencyPerWeek: Int,
    val tasksJson: String,
    val sortOrder: Int,
)

data class BidWithRooms(
    @Embedded val bid: BidEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "bidId",
    )
    val rooms: List<RoomEntity>,
)

@Dao
interface CrewBidDao {
    @Transaction
    @Query("SELECT * FROM bids ORDER BY updatedAtEpochMs DESC")
    fun observeBidsWithRooms(): Flow<List<BidWithRooms>>

    @Transaction
    @Query("SELECT * FROM bids ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllBidsWithRooms(): List<BidWithRooms>

    @Query("SELECT COUNT(*) FROM bids")
    suspend fun countBids(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBid(bid: BidEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRooms(rooms: List<RoomEntity>)

    @Query("DELETE FROM rooms WHERE bidId = :bidId")
    suspend fun deleteRoomsForBid(bidId: String)

    @Query("DELETE FROM rooms WHERE id = :roomId")
    suspend fun deleteRoomById(roomId: String)

    @Query("DELETE FROM bids WHERE id = :bidId")
    suspend fun deleteBidById(bidId: String)

    @Transaction
    suspend fun saveFullBid(
        bidEntity: BidEntity,
        roomEntities: List<RoomEntity>,
    ) {
        upsertBid(bidEntity)
        deleteRoomsForBid(bidEntity.id)
        if (roomEntities.isNotEmpty()) {
            upsertRooms(roomEntities)
        }
    }
}

@Database(
    entities = [BidEntity::class, RoomEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class CrewBidDatabase : RoomDatabase() {
    abstract fun crewBidDao(): CrewBidDao

    companion object {
        private val instances = WeakHashMap<Context, CrewBidDatabase>()

        fun getInstance(context: Context): CrewBidDatabase {
            val appContext = context.applicationContext ?: context
            return synchronized(this) {
                instances.getOrPut(appContext) {
                    Room.databaseBuilder(
                        appContext,
                        CrewBidDatabase::class.java,
                        "crewbid_db",
                    ).build()
                }
            }
        }
    }
}

object BidEntityMapper {
    private val json = Json { ignoreUnknownKeys = true }

    fun toDomain(record: BidWithRooms): BuildingBid {
        val status = BidStatus.entries.find { it.name == record.bid.statusName } ?: BidStatus.DRAFT
        val shifts = runCatching {
            json.decodeFromString<List<ShiftAssignment>>(record.bid.shiftsJson)
        }.getOrDefault(
            listOf(ShiftAssignment(id = "shift-evening", label = "Evening Crew", headcount = 2)),
        )

        val domainRooms = record.rooms
            .sortedBy { it.sortOrder }
            .map { room ->
                val preset = RoomPreset.entries.find { it.name == room.presetName }
                    ?: RoomPreset.OFFICE_SUITE
                val floor = FloorType.entries.find { it.name == room.floorTypeName }
                    ?: FloorType.CARPET
                val tasks = runCatching {
                    json.decodeFromString<List<String>>(room.tasksJson)
                }.getOrDefault(preset.defaultTasks)
                RoomSpec(
                    id = room.id,
                    bidId = room.bidId,
                    zoneName = room.zoneName,
                    name = room.name,
                    preset = preset,
                    floorType = floor,
                    cleanableSqFt = room.cleanableSqFt,
                    fixtures = FixtureCounts(
                        toilets = room.toilets,
                        urinals = room.urinals,
                        sinks = room.sinks,
                        desks = room.desks,
                        glassDoors = room.glassDoors,
                    ),
                    frequencyPerWeek = room.frequencyPerWeek,
                    tasks = tasks,
                    sortOrder = room.sortOrder,
                )
            }

        return BuildingBid(
            id = record.bid.id,
            buildingName = record.bid.buildingName,
            clientName = record.bid.clientName,
            facilityType = record.bid.facilityType,
            status = status,
            hourlyWage = record.bid.hourlyWage,
            payrollBurdenPercent = record.bid.payrollBurdenPercent,
            supplyPercent = record.bid.supplyPercent,
            targetGrossMarginPercent = record.bid.targetGrossMarginPercent,
            weeksPerMonth = record.bid.weeksPerMonth,
            rooms = domainRooms,
            shifts = shifts,
            notes = record.bid.notes,
            updatedAtEpochMs = record.bid.updatedAtEpochMs,
        )
    }

    fun toEntities(bid: BuildingBid): Pair<BidEntity, List<RoomEntity>> {
        val bidEntity = BidEntity(
            id = bid.id,
            buildingName = bid.buildingName,
            clientName = bid.clientName,
            facilityType = bid.facilityType,
            statusName = bid.status.name,
            hourlyWage = bid.hourlyWage,
            payrollBurdenPercent = bid.payrollBurdenPercent,
            supplyPercent = bid.supplyPercent,
            targetGrossMarginPercent = bid.targetGrossMarginPercent,
            weeksPerMonth = bid.weeksPerMonth,
            shiftsJson = json.encodeToString(bid.shifts),
            notes = bid.notes,
            updatedAtEpochMs = bid.updatedAtEpochMs,
        )
        val roomEntities = bid.rooms.mapIndexed { index, room ->
            RoomEntity(
                id = room.id,
                bidId = bid.id,
                zoneName = room.zoneName,
                name = room.name,
                presetName = room.preset.name,
                floorTypeName = room.floorType.name,
                cleanableSqFt = room.cleanableSqFt,
                toilets = room.fixtures.toilets,
                urinals = room.fixtures.urinals,
                sinks = room.fixtures.sinks,
                desks = room.fixtures.desks,
                glassDoors = room.fixtures.glassDoors,
                frequencyPerWeek = room.frequencyPerWeek,
                tasksJson = json.encodeToString(room.tasks),
                sortOrder = index,
            )
        }
        return bidEntity to roomEntities
    }
}

object SampleWalkthroughFactory {
    fun createInitialBid(nowMs: Long = System.currentTimeMillis()): BuildingBid {
        val bidId = "bid-oakridge-plaza"
        return BuildingBid(
            id = bidId,
            buildingName = "Oakridge Medical & Office",
            clientName = "Oakridge Holdings LLC",
            facilityType = "Medical Office",
            status = BidStatus.DRAFT,
            hourlyWage = 19.50,
            payrollBurdenPercent = 22.0,
            supplyPercent = 6.5,
            targetGrossMarginPercent = 32.0,
            weeksPerMonth = 4.33,
            rooms = listOf(
                RoomSpec(
                    id = "room-lobby-1",
                    bidId = bidId,
                    zoneName = "Floor 1",
                    name = "Main Entry Lobby",
                    preset = RoomPreset.LOBBY_RECEPTION,
                    floorType = FloorType.VCT,
                    cleanableSqFt = 1100,
                    fixtures = FixtureCounts(desks = 2, glassDoors = 4),
                    frequencyPerWeek = 5,
                    tasks = RoomPreset.LOBBY_RECEPTION.defaultTasks,
                    sortOrder = 0,
                ),
                RoomSpec(
                    id = "room-restrooms-1",
                    bidId = bidId,
                    zoneName = "Floor 1",
                    name = "Public Restrooms (M/W)",
                    preset = RoomPreset.RESTROOM,
                    floorType = FloorType.CERAMIC_TILE,
                    cleanableSqFt = 460,
                    fixtures = FixtureCounts(toilets = 6, urinals = 2, sinks = 6, glassDoors = 2),
                    frequencyPerWeek = 5,
                    tasks = RoomPreset.RESTROOM.defaultTasks,
                    sortOrder = 1,
                ),
                RoomSpec(
                    id = "room-clinic-1",
                    bidId = bidId,
                    zoneName = "Suite 102",
                    name = "Exam Rooms (x4)",
                    preset = RoomPreset.EXAM_ROOM,
                    floorType = FloorType.VCT,
                    cleanableSqFt = 960,
                    fixtures = FixtureCounts(sinks = 4, desks = 4, glassDoors = 2),
                    frequencyPerWeek = 5,
                    tasks = RoomPreset.EXAM_ROOM.defaultTasks,
                    sortOrder = 2,
                ),
                RoomSpec(
                    id = "room-offices-2",
                    bidId = bidId,
                    zoneName = "Floor 2",
                    name = "Admin Suites & Conf",
                    preset = RoomPreset.OFFICE_SUITE,
                    floorType = FloorType.CARPET,
                    cleanableSqFt = 2400,
                    fixtures = FixtureCounts(desks = 18, glassDoors = 3),
                    frequencyPerWeek = 3,
                    tasks = RoomPreset.OFFICE_SUITE.defaultTasks,
                    sortOrder = 3,
                ),
            ),
            shifts = listOf(
                ShiftAssignment(id = "shift-1", label = "Night Crew", headcount = 2, shiftStartTime = "18:30"),
            ),
            notes = "Keycard access at rear service door; disinfectant logs required in Suite 102.",
            updatedAtEpochMs = nowMs,
        )
    }
}
