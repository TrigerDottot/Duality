package com.example.data.integrations

import android.content.Context
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.domain.model.HealthSnapshot
import com.example.domain.model.MotivationMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class HealthSyncManager(private val context: Context) {

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class)
    )

    fun isSdkAvailable(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return try {
            HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
        } catch (_: Exception) {
            false
        }
    }

    fun getSdkStatusLabel(): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return "Requires Android 8.0+"
        return try {
            when (HealthConnectClient.getSdkStatus(context)) {
                HealthConnectClient.SDK_AVAILABLE -> "Health Connect Ready"
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> "Health Connect Update Required"
                else -> "Health Connect Unavailable on Device"
            }
        } catch (_: Exception) {
            "Health Connect Unavailable"
        }
    }

    suspend fun readHealthSnapshot(): HealthSnapshot {
        val statusLabel = getSdkStatusLabel()
        if (!isSdkAvailable() || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthSnapshot(
                sdkStatusLabel = statusLabel,
                sdkAvailable = false,
                permissionsGranted = false,
                sleepHoursLastNight = null,
                stepsToday = null,
                recommendedMode = MotivationMode.HERO,
                adaptiveReason = "Connect Health Connect on a supported device to adapt tone from sleep and movement."
            )
        }

        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.containsAll(requiredPermissions)) {
                return HealthSnapshot(
                    sdkStatusLabel = statusLabel,
                    sdkAvailable = true,
                    permissionsGranted = false,
                    sleepHoursLastNight = null,
                    stepsToday = null,
                    recommendedMode = MotivationMode.HERO,
                    adaptiveReason = "Grant sleep & steps permissions in Health Connect to enable adaptive tone."
                )
            }

            val zone = ZoneId.systemDefault()
            val now = Instant.now()
            val startOfToday = LocalDate.now(zone).atStartOfDay(zone).toInstant()
            val sleepWindowStart = now.minus(24, ChronoUnit.HOURS)

            val stepsResponse = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(startOfToday, now)
                )
            )
            val stepsToday = stepsResponse[StepsRecord.COUNT_TOTAL]

            val sleepResponse = client.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(sleepWindowStart, now)
                )
            )
            val totalSleepMinutes = sleepResponse.records.sumOf { record ->
                Duration.between(record.startTime, record.endTime).toMinutes()
            }
            val sleepHours = if (sleepResponse.records.isNotEmpty()) totalSleepMinutes / 60.0 else null

            val (recMode, reason) = computeAdaptiveRecommendation(sleepHours, stepsToday)

            HealthSnapshot(
                sdkStatusLabel = statusLabel,
                sdkAvailable = true,
                permissionsGranted = true,
                sleepHoursLastNight = sleepHours,
                stepsToday = stepsToday,
                recommendedMode = recMode,
                adaptiveReason = reason
            )
        } catch (e: Exception) {
            HealthSnapshot(
                sdkStatusLabel = statusLabel,
                sdkAvailable = true,
                permissionsGranted = false,
                sleepHoursLastNight = null,
                stepsToday = null,
                recommendedMode = MotivationMode.HERO,
                adaptiveReason = e.localizedMessage ?: "Unable to query Health Connect records."
            )
        }
    }

    fun computeAdaptiveRecommendation(
        sleepHours: Double?,
        stepsToday: Long?
    ): Pair<MotivationMode, String> {
        if (sleepHours != null && sleepHours < 6.5) {
            return MotivationMode.HERO to
                "Sleep was ${String.format("%.1f", sleepHours)}h — serving calmer Hero Focus & Mindfulness recovery."
        }
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        if (stepsToday != null && stepsToday < 4000L && hour >= 13) {
            return MotivationMode.VILLAIN to
                "$stepsToday steps logged today — serving a sharper Villain execution nudge."
        }
        return MotivationMode.HERO to "Recovery and movement look balanced — keeping steady Hero discipline."
    }
}
