package com.example.data.integrations

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.CuratedQuoteCatalog
import com.example.data.local.DualityDatabase
import com.example.domain.model.MotivationMode
import java.util.Calendar

class CampaignWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = DualityDatabase.getInstance(applicationContext)
        val activeCampaigns = db.campaignDao().getAllActiveCampaignsOnce()
        if (activeCampaigns.isEmpty()) return Result.success()

        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val isWeekend = dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY

        val calendarBlocks = CalendarSyncManager(applicationContext).getUpcomingBlocks(windowHours = 2L)
        val highStakesSoon = calendarBlocks.firstOrNull {
            it.highStakes && (it.startTimeMillis - System.currentTimeMillis()) in 0L..(60L * 60L * 1000L)
        }
        val healthSnapshot = HealthSyncManager(applicationContext).readHealthSnapshot()

        val selected = activeCampaigns.firstOrNull { camp ->
            !(camp.weekdaysOnly && isWeekend)
        } ?: return Result.success()

        // Respect default quiet hours if not an immediate manual test
        val isQuietHours = hour >= 23 || hour < 6
        if (isQuietHours && !runAttemptCount.equals(-1)) {
            // Still allow immediate OneTimeWork when explicitly requested; periodic checks skip deep night
            if (tags.any { it.contains("duality_campaign_sync_work") }) {
                return Result.success()
            }
        }

        val (title, quoteText, subtitle) = when {
            selected.smartCalendarTrigger && highStakesSoon != null -> {
                val mins = ((highStakesSoon.startTimeMillis - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1L)
                Triple(
                    "Before \"${highStakesSoon.title}\" (in ${mins}m)",
                    selected.quoteText,
                    "${selected.author} • Smart Calendar Trigger"
                )
            }
            selected.smartHealthTrigger && healthSnapshot.permissionsGranted -> {
                val adaptedQuote = if (healthSnapshot.recommendedMode == MotivationMode.HERO && selected.mode == MotivationMode.VILLAIN.name) {
                    CuratedQuoteCatalog.quotes.first { it.mode == MotivationMode.HERO }.text
                } else {
                    selected.quoteText
                }
                Triple(
                    "Duality • ${healthSnapshot.recommendedMode.label} Adaptive Check",
                    adaptedQuote,
                    healthSnapshot.adaptiveReason
                )
            }
            else -> {
                Triple(
                    "Duality • ${selected.mode.lowercase().replaceFirstChar { it.uppercase() }} Campaign",
                    selected.quoteText,
                    "${selected.author} • Day ${selected.completedCheckIns + 1}/${selected.durationDays}"
                )
            }
        }

        CampaignNotificationManager.postInspirationNotification(
            context = applicationContext,
            notificationId = selected.id.hashCode(),
            title = title,
            quoteText = quoteText,
            subtitle = subtitle
        )

        return Result.success()
    }
}
