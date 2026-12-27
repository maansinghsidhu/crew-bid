package com.northfield.crewbid.data.ai

import android.content.Context
import android.graphics.Bitmap
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.northfield.crewbid.domain.FixtureCounts
import com.northfield.crewbid.domain.FloorType
import com.northfield.crewbid.domain.RoomPreset
import com.northfield.crewbid.domain.RoomSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class AiRoomDraft(
    val zoneName: String = "Floor 1",
    val name: String,
    val preset: String = "OFFICE_SUITE",
    val floorType: String = "CARPET",
    val cleanableSqFt: Int = 600,
    val toilets: Int = 0,
    val urinals: Int = 0,
    val sinks: Int = 0,
    val desks: Int = 0,
    val glassDoors: Int = 0,
    val frequencyPerWeek: Int = 5,
    val tasks: List<String> = emptyList(),
)

@Serializable
data class AiWalkthroughPayload(
    val buildingName: String = "Walkthrough Estimate",
    val facilityType: String = "Commercial Facility",
    val summary: String = "",
    val rooms: List<AiRoomDraft> = emptyList(),
)

enum class WalkthroughGenerationMode {
    LIVE_GEMINI,
    OFFLINE_SMART_PARSER,
}

data class WalkthroughScopeResult(
    val buildingName: String,
    val facilityType: String,
    val summary: String,
    val rooms: List<RoomSpec>,
    val mode: WalkthroughGenerationMode,
)

class WalkthroughAiService(
    private val context: Context,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun generateRoomScope(
        notes: String,
        photoBitmap: Bitmap?,
        bidId: String,
    ): WalkthroughScopeResult =
        withContext(Dispatchers.IO) {
            val cleanedNotes = notes.trim().take(4000)
            val hasFirebase = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
            if (hasFirebase && (cleanedNotes.isNotEmpty() || photoBitmap != null)) {
                val liveResult = runCatching {
                    callGeminiWalkthroughModel(cleanedNotes, photoBitmap, bidId)
                }.getOrNull()
                if (liveResult != null && liveResult.rooms.isNotEmpty()) {
                    return@withContext liveResult
                }
            }
            parseLocally(cleanedNotes, hasPhoto = photoBitmap != null, bidId = bidId)
        }

    private suspend fun callGeminiWalkthroughModel(
        notes: String,
        photoBitmap: Bitmap?,
        bidId: String,
    ): WalkthroughScopeResult? {
        val model = Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel(
                modelName = "gemini-2.5-flash",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    temperature = 0.2f
                },
            )

        val promptText = buildString {
            appendLine("You are an ISSA 612 commercial janitorial estimator.")
            appendLine("Convert the walkthrough notes and/or facility photo into strict JSON matching:")
            appendLine(
                """{"buildingName":"string","facilityType":"string","summary":"string",""" +
                    """"rooms":[{"zoneName":"string","name":"string","preset":"OFFICE_SUITE|RESTROOM|""" +
                    """LOBBY_RECEPTION|EXAM_ROOM|CLASSROOM|BREAKROOM|RETAIL_FLOOR|CONFERENCE_ROOM",""" +
                    """"floorType":"CARPET|VCT|CERAMIC_TILE|HARDWOOD|CONCRETE","cleanableSqFt":800,""" +
                    """"toilets":0,"urinals":0,"sinks":0,"desks":0,"glassDoors":0,""" +
                    """"frequencyPerWeek":5,"tasks":["task 1","task 2"]}]}""",
            )
            appendLine("Notes: ${notes.ifBlank { "Analyze attached facility walkthrough photo." }}")
        }

        val response = model.generateContent(
            content {
                if (photoBitmap != null) {
                    image(photoBitmap)
                }
                text(promptText)
            },
        )
        val rawJson = response.text?.trim()?.removePrefix("```json")?.removeSuffix("```")?.trim() ?: return null
        val payload = json.decodeFromString<AiWalkthroughPayload>(rawJson)
        return mapPayloadToResult(payload, bidId, WalkthroughGenerationMode.LIVE_GEMINI)
    }

    fun parseLocally(
        notes: String,
        hasPhoto: Boolean,
        bidId: String,
    ): WalkthroughScopeResult {
        val lines = notes.lines()
            .map { it.trim().trimStart('-', '*', '•').trim() }
            .filter { it.isNotBlank() }

        val draftedRooms = if (lines.isEmpty()) {
            defaultPhotoOrBlankDrafts(hasPhoto)
        } else {
            lines.take(15).mapIndexed { idx, line -> parseSingleLine(line, idx) }
        }

        val payload = AiWalkthroughPayload(
            buildingName = if (hasPhoto) "Photo Walkthrough Bid" else "Walkthrough Scope",
            facilityType = inferFacilityType(notes),
            summary = if (hasPhoto) {
                "Structured offline scope generated from notes & attached facility photo."
            } else {
                "Structured offline ISSA scope parsed from walkthrough notes."
            },
            rooms = draftedRooms,
        )
        return mapPayloadToResult(payload, bidId, WalkthroughGenerationMode.OFFLINE_SMART_PARSER)
    }

    private fun defaultPhotoOrBlankDrafts(hasPhoto: Boolean): List<AiRoomDraft> =
        if (hasPhoto) {
            listOf(
                AiRoomDraft(
                    zoneName = "Floor 1",
                    name = "Captured Facility Zone",
                    preset = RoomPreset.LOBBY_RECEPTION.name,
                    floorType = FloorType.VCT.name,
                    cleanableSqFt = 1200,
                    desks = 2,
                    glassDoors = 3,
                    frequencyPerWeek = 5,
                    tasks = RoomPreset.LOBBY_RECEPTION.defaultTasks,
                ),
            )
        } else {
            listOf(
                AiRoomDraft(
                    zoneName = "Floor 1",
                    name = "General Office Zone",
                    preset = RoomPreset.OFFICE_SUITE.name,
                    floorType = FloorType.CARPET.name,
                    cleanableSqFt = 1500,
                    desks = 10,
                    glassDoors = 2,
                    frequencyPerWeek = 5,
                    tasks = RoomPreset.OFFICE_SUITE.defaultTasks,
                ),
            )
        }

    private fun parseSingleLine(
        line: String,
        index: Int,
    ): AiRoomDraft {
        val lower = line.lowercase()
        val preset = detectRoomPreset(lower)
        val floor = detectFloorType(lower, preset)
        val sqFtMatch = Regex("""(\d{2,6})\s*(sq\s*ft|sqft|sf)""", RegexOption.IGNORE_CASE).find(line)
        val sqFt = sqFtMatch?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(50, 200_000)
            ?: preset.defaultSqFt
        val freqMatch = Regex("""([1-7])\s*x""", RegexOption.IGNORE_CASE).find(line)
        val freq = freqMatch?.groupValues?.get(1)?.toIntOrNull() ?: preset.defaultFrequency
        val cleanName = line.substringBefore(",").substringBefore(":").trim().take(48)
            .ifBlank { "${preset.displayName} ${index + 1}" }

        return AiRoomDraft(
            zoneName = "Walkthrough",
            name = cleanName,
            preset = preset.name,
            floorType = floor.name,
            cleanableSqFt = sqFt,
            toilets = extractFixtureCount(line, "toilet|stall", preset.defaultFixtures.toilets),
            urinals = extractFixtureCount(line, "urinal", preset.defaultFixtures.urinals),
            sinks = extractFixtureCount(line, "sink|basin", preset.defaultFixtures.sinks),
            desks = extractFixtureCount(line, "desk|cubicle|station", preset.defaultFixtures.desks),
            glassDoors = extractFixtureCount(line, "glass|door", preset.defaultFixtures.glassDoors),
            frequencyPerWeek = freq,
            tasks = preset.defaultTasks,
        )
    }

    private fun detectRoomPreset(lower: String): RoomPreset =
        PRESET_KEYWORDS.firstOrNull { (keywords, _) -> keywords.any { it in lower } }?.second
            ?: RoomPreset.OFFICE_SUITE

    private fun detectFloorType(
        lower: String,
        preset: RoomPreset,
    ): FloorType =
        FLOOR_KEYWORDS.firstOrNull { (keywords, _) -> keywords.any { it in lower } }?.second
            ?: preset.defaultFloorType

    private fun extractFixtureCount(
        line: String,
        keywordPattern: String,
        fallback: Int,
    ): Int {
        val match = Regex("""(\d{1,3})\s*(?:$keywordPattern)""", RegexOption.IGNORE_CASE).find(line)
        return match?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 200) ?: fallback
    }

    private fun inferFacilityType(notes: String): String {
        val lower = notes.lowercase()
        return when {
            "medical" in lower || "clinic" in lower || "dental" in lower -> "Medical Facility"
            "school" in lower || "class" in lower -> "Education Campus"
            "retail" in lower || "store" in lower -> "Retail Storefront"
            else -> "Commercial Office"
        }
    }

    private fun mapPayloadToResult(
        payload: AiWalkthroughPayload,
        bidId: String,
        mode: WalkthroughGenerationMode,
    ): WalkthroughScopeResult {
        val mappedRooms = payload.rooms.take(40).mapIndexed { index, draft ->
            val preset = RoomPreset.entries.find { it.name == draft.preset } ?: RoomPreset.OFFICE_SUITE
            val floor = FloorType.entries.find { it.name == draft.floorType } ?: preset.defaultFloorType
            RoomSpec(
                id = "ai-${UUID.randomUUID().toString().take(8)}",
                bidId = bidId,
                zoneName = draft.zoneName.trim().ifBlank { "Floor 1" }.take(40),
                name = draft.name.trim().ifBlank { preset.displayName }.take(60),
                preset = preset,
                floorType = floor,
                cleanableSqFt = draft.cleanableSqFt.coerceIn(40, 250_000),
                fixtures = FixtureCounts(
                    toilets = draft.toilets.coerceIn(0, 200),
                    urinals = draft.urinals.coerceIn(0, 200),
                    sinks = draft.sinks.coerceIn(0, 200),
                    desks = draft.desks.coerceIn(0, 500),
                    glassDoors = draft.glassDoors.coerceIn(0, 200),
                ),
                frequencyPerWeek = draft.frequencyPerWeek.coerceIn(1, 7),
                tasks = draft.tasks.filter { it.isNotBlank() }.ifEmpty { preset.defaultTasks },
                sortOrder = index,
            )
        }
        return WalkthroughScopeResult(
            buildingName = payload.buildingName.trim().ifBlank { "Walkthrough Scope" },
            facilityType = payload.facilityType.trim().ifBlank { "Commercial Facility" },
            summary = payload.summary.trim(),
            rooms = mappedRooms,
            mode = mode,
        )
    }

    private companion object {
        val PRESET_KEYWORDS = listOf(
            listOf("restroom", "bath", "toilet") to RoomPreset.RESTROOM,
            listOf("lobby", "reception", "entry") to RoomPreset.LOBBY_RECEPTION,
            listOf("exam", "clinic", "medical") to RoomPreset.EXAM_ROOM,
            listOf("class", "school") to RoomPreset.CLASSROOM,
            listOf("break", "kitchen", "lunch") to RoomPreset.BREAKROOM,
            listOf("retail", "store", "sales") to RoomPreset.RETAIL_FLOOR,
            listOf("conf", "boardroom") to RoomPreset.CONFERENCE_ROOM,
        )

        val FLOOR_KEYWORDS = listOf(
            listOf("tile", "ceramic") to FloorType.CERAMIC_TILE,
            listOf("vct", "vinyl") to FloorType.VCT,
            listOf("wood", "hardwood") to FloorType.HARDWOOD,
            listOf("concrete") to FloorType.CONCRETE,
            listOf("carpet") to FloorType.CARPET,
        )
    }
}
