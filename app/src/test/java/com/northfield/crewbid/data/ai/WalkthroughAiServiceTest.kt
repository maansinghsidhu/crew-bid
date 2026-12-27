package com.northfield.crewbid.data.ai

import androidx.test.core.app.ApplicationProvider
import com.northfield.crewbid.domain.FloorType
import com.northfield.crewbid.domain.RoomPreset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WalkthroughAiServiceTest {
    @Test
    fun generateRoomScope_fallsBackCleanlyToOfflineSmartParserWithoutFirebase() =
        runTest {
            val service = WalkthroughAiService(ApplicationProvider.getApplicationContext())
            val notes = """
                Main Lobby 1100 sqft VCT 4 glass doors 5x/wk
                Public Restrooms 420 sqft tile 6 toilets 2 urinals 4 sinks 5x/wk
                Executive Office 2000 sqft carpet 15 desks 3x/wk
            """.trimIndent()

            val result = service.generateRoomScope(notes, photoBitmap = null, bidId = "bid-test")
            assertEquals(WalkthroughGenerationMode.OFFLINE_SMART_PARSER, result.mode)
            assertEquals(3, result.rooms.size)

            val lobby = result.rooms[0]
            assertEquals(RoomPreset.LOBBY_RECEPTION, lobby.preset)
            assertEquals(FloorType.VCT, lobby.floorType)
            assertEquals(1100, lobby.cleanableSqFt)
            assertEquals(4, lobby.fixtures.glassDoors)

            val restroom = result.rooms[1]
            assertEquals(RoomPreset.RESTROOM, restroom.preset)
            assertEquals(FloorType.CERAMIC_TILE, restroom.floorType)
            assertEquals(6, restroom.fixtures.toilets)
            assertEquals(2, restroom.fixtures.urinals)
            assertEquals(4, restroom.fixtures.sinks)
            assertTrue(restroom.tasks.isNotEmpty())
        }
}
