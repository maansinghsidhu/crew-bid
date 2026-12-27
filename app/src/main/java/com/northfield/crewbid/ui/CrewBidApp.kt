package com.northfield.crewbid.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.crewbid.BuildConfig
import com.northfield.crewbid.domain.RoomSpec
import com.northfield.crewbid.domain.ScopeExportCodec
import com.northfield.crewbid.ui.components.BuildingDialog
import com.northfield.crewbid.ui.components.ProposalExportSheet
import com.northfield.crewbid.ui.components.RoomEditorSheet
import com.northfield.crewbid.ui.screens.BidWorkspaceScreen
import com.northfield.crewbid.ui.screens.SettingsAndProScreen
import com.northfield.crewbid.ui.theme.CrewBidTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CrewBidApp(
    viewModel: CrewBidViewModel,
    initialDeepLinkUri: String?,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var editingRoom by remember { mutableStateOf<RoomSpec?>(null) }
    var showRoomSheet by remember { mutableStateOf(false) }
    var showBuildingDialog by remember { mutableStateOf(false) }
    var isNewBuildingDialog by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }

    LaunchedEffect(initialDeepLinkUri) {
        when (initialDeepLinkUri) {
            "crewbid://new-walkthrough" -> {
                isNewBuildingDialog = true
                showBuildingDialog = true
            }
            "crewbid://margin-ledger" -> {
                viewModel.navigate(screen = AppScreen.WORKSPACE, workspaceMode = WorkspaceMode.MARGIN_LEDGER)
            }
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.showMessage(null)
    }

    val launchers = rememberBackupLaunchers(context = context, scope = scope, viewModel = viewModel)

    CrewBidTheme(useDynamicColor = state.useDynamicColor) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .semantics { testTagsAsResourceId = true },
        ) {
            CrewBidScreenRouter(
                state = state,
                activity = activity,
                snackbarHostState = snackbarHostState,
                viewModel = viewModel,
                onNewBuilding = {
                    isNewBuildingDialog = true
                    showBuildingDialog = true
                },
                onEditBuilding = {
                    isNewBuildingDialog = false
                    showBuildingDialog = true
                },
                onAddRoom = {
                    editingRoom = null
                    showRoomSheet = true
                },
                onEditRoom = { room ->
                    editingRoom = room
                    showRoomSheet = true
                },
                onOpenExport = { showExportSheet = true },
            )

            CrewBidModalOverlays(
                state = state,
                context = context,
                scope = scope,
                viewModel = viewModel,
                editingRoom = editingRoom,
                showRoomSheet = showRoomSheet,
                showBuildingDialog = showBuildingDialog,
                isNewBuildingDialog = isNewBuildingDialog,
                showExportSheet = showExportSheet,
                onDismissRoomSheet = { showRoomSheet = false },
                onDismissBuildingDialog = { showBuildingDialog = false },
                onDismissExportSheet = { showExportSheet = false },
                onLaunchCsv = launchers.launchCsv,
                onLaunchJsonExport = launchers.launchJsonExport,
                onLaunchJsonImport = launchers.launchJsonImport,
            )
        }
    }
}

private data class BackupLaunchers(
    val launchCsv: (String) -> Unit,
    val launchJsonExport: () -> Unit,
    val launchJsonImport: () -> Unit,
)

@Composable
private fun rememberBackupLaunchers(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    viewModel: CrewBidViewModel,
): BackupLaunchers {
    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                writeTextToUri(context, uri, viewModel.buildCsvOrTextExport(asCsv = true))
                viewModel.showMessage("Saved CSV scope breakdown")
            }
        }
    }

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                writeTextToUri(context, uri, viewModel.exportBackupJson())
                viewModel.showMessage("Saved JSON backup")
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = readTextFromUriBounded(context, uri)
                if (raw == null) {
                    viewModel.showMessage("File exceeds 2 MB safety limit or could not be read.")
                } else {
                    viewModel.importBackupJson(raw)
                }
            }
        }
    }

    return remember(createCsvLauncher, createJsonLauncher, importJsonLauncher) {
        BackupLaunchers(
            launchCsv = { slug -> createCsvLauncher.launch("${slug}_scope.csv") },
            launchJsonExport = { createJsonLauncher.launch("crewbid_backup.json") },
            launchJsonImport = { importJsonLauncher.launch(arrayOf("application/json", "text/*")) },
        )
    }
}

@Composable
private fun CrewBidScreenRouter(
    state: CrewBidUiState,
    activity: Activity?,
    snackbarHostState: SnackbarHostState,
    viewModel: CrewBidViewModel,
    onNewBuilding: () -> Unit,
    onEditBuilding: () -> Unit,
    onAddRoom: () -> Unit,
    onEditRoom: (RoomSpec) -> Unit,
    onOpenExport: () -> Unit,
) {
    if (state.currentScreen == AppScreen.SETTINGS_PRO) {
        BackHandler { viewModel.navigate(screen = AppScreen.WORKSPACE) }
        SettingsAndProScreen(
            state = state,
            snackbarHostState = snackbarHostState,
            onBack = { viewModel.navigate(screen = AppScreen.WORKSPACE) },
            onPurchaseProduct = { productId ->
                if (activity != null) {
                    viewModel.triggerBilling(activity, productId)
                }
            },
            onRestorePurchases = {
                if (activity != null) {
                    viewModel.triggerBilling(activity, null)
                }
            },
            onToggleDebugProPreview = viewModel::setDebugProPreview,
            onToggleDynamicColor = viewModel::setUseDynamicColor,
            onSaveCustomRates = viewModel::saveCustomRates,
            onGoogleSignIn = { viewModel.handleCloudSyncAction(activity) },
            onSyncNow = { viewModel.handleCloudSyncAction(activity, syncNow = true) },
            onSignOut = { viewModel.handleCloudSyncAction(activity, signOut = true) },
        )
    } else {
        BidWorkspaceScreen(
            state = state,
            snackbarHostState = snackbarHostState,
            onSelectBid = viewModel::selectBid,
            onNewBuilding = onNewBuilding,
            onEditBuilding = onEditBuilding,
            onSelectWorkspaceMode = { mode -> viewModel.navigate(workspaceMode = mode) },
            onAddRoom = onAddRoom,
            onEditRoom = onEditRoom,
            onAdjustRoomFrequency = viewModel::adjustRoomFrequency,
            onDeleteRoom = viewModel::deleteRoom,
            onUpdateFinancials = viewModel::updateFinancials,
            onAdjustShiftHeadcount = viewModel::adjustShiftHeadcount,
            onAddShift = viewModel::addShift,
            onGenerateAiScope = viewModel::generateAiScope,
            onApplyAiToCurrentBid = { viewModel.applyAiRoomsToActiveBid(createNewBuilding = false) },
            onCreateNewBidFromAi = { viewModel.applyAiRoomsToActiveBid(createNewBuilding = true) },
            onOpenExport = onOpenExport,
            onOpenSettings = { viewModel.navigate(screen = AppScreen.SETTINGS_PRO) },
        )
    }
}

@Composable
private fun CrewBidModalOverlays(
    state: CrewBidUiState,
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    viewModel: CrewBidViewModel,
    editingRoom: RoomSpec?,
    showRoomSheet: Boolean,
    showBuildingDialog: Boolean,
    isNewBuildingDialog: Boolean,
    showExportSheet: Boolean,
    onDismissRoomSheet: () -> Unit,
    onDismissBuildingDialog: () -> Unit,
    onDismissExportSheet: () -> Unit,
    onLaunchCsv: (String) -> Unit,
    onLaunchJsonExport: () -> Unit,
    onLaunchJsonImport: () -> Unit,
) {
    if (showRoomSheet) {
        RoomEditorSheet(
            initialRoom = editingRoom,
            bidId = state.activeBid?.id ?: "bid-default",
            onDismiss = onDismissRoomSheet,
            onSave = { room ->
                viewModel.saveRoom(room)
                onDismissRoomSheet()
            },
            onDelete = { roomId ->
                viewModel.deleteRoom(roomId)
                onDismissRoomSheet()
            },
        )
    }

    if (showBuildingDialog) {
        BuildingDialog(
            existingBid = state.activeBid,
            isNew = isNewBuildingDialog,
            canDelete = state.bids.size > 1,
            onDismiss = onDismissBuildingDialog,
            onSave = { name, client, facility, status ->
                viewModel.saveBuildingBid(name, client, facility, status, isNewBuildingDialog)
                onDismissBuildingDialog()
            },
            onDelete = {
                viewModel.deleteActiveBid()
                onDismissBuildingDialog()
            },
        )
    }

    if (showExportSheet && state.activeBid != null) {
        CrewBidExportOverlay(
            buildingName = state.activeBid?.buildingName.orEmpty(),
            isPro = state.entitlement.isPro,
            context = context,
            scope = scope,
            viewModel = viewModel,
            onDismiss = onDismissExportSheet,
            onLaunchCsv = onLaunchCsv,
            onLaunchJsonExport = onLaunchJsonExport,
            onLaunchJsonImport = onLaunchJsonImport,
        )
    }
}

@Composable
private fun CrewBidExportOverlay(
    buildingName: String,
    isPro: Boolean,
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    viewModel: CrewBidViewModel,
    onDismiss: () -> Unit,
    onLaunchCsv: (String) -> Unit,
    onLaunchJsonExport: () -> Unit,
    onLaunchJsonImport: () -> Unit,
) {
    ProposalExportSheet(
        buildingName = buildingName,
        csvPreview = viewModel.buildCsvOrTextExport(asCsv = true),
        isPro = isPro,
        onDismiss = onDismiss,
        onCopyPlainText = {
            val text = viewModel.buildCsvOrTextExport(asCsv = false)
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("CrewBid Scope", text))
            viewModel.showMessage("Copied scope summary to clipboard")
        },
        onSharePlainText = {
            sharePlainText(context, viewModel.buildCsvOrTextExport(asCsv = false))
        },
        onSaveCsv = {
            val slug = buildingName.ifBlank { "crewbid" }.replace(" ", "_")
            onLaunchCsv(slug)
        },
        onShareCsv = {
            sharePlainText(context, viewModel.buildCsvOrTextExport(asCsv = true))
        },
        onExportJsonBackup = onLaunchJsonExport,
        onImportJsonBackup = onLaunchJsonImport,
        onGeneratePdfProposal = {
            scope.launch {
                val pdfFile = viewModel.generateProposalPdf()
                if (pdfFile != null) {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${BuildConfig.APPLICATION_ID}.fileprovider",
                        pdfFile,
                    )
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share CrewBid Proposal PDF"))
                }
            }
        },
        onOpenProUpgrade = {
            onDismiss()
            viewModel.navigate(screen = AppScreen.SETTINGS_PRO)
        },
    )
}

private fun sharePlainText(
    context: Context,
    content: String,
) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, content)
    }
    context.startActivity(Intent.createChooser(intent, "Share CrewBid Estimate"))
}

private suspend fun writeTextToUri(
    context: Context,
    uri: android.net.Uri,
    content: String,
) {
    withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
        }
    }
}

private suspend fun readTextFromUriBounded(
    context: Context,
    uri: android.net.Uri,
): String? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val max = ScopeExportCodec.MAX_IMPORT_BYTES
            val out = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var total = 0
            while (true) {
                val read = stream.read(chunk)
                if (read <= 0) break
                total += read
                if (total > max) return@use null
                out.write(chunk, 0, read)
            }
            out.toString(Charsets.UTF_8.name())
        }
    }.getOrNull()
}
