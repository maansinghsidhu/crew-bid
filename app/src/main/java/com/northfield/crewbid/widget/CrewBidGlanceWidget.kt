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
import androidx.glance.unit.ColorProvider
import com.northfield.crewbid.MainActivity
import com.northfield.crewbid.data.local.UserPreferencesRepository
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

private val WidgetSurface = ColorProvider(Color(0xFFFFFFFF))
private val WidgetPrimaryText = ColorProvider(Color(0xFF0F172A))
private val WidgetMutedText = ColorProvider(Color(0xFF475569))
private val WidgetAccent = ColorProvider(Color(0xFF0F766E))
private val WidgetAmber = ColorProvider(Color(0xFFB45309))
private val WidgetButtonBg = ColorProvider(Color(0xFF0F766E))
private val WidgetButtonFg = ColorProvider(Color(0xFFFFFFFF))
private val WidgetSecondaryBg = ColorProvider(Color(0xFFE2E8F0))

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
    val walkthroughIntent = Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        data = Uri.parse("crewbid://new-walkthrough")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val openAppIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetSurface)
            .cornerRadius(16.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "CREWBID PIPELINE",
                style = TextStyle(
                    color = WidgetAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = "$bidCount active",
                style = TextStyle(
                    color = WidgetMutedText,
                    fontSize = 11.sp,
                ),
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        Text(
            text = String.format(Locale.US, "$%,.0f / mo", monthlyPipeline),
            style = TextStyle(
                color = WidgetPrimaryText,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            ),
        )

        Text(
            text = String.format(Locale.US, "Avg Gross Margin: %.1f%%", avgMarginPercent),
            style = TextStyle(
                color = WidgetAmber,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
        )

        Spacer(modifier = GlanceModifier.height(10.dp))

        WidgetActionButtons(
            walkthroughIntent = walkthroughIntent,
            openAppIntent = openAppIntent,
        )
    }
}

@Composable
private fun WidgetActionButtons(
    walkthroughIntent: Intent,
    openAppIntent: Intent,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            text = "+ New Walkthrough",
            onClick = actionStartActivity(walkthroughIntent),
            colors = ButtonDefaults.buttonColors(
                backgroundColor = WidgetButtonBg,
                contentColor = WidgetButtonFg,
            ),
        )
        Spacer(modifier = GlanceModifier.width(8.dp))
        Button(
            text = "Ledger",
            onClick = actionStartActivity(openAppIntent),
            colors = ButtonDefaults.buttonColors(
                backgroundColor = WidgetSecondaryBg,
                contentColor = WidgetPrimaryText,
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
                withTimeoutOrNull(1_500L) {
                    CrewBidGlanceWidget().updateAll(context.applicationContext)
                }
            }
        }
    }
}
