package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.data.local.DualityDatabase
import com.example.data.local.HabitCheckInEntity
import com.example.data.local.WidgetStateStore

private object CampaignGlanceKeys {
    val REV = intPreferencesKey("campaign_widget_rev")
}

/**
 * Interactive Habit Loop & Campaign Pulse Widget:
 * - Horizontal-only resizing from 2x2 minimum up to 4x2+ (zero vertical clipping).
 * - Adapts layout cleanly across 2x2, 3x2, and 4x2 widths.
 * - Dual purpose: live multi-campaign progress + one-tap Habit Check-In (+1) & Switch Loop actions.
 */
class CampaignQuoteWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = WidgetStateStore(context).readWidgetSnapshot()
        val activeCampaigns = DualityDatabase.getInstance(context)
            .campaignDao()
            .getAllActiveCampaignsOnce()

        val selectedIdx = if (activeCampaigns.isNotEmpty()) {
            state.campaignIndex % activeCampaigns.size
        } else 0
        val primaryCamp = activeCampaigns.getOrNull(selectedIdx)
        val secondaryCamp = if (activeCampaigns.size > 1) {
            activeCampaigns[(selectedIdx + 1) % activeCampaigns.size]
        } else null

        provideContent {
            val prefs = currentState<Preferences>()
            // Observe revision so Glance recomposes cleanly after actions
            val rev = prefs[CampaignGlanceKeys.REV] ?: 0
            val size = LocalSize.current
            CampaignWidgetContent(
                widthDp = size.width.value,
                rev = rev,
                proUnlocked = state.proUnlocked,
                activeCount = activeCampaigns.size,
                primaryTitle = primaryCamp?.let { "${it.mode} • ${it.completedCheckIns}/${it.durationDays}d" }
                    ?: "HABIT LOOP",
                primaryQuote = primaryCamp?.quoteText ?: state.campaignText,
                secondaryQuote = secondaryCamp?.quoteText,
                hasActiveCampaign = primaryCamp != null
            )
        }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(CampaignQuoteWidget::class.java)
            ids.forEach { glanceId ->
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[CampaignGlanceKeys.REV] = (this[CampaignGlanceKeys.REV] ?: 0) + 1
                    }
                }
                CampaignQuoteWidget().update(context, glanceId)
            }
        }
    }
}

@Composable
private fun CampaignWidgetContent(
    widthDp: Float,
    rev: Int,
    proUnlocked: Boolean,
    activeCount: Int,
    primaryTitle: String,
    primaryQuote: String,
    secondaryQuote: String?,
    hasActiveCampaign: Boolean
) {
    val bg = Color(0xFF101319)
    val accent = Color(0xFFE63946)
    val gold = Color(0xFFE0B95B)
    val text = Color(0xFFF3EFE6)
    val muted = Color(0xFF9BA3B4)
    val buttonBg = Color(0xFF212633)

    val isCompact2x2 = widthDp < 200f
    val isWide4x2 = widthDp >= 265f

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(bg))
            .cornerRadius(20.dp)
            .padding(if (isCompact2x2) 10.dp else 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Upper clickable quote area (strictly bounded weight so text never overflows the frame)
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.Top
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isCompact2x2) primaryTitle.take(14) else primaryTitle,
                    style = TextStyle(
                        color = ColorProvider(gold),
                        fontSize = if (isCompact2x2) 9.sp else 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                if (!isCompact2x2) {
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Text(
                        text = if (proUnlocked && activeCount > 1) "MULTI-LOOP ($activeCount)" else "HABIT PULSE",
                        style = TextStyle(
                            color = ColorProvider(accent),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(if (isCompact2x2) 4.dp else 6.dp))

            Text(
                text = "\"$primaryQuote\"",
                style = TextStyle(
                    color = ColorProvider(text),
                    fontSize = if (isCompact2x2) 11.sp else 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = if (isWide4x2 && proUnlocked && secondaryQuote != null) 2 else if (isCompact2x2) 2 else 3
            )

            if (isWide4x2 && proUnlocked && secondaryQuote != null) {
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "SLOT 2 • \"$secondaryQuote\"",
                    style = TextStyle(
                        color = ColorProvider(muted),
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(4.dp))

        // Interactive Habit Check-In & Loop Switcher Footer (second widget purpose!)
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(if (hasActiveCampaign) gold else buttonBg))
                    .cornerRadius(10.dp)
                    .clickable(actionRunCallback<WidgetCheckInAction>())
                    .padding(horizontal = if (isCompact2x2) 8.dp else 11.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (hasActiveCampaign) {
                        if (isCompact2x2) "Done +1" else "Check In +1"
                    } else "Open App",
                    style = TextStyle(
                        color = ColorProvider(if (hasActiveCampaign) bg else text),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }

            if (activeCount > 1) {
                Spacer(modifier = GlanceModifier.width(6.dp))
                Box(
                    modifier = GlanceModifier
                        .background(ColorProvider(buttonBg))
                        .cornerRadius(10.dp)
                        .clickable(actionRunCallback<SwitchCampaignWidgetAction>())
                        .padding(horizontal = if (isCompact2x2) 8.dp else 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isCompact2x2) "↻" else "Switch ↻",
                        style = TextStyle(
                            color = ColorProvider(text),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

class WidgetCheckInAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val db = DualityDatabase.getInstance(context)
        val store = WidgetStateStore(context)
        val activeCampaigns = db.campaignDao().getAllActiveCampaignsOnce()
        if (activeCampaigns.isEmpty()) return

        val snap = store.readWidgetSnapshot()
        val selected = activeCampaigns[snap.campaignIndex % activeCampaigns.size]
        val uid = store.getActiveUserId()?.takeIf { it.isNotBlank() } ?: selected.userId
        val nextCheckIns = selected.completedCheckIns + 1

        db.campaignDao().upsert(selected.copy(completedCheckIns = nextCheckIns))
        db.habitCheckInDao().insert(
            HabitCheckInEntity(
                userId = uid,
                campaignId = selected.id,
                mode = selected.mode,
                triggerSource = "WIDGET_CHECKIN"
            )
        )
        store.updateCampaignWidget(
            campaignText = selected.quoteText,
            campaignProgress = "${nextCheckIns}/${selected.durationDays}d",
            proUnlocked = snap.proUnlocked
        )
        CampaignQuoteWidget.refreshAll(context)
    }
}

class SwitchCampaignWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val db = DualityDatabase.getInstance(context)
        val activeCampaigns = db.campaignDao().getAllActiveCampaignsOnce()
        if (activeCampaigns.isNotEmpty()) {
            WidgetStateStore(context).cycleCampaignWidgetIndex(activeCampaigns.size)
        }
        CampaignQuoteWidget.refreshAll(context)
    }
}

class CampaignQuoteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CampaignQuoteWidget()
}
