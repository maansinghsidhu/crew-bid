package com.northfield.crewbid.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.northfield.crewbid.R
import com.northfield.crewbid.domain.BidLedgerResult
import com.northfield.crewbid.ui.theme.LedgerBurdenSegment
import com.northfield.crewbid.ui.theme.LedgerLaborSegment
import com.northfield.crewbid.ui.theme.LedgerProfitSegment
import com.northfield.crewbid.ui.theme.LedgerSupplySegment
import com.northfield.crewbid.ui.theme.TabularCompactStyle

private data class WaterfallSegment(
    val label: String,
    val amount: Double,
    val color: Color,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarginWaterfallCanvas(
    ledger: BidLedgerResult,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var selectedSegmentIndex by remember { mutableIntStateOf(-1) }

    val laborLabel = stringResource(R.string.waterfall_tier_labor)
    val burdenLabel = stringResource(R.string.waterfall_tier_burden)
    val suppliesLabel = stringResource(R.string.waterfall_tier_supplies)
    val profitLabel = stringResource(R.string.waterfall_tier_profit)

    val total = ledger.monthlyContractPrice.coerceAtLeast(1.0)
    val segments = remember(ledger, laborLabel, burdenLabel, suppliesLabel, profitLabel) {
        listOf(
            WaterfallSegment(laborLabel, ledger.directLaborCost, LedgerLaborSegment),
            WaterfallSegment(burdenLabel, ledger.payrollBurdenCost, LedgerBurdenSegment),
            WaterfallSegment(suppliesLabel, ledger.supplyCost, LedgerSupplySegment),
            WaterfallSegment(profitLabel, ledger.netProfit, LedgerProfitSegment),
        )
    }

    val anim0 by animateFloatAsState(
        targetValue = (segments[0].amount / total).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "laborAnim",
    )
    val anim1 by animateFloatAsState(
        targetValue = (segments[1].amount / total).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "burdenAnim",
    )
    val anim2 by animateFloatAsState(
        targetValue = (segments[2].amount / total).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "supplyAnim",
    )
    val anim3 by animateFloatAsState(
        targetValue = (segments[3].amount / total).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "profitAnim",
    )
    val fractions = listOf(anim0, anim1, anim2, anim3)

    val gridLineColor = MaterialTheme.colorScheme.outline
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlightOutline = MaterialTheme.colorScheme.onSurface
    val chartDescription = stringResource(
        R.string.waterfall_cd_fmt,
        ledger.monthlyContractPrice,
        ledger.directLaborCost,
        ledger.payrollBurdenCost,
        ledger.supplyCost,
        ledger.netProfit,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("margin_waterfall_canvas")
            .semantics { contentDescription = chartDescription },
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        val barHeight = if (compact) 28.dp else 112.dp
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(RoundedCornerShape(8.dp))
                .background(trackColor)
                .pointerInput(fractions) {
                    detectTapGestures { offset ->
                        val tapRatio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        var cursor = 0f
                        val hit = fractions.indexOfFirst { f ->
                            val end = cursor + f
                            val inside = tapRatio in cursor..end
                            cursor = end
                            inside
                        }
                        if (hit >= 0) {
                            selectedSegmentIndex = if (selectedSegmentIndex == hit) -1 else hit
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                },
        ) {
            if (compact) {
                var xCursor = 0f
                fractions.forEachIndexed { idx, frac ->
                    val segW = (size.width * frac).coerceAtLeast(0f)
                    if (segW > 0f) {
                        drawRect(
                            color = segments[idx].color,
                            topLeft = Offset(xCursor, 0f),
                            size = Size(segW, size.height),
                        )
                        if (selectedSegmentIndex == idx) {
                            drawRect(
                                color = highlightOutline,
                                topLeft = Offset(xCursor + 1.dp.toPx(), 1.dp.toPx()),
                                size = Size(
                                    (segW - 2.dp.toPx()).coerceAtLeast(1f),
                                    size.height - 2.dp.toPx(),
                                ),
                                style = Stroke(width = 2.dp.toPx()),
                            )
                        }
                    }
                    xCursor += segW
                }
            } else {
                drawFullWaterfallSteps(
                    fractions = fractions,
                    segments = segments,
                    selectedIndex = selectedSegmentIndex,
                    gridColor = gridLineColor,
                    highlightColor = highlightOutline,
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            segments.forEachIndexed { idx, seg ->
                val pct = if (ledger.monthlyContractPrice > 0.0) {
                    (seg.amount / ledger.monthlyContractPrice) * 100.0
                } else {
                    0.0
                }
                val isSelected = selectedSegmentIndex == idx
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) seg.color else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(6.dp),
                        )
                        .clickable {
                            selectedSegmentIndex = if (isSelected) -1 else idx
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(seg.color),
                    )
                    Text(
                        text = stringResource(R.string.waterfall_legend_fmt, seg.label, seg.amount, pct),
                        style = TabularCompactStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        if (!compact && selectedSegmentIndex in segments.indices) {
            val activeSeg = segments[selectedSegmentIndex]
            val selectedPct = if (ledger.monthlyContractPrice > 0.0) {
                (activeSeg.amount / ledger.monthlyContractPrice) * 100.0
            } else {
                0.0
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(
                    R.string.waterfall_selected_fmt,
                    activeSeg.label,
                    activeSeg.amount,
                    selectedPct,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun DrawScope.drawFullWaterfallSteps(
    fractions: List<Float>,
    segments: List<WaterfallSegment>,
    selectedIndex: Int,
    gridColor: Color,
    highlightColor: Color,
) {
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
    val rowHeight = size.height / 5f
    val padV = 4.dp.toPx()
    val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

    for (i in 1..4) {
        val y = rowHeight * i
        drawLine(
            color = gridColor.copy(alpha = 0.5f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dashEffect,
        )
    }

    var xOffset = 0f
    fractions.forEachIndexed { idx, frac ->
        val segWidth = (size.width * frac).coerceAtLeast(4.dp.toPx())
        val topY = rowHeight * idx + padV
        val barH = (rowHeight - padV * 2).coerceAtLeast(8.dp.toPx())
        drawRoundRect(
            color = segments[idx].color,
            topLeft = Offset(xOffset, topY),
            size = Size(segWidth.coerceAtMost(size.width - xOffset), barH),
            cornerRadius = corner,
        )
        if (selectedIndex == idx) {
            drawRoundRect(
                color = highlightColor,
                topLeft = Offset(xOffset, topY),
                size = Size(segWidth.coerceAtMost(size.width - xOffset), barH),
                cornerRadius = corner,
                style = Stroke(width = 2.dp.toPx()),
            )
        }
        xOffset = (xOffset + segWidth).coerceAtMost(size.width)
    }

    val totalY = rowHeight * 4 + padV
    val totalH = (rowHeight - padV * 2).coerceAtLeast(8.dp.toPx())
    var stackX = 0f
    fractions.forEachIndexed { idx, frac ->
        val w = (size.width * frac).coerceAtLeast(0f)
        if (w > 0f) {
            drawRect(
                color = segments[idx].color,
                topLeft = Offset(stackX, totalY),
                size = Size(w, totalH),
            )
        }
        stackX += w
    }
}
