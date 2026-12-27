package com.northfield.crewbid.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.northfield.crewbid.domain.BidLedgerResult
import com.northfield.crewbid.domain.BuildingBid
import com.northfield.crewbid.ui.components.MarginWaterfallCanvas
import com.northfield.crewbid.ui.theme.TabularCompactStyle
import com.northfield.crewbid.ui.theme.TabularMetricStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarginLedgerPane(
    bid: BuildingBid?,
    ledger: BidLedgerResult,
    isPro: Boolean,
    onUpdateFinancials: (wage: Double?, burden: Double?, supply: Double?, margin: Double?) -> Unit,
    onAdjustShiftHeadcount: (shiftId: String, delta: Int) -> Unit,
    onAddShift: (String) -> Unit,
    onOpenProUpgrade: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (bid == null) return

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("margin_ledger_pane"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "waterfall_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("MONTHLY CONTRACT BID", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = String.format(Locale.US, "$%,.2f / mo", ledger.monthlyContractPrice),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("ledger_contract_price"),
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("GROSS MARGIN", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = String.format(Locale.US, "%.1f%%", ledger.actualMarginPercent),
                                style = TabularMetricStyle,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.testTag("ledger_margin_percent"),
                            )
                        }
                    }

                    MarginWaterfallCanvas(ledger = ledger, compact = false)

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricTile(
                            label = "Monthly Hours",
                            value = String.format(Locale.US, "%.1f hrs", ledger.monthlyLaborHours),
                            modifier = Modifier.fillMaxWidth(0.46f),
                        )
                        MetricTile(
                            label = "Crew / Service Night",
                            value = String.format(Locale.US, "%.2f hrs", ledger.crewHoursPerVisitNight),
                            modifier = Modifier.fillMaxWidth(0.46f),
                        )
                        MetricTile(
                            label = "Effective Bill Rate",
                            value = String.format(Locale.US, "$%.2f / hr", ledger.effectiveHourlyBillRate),
                            modifier = Modifier.fillMaxWidth(0.46f),
                        )
                        MetricTile(
                            label = "Price / Cleanable Sq Ft",
                            value = String.format(Locale.US, "$%.3f / sf", ledger.pricePerSqFt),
                            modifier = Modifier.fillMaxWidth(0.46f),
                        )
                    }
                }
            }
        }

        item(key = "rate_sliders") {
            RateDriversCard(
                bid = bid,
                onUpdateFinancials = onUpdateFinancials,
            )
        }

        item(key = "crew_shifts") {
            MultiShiftCrewCard(
                bid = bid,
                ledger = ledger,
                isPro = isPro,
                onAdjustShiftHeadcount = onAdjustShiftHeadcount,
                onAddShift = onAddShift,
                onOpenProUpgrade = onOpenProUpgrade,
            )
        }

        item(key = "ledger_spacer") {
            Spacer(modifier = Modifier.height(72.dp))
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = TabularMetricStyle,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun RateDriversCard(
    bid: BuildingBid,
    onUpdateFinancials: (wage: Double?, burden: Double?, supply: Double?, margin: Double?) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Cost & Margin Drivers", style = MaterialTheme.typography.titleMedium)

            SliderControlRow(
                label = "Crew Hourly Wage",
                formattedValue = String.format(Locale.US, "$%.2f / hr", bid.hourlyWage),
                value = bid.hourlyWage.toFloat(),
                range = 10f..45f,
                tag = "slider_wage",
                onValueChange = { onUpdateFinancials(it.toDouble(), null, null, null) },
            )
            SliderControlRow(
                label = "Payroll Tax & WC Burden",
                formattedValue = String.format(Locale.US, "%.1f%%", bid.payrollBurdenPercent),
                value = bid.payrollBurdenPercent.toFloat(),
                range = 0f..45f,
                tag = "slider_burden",
                onValueChange = { onUpdateFinancials(null, it.toDouble(), null, null) },
            )
            SliderControlRow(
                label = "Chemical & Consumables",
                formattedValue = String.format(Locale.US, "%.1f%%", bid.supplyPercent),
                value = bid.supplyPercent.toFloat(),
                range = 0f..20f,
                tag = "slider_supply",
                onValueChange = { onUpdateFinancials(null, null, it.toDouble(), null) },
            )
            SliderControlRow(
                label = "Target Gross Margin",
                formattedValue = String.format(Locale.US, "%.1f%%", bid.targetGrossMarginPercent),
                value = bid.targetGrossMarginPercent.toFloat(),
                range = 10f..65f,
                tag = "slider_margin",
                onValueChange = { onUpdateFinancials(null, null, null, it.toDouble()) },
            )
        }
    }
}

@Composable
private fun SliderControlRow(
    label: String,
    formattedValue: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    tag: String,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = formattedValue,
                style = TabularCompactStyle,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
private fun MultiShiftCrewCard(
    bid: BuildingBid,
    ledger: BidLedgerResult,
    isPro: Boolean,
    onAdjustShiftHeadcount: (String, Int) -> Unit,
    onAddShift: (String) -> Unit,
    onOpenProUpgrade: () -> Unit,
) {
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
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Multi-Shift Crew Planner", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = String.format(
                            Locale.US,
                            "%d cleaners · %.2f hrs per cleaner / night",
                            ledger.totalShiftHeadcount,
                            ledger.hoursPerWorkerPerNight,
                        ),
                        style = TabularCompactStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!isPro) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Pro feature",
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            bid.shifts.forEach { shift ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${shift.label} (${shift.shiftStartTime})", style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onAdjustShiftHeadcount(shift.id, -1) },
                            enabled = shift.headcount > 1,
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease crew")
                        }
                        Text(
                            text = "${shift.headcount}x",
                            style = TabularCompactStyle,
                        )
                        IconButton(
                            onClick = { onAdjustShiftHeadcount(shift.id, 1) },
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase crew")
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    if (isPro) {
                        onAddShift("Day Porter")
                    } else {
                        onOpenProUpgrade()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (isPro) "+ Add Day Porter / Weekend Shift" else "Unlock Multi-Shift Planner with Pro")
            }
        }
    }
}
