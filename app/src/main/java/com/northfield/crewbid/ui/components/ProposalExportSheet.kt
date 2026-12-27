package com.northfield.crewbid.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.crewbid.R
import com.northfield.crewbid.ui.theme.TabularCompactStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProposalExportSheet(
    buildingName: String,
    csvPreview: String,
    isPro: Boolean,
    onDismiss: () -> Unit,
    onCopyPlainText: () -> Unit,
    onSharePlainText: () -> Unit,
    onSaveCsv: () -> Unit,
    onShareCsv: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onGeneratePdfProposal: () -> Unit,
    onOpenProUpgrade: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.export_sheet_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(R.string.export_active_building_fmt, buildingName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = csvPreview.lines().take(5).joinToString("\n"),
                    style = TabularCompactStyle,
                    modifier = Modifier
                        .padding(12.dp)
                        .testTag("csv_preview_text"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onCopyPlainText,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("copy_scope_text_button"),
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                    Text(
                        stringResource(R.string.export_copy_text),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
                OutlinedButton(
                    onClick = onSharePlainText,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_scope_text_button"),
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Text(
                        stringResource(R.string.export_share_text),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onSaveCsv,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_csv_button"),
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Text(
                        stringResource(R.string.export_save_csv),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
                OutlinedButton(
                    onClick = onShareCsv,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_csv_button"),
                ) {
                    Icon(Icons.Default.Description, contentDescription = null)
                    Text(
                        stringResource(R.string.export_share_csv),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }

            HorizontalDivider()

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isPro) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (isPro) Icons.Default.PictureAsPdf else Icons.Default.Lock,
                            contentDescription = null,
                        )
                        Text(
                            text = stringResource(R.string.export_pdf_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Text(
                        text = stringResource(R.string.export_pdf_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Button(
                        onClick = if (isPro) onGeneratePdfProposal else onOpenProUpgrade,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_pdf_button"),
                    ) {
                        Text(
                            stringResource(
                                if (isPro) R.string.export_pdf_generate else R.string.export_pdf_unlock,
                            ),
                        )
                    }
                }
            }

            HorizontalDivider()
            Text(
                stringResource(R.string.export_json_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onExportJsonBackup,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_json_button"),
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Text(
                        stringResource(R.string.export_json_out),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
                OutlinedButton(
                    onClick = onImportJsonBackup,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_json_button"),
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null)
                    Text(
                        stringResource(R.string.export_json_in),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
    }
}
