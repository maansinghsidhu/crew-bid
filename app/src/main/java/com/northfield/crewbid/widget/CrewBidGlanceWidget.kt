package com.northfield.crewbid.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.northfield.crewbid.MainActivity
import com.northfield.crewbid.R
import com.northfield.crewbid.data.local.UserPreferencesRepository
import kotlinx.coroutines.runBlocking

private val WidgetSurfaceColor = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1E293B))
private val WidgetPrimaryTextColor = ColorProvider(day = Color(0xFF0F172A), night = Color(0xFFF8FAFC))
private val WidgetMutedTextColor = ColorProvider(day = Color(0xFF475569), night = Color(0xFFCBD5E1))
private val WidgetAccentColor = ColorProvider(day = Color(0xFF0F766E), night = Color(0xFF2DD4BF))
private val WidgetAmberColor = ColorProvider(day = Color(0xFFB45309), night = Color(0xFFFBBF24))
private val WidgetButtonBgColor = ColorProvider(day = Color(0xFF0F766E), night = Color(0xFF2DD4BF))
private val WidgetButtonFgColor = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF042F2E))
private val WidgetSecondaryBgColor = ColorProvider(day = Color(0xFFE2E8F0), night = Color(0xFF334155))

class CrewBidGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val snapshot = UserPreferencesRepository(context).getSnapshot()
        provideContent {
            GlanceTheme {
                WidgetContent(
                    context = context,
                    monthlyPipeline = snapshot.widgetMonthlyPipeline,
                    avgMarginPercent = snapshot.widgetAvgMarginPercent,
                    bidCount = snapshot.widgetBidCount,
                )
            }
        }
    }
}

@Composable
private fun WidgetContent(
    context: Context,
    monthlyPipeline: Double,
    avgMarginPercent: Double,
    bidCount: Int,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetSurfaceColor)
            .cornerRadius(16.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WidgetHeaderRow(context = context, bidCount = bidCount)
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = context.getString(R.string.widget_monthly_fmt, monthlyPipeline),
            style = TextStyle(
                color = WidgetPrimaryTextColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
        Text(
            text = context.getString(R.string.widget_avg_margin, avgMarginPercent),
            style = TextStyle(
                color = WidgetAmberColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
        )
        Spacer(modifier = GlanceModifier.height(10.dp))
        WidgetActionsRow(context = context)
    }
}

@Composable
private fun WidgetHeaderRow(
    context: Context,
    bidCount: Int,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = context.getString(R.string.widget_header_pipeline),
            style = TextStyle(
                color = WidgetAccentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        Text(
            text = context.getString(R.string.widget_active_count, bidCount),
            style = TextStyle(
                color = WidgetMutedTextColor,
                fontSize = 11.sp,
            ),
        )
    }
}

@Composable
private fun WidgetActionsRow(context: Context) {
    val walkthroughIntent = Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        data = Uri.parse("crewbid://new-walkthrough")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val openAppIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            text = context.getString(R.string.widget_new_walkthrough),
            onClick = actionStartActivity(walkthroughIntent),
            colors = ButtonDefaults.buttonColors(
                backgroundColor = WidgetButtonBgColor,
                contentColor = WidgetButtonFgColor,
            ),
        )
        Spacer(modifier = GlanceModifier.width(8.dp))
        Button(
            text = context.getString(R.string.widget_ledger_button),
            onClick = actionStartActivity(openAppIntent),
            colors = ButtonDefaults.buttonColors(
                backgroundColor = WidgetSecondaryBgColor,
                contentColor = WidgetPrimaryTextColor,
            ),
        )
    }
}

class CrewBidWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CrewBidGlanceWidget()
}

object CrewBidWidgetUpdater {
    fun requestUpdate(context: Context) {
        runCatching {
            runBlocking {
                CrewBidGlanceWidget().updateAll(context.applicationContext)
            }
        }
    }
}
