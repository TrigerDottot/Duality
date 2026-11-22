package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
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
import com.example.data.local.WidgetSnapshotState
import com.example.data.local.WidgetStateStore
import com.example.domain.model.MotivationMode

private object DailyGlanceKeys {
    val QUOTE_ID = stringPreferencesKey("glance_quote_id")
    val QUOTE_TEXT = stringPreferencesKey("glance_quote_text")
    val AUTHOR = stringPreferencesKey("glance_author")
    val CATEGORY = stringPreferencesKey("glance_category")
    val MODE = stringPreferencesKey("glance_mode")
    val FAVORITED = booleanPreferencesKey("glance_favorited")
    val REV = intPreferencesKey("glance_rev")
}

class DailyQuoteWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val fallback = WidgetStateStore(context).readWidgetSnapshot()
        provideContent {
            val prefs = currentState<Preferences>()
            val modeRaw = prefs[DailyGlanceKeys.MODE] ?: fallback.mode.name
            val mode = MotivationMode.entries.firstOrNull { it.name == modeRaw } ?: fallback.mode
            val state = WidgetSnapshotState(
                quoteId = prefs[DailyGlanceKeys.QUOTE_ID] ?: fallback.quoteId,
                quoteText = prefs[DailyGlanceKeys.QUOTE_TEXT] ?: fallback.quoteText,
                author = prefs[DailyGlanceKeys.AUTHOR] ?: fallback.author,
                category = prefs[DailyGlanceKeys.CATEGORY] ?: fallback.category,
                mode = mode,
                isFavorited = prefs[DailyGlanceKeys.FAVORITED] ?: fallback.isFavorited,
                campaignText = fallback.campaignText,
                campaignProgress = fallback.campaignProgress,
                campaignIndex = fallback.campaignIndex,
                proUnlocked = fallback.proUnlocked
            )
            DailyWidgetContent(state)
        }
    }

    companion object {
        suspend fun syncSnapshotToAllWidgets(context: Context, snapshot: WidgetSnapshotState) {
            val manager = androidx.glance.appwidget.GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(DailyQuoteWidget::class.java)
            ids.forEach { glanceId ->
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[DailyGlanceKeys.QUOTE_ID] = snapshot.quoteId
                        this[DailyGlanceKeys.QUOTE_TEXT] = snapshot.quoteText
                        this[DailyGlanceKeys.AUTHOR] = snapshot.author
                        this[DailyGlanceKeys.CATEGORY] = snapshot.category
                        this[DailyGlanceKeys.MODE] = snapshot.mode.name
                        this[DailyGlanceKeys.FAVORITED] = snapshot.isFavorited
                        this[DailyGlanceKeys.REV] = (this[DailyGlanceKeys.REV] ?: 0) + 1
                    }
                }
                DailyQuoteWidget().update(context, glanceId)
            }
        }
    }
}

@Composable
private fun DailyWidgetContent(state: WidgetSnapshotState) {
    val isHero = state.mode == MotivationMode.HERO
    val bgColor = if (isHero) Color(0xFF171A21) else Color(0xFF0B0D11)
    val accentColor = if (isHero) Color(0xFFE0B95B) else Color(0xFFE63946)
    val textColor = Color(0xFFF3EFE6)
    val mutedColor = Color(0xFF9BA3B4)
    val buttonBg = Color(0xFF232834)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(bgColor))
            .cornerRadius(20.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Clickable content region (separated from bottom buttons so action clicks never get swallowed)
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
                    text = "${state.mode.label.uppercase()} • ${state.category.uppercase()}",
                    style = TextStyle(
                        color = ColorProvider(accentColor),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "DUALITY",
                    style = TextStyle(
                        color = ColorProvider(mutedColor),
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Text(
                text = "\"${state.quoteText}\"",
                style = TextStyle(
                    color = ColorProvider(textColor),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 4
            )

            Spacer(modifier = GlanceModifier.height(4.dp))

            Text(
                text = "— ${state.author}",
                style = TextStyle(
                    color = ColorProvider(mutedColor),
                    fontSize = 11.sp
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(buttonBg))
                    .cornerRadius(12.dp)
                    .clickable(actionRunCallback<CycleQuoteAction>())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Next →",
                    style = TextStyle(
                        color = ColorProvider(textColor),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(if (state.isFavorited) accentColor else buttonBg))
                    .cornerRadius(12.dp)
                    .clickable(actionRunCallback<QuickSaveQuoteAction>())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (state.isFavorited) "Saved ✓" else "Save",
                    style = TextStyle(
                        color = ColorProvider(if (state.isFavorited) bgColor else textColor),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

class CycleQuoteAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val next = WidgetStateStore(context).cycleWidgetQuote()
        DailyQuoteWidget.syncSnapshotToAllWidgets(context, next)
    }
}

class QuickSaveQuoteAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val updated = WidgetStateStore(context).toggleWidgetFavorite()
        DailyQuoteWidget.syncSnapshotToAllWidgets(context, updated)
    }
}

class DailyQuoteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyQuoteWidget()
}
