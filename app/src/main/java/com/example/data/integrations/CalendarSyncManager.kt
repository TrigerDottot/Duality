package com.example.data.integrations

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.domain.model.CalendarBlock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class CalendarSyncManager(private val context: Context) {

    fun hasCalendarPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

    suspend fun getUpcomingBlocks(windowHours: Long = 12L): List<CalendarBlock> =
        withContext(Dispatchers.IO) {
            if (!hasCalendarPermission()) return@withContext emptyList()

            val now = System.currentTimeMillis()
            val endWindow = now + TimeUnit.HOURS.toMillis(windowHours)
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, now)
            ContentUris.appendId(builder, endWindow)

            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END
            )

            val results = mutableListOf<CalendarBlock>()
            try {
                context.contentResolver.query(
                    builder.build(),
                    projection,
                    null,
                    null,
                    "${CalendarContract.Instances.BEGIN} ASC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                    val titleCol = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                    val beginCol = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                    val endCol = cursor.getColumnIndex(CalendarContract.Instances.END)

                    while (cursor.moveToNext() && results.size < 8) {
                        val eventId = if (idCol >= 0) cursor.getLong(idCol) else 0L
                        val title = if (titleCol >= 0) cursor.getString(titleCol).orEmpty() else ""
                        val begin = if (beginCol >= 0) cursor.getLong(beginCol) else 0L
                        val end = if (endCol >= 0) cursor.getLong(endCol) else 0L
                        if (title.isNotBlank()) {
                            results.add(
                                CalendarBlock(
                                    id = eventId,
                                    title = title,
                                    startTimeMillis = begin,
                                    endTimeMillis = end,
                                    highStakes = isHighStakesEvent(title)
                                )
                            )
                        }
                    }
                }
            } catch (_: SecurityException) {
                return@withContext emptyList()
            } catch (_: Exception) {
                return@withContext emptyList()
            }
            results
        }

    private fun isHighStakesEvent(title: String): Boolean {
        val lower = title.lowercase()
        val keywords = listOf(
            "presentation", "pitch", "deep work", "focus", "review",
            "interview", "demo", "deadline", "launch", "board", "exam", "1:1"
        )
        return keywords.any { lower.contains(it) }
    }
}
