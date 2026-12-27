package com.northfield.crewbid.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.crewbid.R
import com.northfield.crewbid.data.ai.WalkthroughGenerationMode
import com.northfield.crewbid.data.ai.WalkthroughScopeResult
import com.northfield.crewbid.ui.theme.TabularCompactStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiWalkthroughPane(
    isPro: Boolean,
    isGenerating: Boolean,
    draftResult: WalkthroughScopeResult?,
    onGenerateScope: (notes: String, bitmap: Bitmap?) -> Unit,
    onApplyToCurrentBid: () -> Unit,
    onCreateNewBidFromAi: () -> Unit,
    onOpenProUpgrade: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var notes by remember {
        mutableStateOf(
            "Main lobby 1100 sqft VCT 4 glass doors 5x/wk\n" +
                "2 public restrooms 480 sqft tile 6 toilets 2 urinals 4 sinks 5x/wk\n" +
                "Executive office suite 2200 sqft carpet 14 desks 3x/wk",
        )
    }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoLabel by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            selectedBitmap = decodeSampledBitmap(context, uri)
            photoLabel = uri.lastPathSegment ?: "Photo"
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("ai_walkthrough_pane"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "ai_input_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (isPro) Icons.Default.AutoAwesome else Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.ai_builder_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Text(
                        text = stringResource(R.string.ai_builder_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = {
                                notes = "Medical clinic waiting lobby 800 sqft VCT 5x/wk\n" +
                                    "6 exam rooms 1440 sqft VCT 6 sinks 5x/wk\n" +
                                    "Staff breakroom 360 sqft tile 2 sinks 5x/wk"
                            },
                            label = { Text(stringResource(R.string.ai_template_medical)) },
                        )
                        AssistChip(
                            onClick = {
                                notes = "Showroom floor 3200 sqft concrete 4 glass doors 6x/wk\n" +
                                    "Back office 650 sqft carpet 4 desks 3x/wk\n" +
                                    "Customer restrooms 320 sqft tile 3 toilets 2 sinks 6x/wk"
                            },
                            label = { Text(stringResource(R.string.ai_template_retail)) },
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(stringResource(R.string.ai_notes_label)) },
                        minLines = 4,
                        maxLines = 7,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_notes_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(
                                    if (photoLabel == null) R.string.ai_attach_photo else R.string.ai_photo_ready,
                                ),
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                        Button(
                            onClick = {
                                if (isPro) {
                                    onGenerateScope(notes, selectedBitmap)
                                } else {
                                    onOpenProUpgrade()
                                }
                            },
                            enabled = !isGenerating,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("generate_ai_scope_button"),
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text(
                                    stringResource(
                                        if (isPro) R.string.ai_build_scope else R.string.ai_unlock_pro,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (draftResult != null) {
            item(key = "draft_header") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (draftResult.mode == WalkthroughGenerationMode.LIVE_GEMINI) {
                                    R.string.ai_badge_gemini
                                } else {
                                    R.string.ai_badge_offline
                                },
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = stringResource(
                                R.string.ai_draft_header_fmt,
                                draftResult.buildingName,
                                draftResult.rooms.size,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onApplyToCurrentBid,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_append_rooms_button"),
                            ) {
                                Text(stringResource(R.string.ai_add_to_bid))
                            }
                            OutlinedButton(
                                onClick = onCreateNewBidFromAi,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_new_bid_button"),
                            ) {
                                Text(stringResource(R.string.ai_new_building))
                            }
                        }
                    }
                }
            }

            items(items = draftResult.rooms, key = { it.id }) { room ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(room.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = stringResource(
                                R.string.ai_room_spec_fmt,
                                room.cleanableSqFt,
                                room.floorType.shortCode,
                                room.frequencyPerWeek,
                                room.fixtures.totalFixtures,
                            ),
                            style = TabularCompactStyle,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        room.tasks.take(3).forEach { task ->
                            Text("• $task", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item(key = "ai_bottom_spacer") {
            Spacer(modifier = Modifier.height(72.dp))
        }
    }
}

private fun decodeSampledBitmap(
    context: android.content.Context,
    uri: Uri,
): Bitmap? =
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val maxDim = maxOf(info.size.width, info.size.height)
                if (maxDim > 1024) {
                    val scale = 1024f / maxDim
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1),
                    )
                }
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    }.getOrNull()
