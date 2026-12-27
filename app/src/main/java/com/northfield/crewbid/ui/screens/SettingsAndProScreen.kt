package com.northfield.crewbid.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.crewbid.BuildConfig
import com.northfield.crewbid.domain.IssaProductionRates
import com.northfield.crewbid.ui.CrewBidUiState
import com.northfield.crewbid.ui.theme.TabularCompactStyle
import com.northfield.crewbid.ui.theme.TabularMetricStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndProScreen(
    state: CrewBidUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onPurchaseProduct: (String) -> Unit,
    onRestorePurchases: () -> Unit,
    onToggleDebugProPreview: (Boolean) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSaveCustomRates: (IssaProductionRates) -> Unit,
    onGoogleSignIn: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Settings & CrewBid Pro") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to workspace")
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("settings_pro_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "pro_tier_card") {
                ProBillingSection(
                    state = state,
                    onPurchaseProduct = onPurchaseProduct,
                    onRestorePurchases = onRestorePurchases,
                    onToggleDebugProPreview = onToggleDebugProPreview,
                )
            }

            item(key = "pipeline_analytics") {
                PipelineAnalyticsCard(state = state)
            }

            item(key = "custom_issa_rates") {
                CustomIssaRatesCard(
                    rates = state.customRates,
                    isPro = state.entitlement.isPro,
                    onSaveRates = onSaveCustomRates,
                )
            }

            item(key = "cloud_sync") {
                CloudSyncSection(
                    state = state,
                    onGoogleSignIn = onGoogleSignIn,
                    onSyncNow = onSyncNow,
                    onSignOut = onSignOut,
                )
            }

            item(key = "theme_prefs") {
                ThemePreferencesCard(
                    useDynamicColor = state.useDynamicColor,
                    onToggleDynamicColor = onToggleDynamicColor,
                )
            }

            item(key = "settings_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ProBillingSection(
    state: CrewBidUiState,
    onPurchaseProduct: (String) -> Unit,
    onRestorePurchases: () -> Unit,
    onToggleDebugProPreview: (Boolean) -> Unit,
) {
    val ent = state.entitlement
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
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = if (ent.isPro) "CrewBid Pro Active" else "Upgrade to CrewBid Pro",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.testTag("pro_status_heading"),
                )
            }
            Text(
                text = "Includes Gemini AI Walkthrough Scope Builder, Branded PDF Proposals, " +
                    "Custom ISSA Rates, Multi-Shift Crew Planner & Multi-Device Firestore Sync.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (ent.isPurchasePending) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Payment pending confirmation from Google Play. Features unlock upon settlement.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            ent.products.forEach { product ->
                val isBestValue = product.badgeText != null
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isBestValue) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                    ),
                    border = BorderStroke(
                        width = if (isBestValue) 1.5.dp else 1.dp,
                        color = if (isBestValue) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (product.badgeText != null) {
                                Text(
                                    text = product.badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            Text(product.title, style = MaterialTheme.typography.titleSmall)
                            Text(product.subtitle, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = { onPurchaseProduct(product.productId) },
                            modifier = Modifier.testTag("buy_${product.productId}"),
                        ) {
                            Text(product.formattedPrice)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onRestorePurchases,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("restore_purchases_button"),
            ) {
                Text("Restore Google Play Purchases")
            }

            if (BuildConfig.DEBUG) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Debug Pro Preview (QA Only)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Simulates active Pro entitlement offline without Play Billing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = ent.isDebugPreviewEnabled,
                        onCheckedChange = onToggleDebugProPreview,
                        modifier = Modifier.testTag("pro_preview_switch"),
                    )
                }
            }
        }
    }
}

@Composable
private fun PipelineAnalyticsCard(state: CrewBidUiState) {
    val analytics = state.pipelineAnalytics
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Win/Loss Pipeline Analytics", style = MaterialTheme.typography.titleMedium)
                if (!state.entitlement.isPro) {
                    Icon(Icons.Default.Lock, contentDescription = "Pro analytics")
                }
            }
            if (state.entitlement.isPro) {
                Text(
                    text = String.format(
                        Locale.US,
                        "Active Pipeline: $%,.2f/mo · Won: $%,.2f/mo",
                        analytics.activeMonthlyPipeline,
                        analytics.wonMonthlyRevenue,
                    ),
                    style = TabularMetricStyle,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("pro_analytics_pipeline"),
                )
                Text(
                    text = String.format(
                        Locale.US,
                        "%d total bids · Avg Margin: %.1f%% · Win Rate: %.0f%%",
                        analytics.totalBids,
                        analytics.averageGrossMarginPercent,
                        analytics.winRatePercent,
                    ),
                    style = TabularCompactStyle,
                )
            } else {
                Text(
                    text = "Track won vs lost commercial bids and weighted gross margin across your portfolio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CustomIssaRatesCard(
    rates: IssaProductionRates,
    isPro: Boolean,
    onSaveRates: (IssaProductionRates) -> Unit,
) {
    var carpetText by remember(rates) { mutableStateOf(rates.carpetSqFtPerHr.toInt().toString()) }
    var vctText by remember(rates) { mutableStateOf(rates.vctSqFtPerHr.toInt().toString()) }
    var toiletMinText by remember(rates) { mutableStateOf(rates.minutesPerToilet.toString()) }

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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Custom ISSA 612 Production Rates", style = MaterialTheme.typography.titleMedium)
                if (!isPro) {
                    Icon(Icons.Default.Lock, contentDescription = "Pro feature")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = carpetText,
                    onValueChange = { carpetText = it.filter { ch -> ch.isDigit() } },
                    enabled = isPro,
                    label = { Text("Carpet sf/hr") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = vctText,
                    onValueChange = { vctText = it.filter { ch -> ch.isDigit() } },
                    enabled = isPro,
                    label = { Text("VCT sf/hr") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = toiletMinText,
                    onValueChange = { toiletMinText = it },
                    enabled = isPro,
                    label = { Text("Toilet min") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            if (isPro) {
                Button(
                    onClick = {
                        onSaveRates(
                            rates.copy(
                                carpetSqFtPerHr = carpetText.toDoubleOrNull()?.coerceIn(500.0, 15000.0)
                                    ?: rates.carpetSqFtPerHr,
                                vctSqFtPerHr = vctText.toDoubleOrNull()?.coerceIn(500.0, 15000.0)
                                    ?: rates.vctSqFtPerHr,
                                minutesPerToilet = toiletMinText.toDoubleOrNull()?.coerceIn(0.5, 15.0)
                                    ?: rates.minutesPerToilet,
                            ),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save Company Production Rates")
                }
            }
        }
    }
}

@Composable
private fun CloudSyncSection(
    state: CrewBidUiState,
    onGoogleSignIn: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
) {
    val sync = state.cloudSync
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Default.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Optional Multi-Estimator Cloud Sync", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = sync.statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (sync.signedInEmail == null) {
                OutlinedButton(
                    onClick = onGoogleSignIn,
                    enabled = !sync.isSyncing,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Sign In with Google (Optional)")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onSyncNow,
                        enabled = !sync.isSyncing && state.entitlement.isPro,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (state.entitlement.isPro) "Sync Bids Now" else "Pro Required")
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Sign Out")
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreferencesCard(
    useDynamicColor: Boolean,
    onToggleDynamicColor: (Boolean) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Material You Dynamic Color", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Off by default to keep Swiss Utility teal/amber ledger contrast.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = useDynamicColor,
                onCheckedChange = onToggleDynamicColor,
                modifier = Modifier.testTag("dynamic_color_switch"),
            )
        }
    }
}
