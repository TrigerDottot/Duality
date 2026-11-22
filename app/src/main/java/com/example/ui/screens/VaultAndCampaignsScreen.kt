package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import com.example.data.integrations.CalendarSyncManager
import com.example.data.integrations.CampaignNotificationManager
import com.example.data.integrations.HealthSyncManager
import com.example.data.local.CampaignEntity
import com.example.data.local.CustomQuoteEntity
import com.example.data.local.FavoriteQuoteEntity
import com.example.data.local.HabitCheckInEntity
import com.example.domain.model.CalendarBlock
import com.example.domain.model.HealthSnapshot
import com.example.domain.model.MotivationMode
import com.example.domain.model.QuoteCategory
import com.example.domain.model.QuoteItem
import com.example.domain.model.UserProfileDoc
import com.example.ui.theme.HeroNightGold
import com.example.ui.theme.VillainCrimson
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VaultAndCampaignsScreen(
    profile: UserProfileDoc,
    favorites: List<FavoriteQuoteEntity>,
    customQuotes: List<CustomQuoteEntity>,
    campaigns: List<CampaignEntity>,
    recentCheckIns: List<HabitCheckInEntity>,
    calendarBlocks: List<CalendarBlock>,
    healthSnapshot: HealthSnapshot,
    activeMode: MotivationMode,
    onRemoveFavorite: (QuoteItem) -> Unit,
    onAddCustomQuote: (String, String, QuoteCategory, MotivationMode) -> Unit,
    onDeleteCustomQuote: (String) -> Unit,
    onToggleCampaignActive: (CampaignEntity) -> Unit,
    onLogCheckIn: (CampaignEntity) -> Unit,
    onDeleteCampaign: (String) -> Unit,
    onTriggerSmartNotification: () -> Unit,
    onRefreshCalendar: () -> Unit,
    onRefreshHealth: () -> Unit,
    onManualWellnessCheckIn: (Double, Long) -> Unit,
    onOpenPaywall: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddMantraDialog by remember { mutableStateOf(false) }
    var showManualWellnessDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Vault & Loops",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = "Offline library, habit campaigns & smart triggers",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (selectedTab == 0) {
                    Button(
                        onClick = { showAddMantraDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("add_mantra_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mantra")
                    }
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Vault (${favorites.size + customQuotes.size})") },
                    modifier = Modifier.testTag("tab_vault")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Campaigns (${campaigns.count { it.active }})") },
                    modifier = Modifier.testTag("tab_campaigns")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Smart Sync") },
                    modifier = Modifier.testTag("tab_smart_sync")
                )
            }

            when (selectedTab) {
                0 -> VaultTabContent(
                    favorites = favorites,
                    customQuotes = customQuotes,
                    onRemoveFavorite = onRemoveFavorite,
                    onDeleteCustom = onDeleteCustomQuote
                )
                1 -> CampaignsTabContent(
                    profile = profile,
                    campaigns = campaigns,
                    recentCheckIns = recentCheckIns,
                    onToggleActive = onToggleCampaignActive,
                    onLogCheckIn = onLogCheckIn,
                    onDeleteCampaign = onDeleteCampaign,
                    onTriggerSmartNotification = onTriggerSmartNotification,
                    onOpenPaywall = onOpenPaywall
                )
                2 -> SmartSyncTabContent(
                    isPro = profile.proUnlocked,
                    calendarBlocks = calendarBlocks,
                    healthSnapshot = healthSnapshot,
                    onRefreshCalendar = onRefreshCalendar,
                    onRefreshHealth = onRefreshHealth,
                    onOpenManualWellness = { showManualWellnessDialog = true },
                    onOpenPaywall = onOpenPaywall,
                    onNotify = onNotify
                )
            }
        }
    }

    if (showAddMantraDialog) {
        AddMantraDialog(
            defaultMode = activeMode,
            onDismiss = { showAddMantraDialog = false },
            onSave = { text, author, cat, mode ->
                showAddMantraDialog = false
                onAddCustomQuote(text, author, cat, mode)
            }
        )
    }

    if (showManualWellnessDialog) {
        ManualWellnessDialog(
            onDismiss = { showManualWellnessDialog = false },
            onApply = { sleep, steps ->
                showManualWellnessDialog = false
                onManualWellnessCheckIn(sleep, steps)
            }
        )
    }
}

@Composable
private fun VaultTabContent(
    favorites: List<FavoriteQuoteEntity>,
    customQuotes: List<CustomQuoteEntity>,
    onRemoveFavorite: (QuoteItem) -> Unit,
    onDeleteCustom: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (customQuotes.isNotEmpty()) {
            item {
                Text(
                    text = "Personal Mantras & AI Rewrites",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(customQuotes, key = { "c_${it.id}" }) { custom ->
                VaultQuoteCard(
                    text = custom.text,
                    author = custom.author,
                    tag = "${custom.mode} • ${custom.category} • VAULT",
                    isHero = custom.mode == MotivationMode.HERO.name,
                    onDelete = { onDeleteCustom(custom.id) }
                )
            }
        }

        item {
            Text(
                text = "Offline Favorites (Available Without Network)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (favorites.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Bookmark quotes from Today or Community to access them offline anytime.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(favorites, key = { "f_${it.id}" }) { fav ->
                val mode = MotivationMode.entries.firstOrNull { it.name == fav.mode } ?: MotivationMode.HERO
                VaultQuoteCard(
                    text = fav.text,
                    author = fav.author,
                    tag = "${mode.label.uppercase()} • ${fav.category.uppercase()}",
                    isHero = mode == MotivationMode.HERO,
                    onDelete = {
                        onRemoveFavorite(
                            QuoteItem(
                                id = fav.id,
                                text = fav.text,
                                author = fav.author,
                                category = QuoteCategory.fromRaw(fav.category),
                                mode = mode
                            )
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun VaultQuoteCard(
    text: String,
    author: String,
    tag: String,
    isHero: Boolean,
    onDelete: () -> Unit
) {
    val accent = if (isHero) HeroNightGold else VillainCrimson
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
                Text(
                    text = "\"$text\"",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "— $author",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkRemove,
                    contentDescription = "Remove from vault",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CampaignsTabContent(
    profile: UserProfileDoc,
    campaigns: List<CampaignEntity>,
    recentCheckIns: List<HabitCheckInEntity>,
    onToggleActive: (CampaignEntity) -> Unit,
    onLogCheckIn: (CampaignEntity) -> Unit,
    onDeleteCampaign: (String) -> Unit,
    onTriggerSmartNotification: () -> Unit,
    onOpenPaywall: (String) -> Unit
) {
    val heroCheckIns = recentCheckIns.count { it.mode == MotivationMode.HERO.name }
    val villainCheckIns = recentCheckIns.count { it.mode == MotivationMode.VILLAIN.name }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Habit & Campaign Analytics Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Habit & Campaign Insights", style = MaterialTheme.typography.titleLarge)
                        if (!profile.proUnlocked) {
                            TextButton(onClick = { onOpenPaywall("Unlock unlimited simultaneous campaigns and deep streak insights.") }) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Pro")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InsightPill(
                            label = "Streak",
                            value = "${profile.streakDays}d",
                            modifier = Modifier.weight(1f)
                        )
                        InsightPill(
                            label = "Check-Ins",
                            value = "${profile.checkInsCount}",
                            modifier = Modifier.weight(1f)
                        )
                        InsightPill(
                            label = "Hero / Villain",
                            value = "$heroCheckIns / $villainCheckIns",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedButton(
                        onClick = onTriggerSmartNotification,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_smart_notification_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Smart Campaign Notification Now")
                    }
                }
            }
        }

        if (campaigns.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No reminder campaigns yet. Tap the bell icon on any quote in Today to lock one quote for 7–30 days.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(campaigns, key = { it.id }) { camp ->
                val isHero = camp.mode == MotivationMode.HERO.name
                val accent = if (isHero) HeroNightGold else VillainCrimson
                val progress = (camp.completedCheckIns.toFloat() / camp.durationDays.coerceAtLeast(1)).coerceIn(0f, 1f)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isHero) Icons.Rounded.Shield else Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${camp.mode} • Every ${camp.intervalHours}h • ${camp.durationDays}d",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent
                                )
                            }
                            Text(
                                text = if (camp.active) "ACTIVE" else "PAUSED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = "\"${camp.quoteText}\"",
                            style = MaterialTheme.typography.titleMedium
                        )

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = accent
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${camp.completedCheckIns} / ${camp.durationDays} check-ins",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row {
                                TextButton(onClick = { onLogCheckIn(camp) }) {
                                    Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Check In")
                                }
                                IconButton(onClick = { onToggleActive(camp) }) {
                                    Icon(
                                        imageVector = if (camp.active) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (camp.active) "Pause campaign" else "Resume campaign"
                                    )
                                }
                                IconButton(onClick = { onDeleteCampaign(camp.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete campaign")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SmartSyncTabContent(
    isPro: Boolean,
    calendarBlocks: List<CalendarBlock>,
    healthSnapshot: HealthSnapshot,
    onRefreshCalendar: () -> Unit,
    onRefreshHealth: () -> Unit,
    onOpenManualWellness: () -> Unit,
    onOpenPaywall: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val calendarManager = remember(context) { CalendarSyncManager(context) }
    val healthManager = remember(context) { HealthSyncManager(context) }

    var hasNotifPerm by remember {
        mutableStateOf(CampaignNotificationManager.hasNotificationPermission(context))
    }
    var hasCalPerm by remember {
        mutableStateOf(calendarManager.hasCalendarPermission())
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        onNotify(if (granted) "Notification permission granted" else "Notifications denied")
    }

    val calLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCalPerm = granted
        if (granted) onRefreshCalendar()
        onNotify(if (granted) "Google Calendar synced" else "Calendar permission denied")
    }

    val healthLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        if (granted.containsAll(healthManager.requiredPermissions)) {
            onRefreshHealth()
            onNotify("Health Connect synced")
        } else {
            onNotify("Health Connect permissions not fully granted")
        }
    }

    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Notifications Permission Card
        item {
            SyncFeatureCard(
                icon = Icons.Rounded.NotificationsActive,
                title = "Daily Notification Engine",
                status = if (hasNotifPerm) "Permission Granted" else "Permission Required",
                description = "Delivers scheduled quote campaigns, high-stakes block alerts, and quiet-hour filtering.",
                actionLabel = if (hasNotifPerm) "Enabled" else "Allow Notifications",
                actionEnabled = !hasNotifPerm,
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        hasNotifPerm = true
                    }
                }
            )
        }

        // 2. Google Calendar Sync Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Google Calendar Sync", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (hasCalPerm) "Connected to Android Calendar" else "Not connected",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (hasCalPerm) {
                            IconButton(onClick = onRefreshCalendar) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh calendar")
                            }
                        } else {
                            Button(
                                onClick = { calLauncher.launch(Manifest.permission.READ_CALENDAR) },
                                modifier = Modifier.testTag("grant_calendar_button")
                            ) {
                                Text("Connect")
                            }
                        }
                    }

                    if (!isPro) {
                        Text(
                            text = "Pro Smart Trigger: Automatically fires a quote 15 min before high-stakes blocks.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = { onOpenPaywall("Unlock automated pre-event Calendar triggers with Duality Pro.") }) {
                            Text("Unlock Smart Calendar Triggers")
                        }
                    } else if (hasCalPerm) {
                        if (calendarBlocks.isEmpty()) {
                            Text(
                                text = "No upcoming calendar events found in the next 24 hours.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            calendarBlocks.take(4).forEach { block ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(block.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(
                                            text = timeFmt.format(Date(block.startTimeMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (block.highStakes) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = VillainCrimson.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = "HIGH STAKES",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VillainCrimson,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Health Connect (Android Health Data) Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Health Connect Sync", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = healthSnapshot.sdkStatusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (healthSnapshot.sdkAvailable && !healthSnapshot.permissionsGranted) {
                            Button(
                                onClick = { healthLauncher.launch(healthManager.requiredPermissions) },
                                modifier = Modifier.testTag("grant_health_button")
                            ) {
                                Text("Connect")
                            }
                        } else if (healthSnapshot.sdkAvailable) {
                            IconButton(onClick = onRefreshHealth) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh health metrics")
                            }
                        }
                    }

                    if (healthSnapshot.sleepHoursLastNight != null || healthSnapshot.stepsToday != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InsightPill(
                                label = "Sleep",
                                value = healthSnapshot.sleepHoursLastNight?.let { String.format(Locale.getDefault(), "%.1fh", it) } ?: "—",
                                modifier = Modifier.weight(1f)
                            )
                            InsightPill(
                                label = "Steps",
                                value = healthSnapshot.stepsToday?.toString() ?: "—",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        text = healthSnapshot.adaptiveReason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = onOpenManualWellness,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_wellness_checkin_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Log Manual Wellness Check-In")
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncFeatureCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    status: String,
    description: String,
    actionLabel: String,
    actionEnabled: Boolean,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (actionEnabled) {
                    Button(onClick = onAction) { Text(actionLabel) }
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddMantraDialog(
    defaultMode: MotivationMode,
    onDismiss: () -> Unit,
    onSave: (String, String, QuoteCategory, MotivationMode) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("Personal Note") }
    var mode by remember { mutableStateOf(defaultMode) }
    var category by remember { mutableStateOf(QuoteCategory.FOCUS) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Personal Vault") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 400) text = it },
                    label = { Text("Mantra or project note") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { if (it.length <= 60) author = it },
                    label = { Text("Source / Tag") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MotivationMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        QuoteCategory.FOCUS,
                        QuoteCategory.MINDFULNESS,
                        QuoteCategory.PRODUCTIVITY,
                        QuoteCategory.RESILIENCE
                    ).forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (text.isNotBlank()) onSave(text, author, category, mode) },
                enabled = text.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ManualWellnessDialog(
    onDismiss: () -> Unit,
    onApply: (Double, Long) -> Unit
) {
    var sleepHours by remember { mutableFloatStateOf(7.0f) }
    var steps by remember { mutableFloatStateOf(5500f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Wellness Tone Check-In") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Adjust sleep & movement if Health Connect isn't installed on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Last night sleep: ${String.format(Locale.getDefault(), "%.1f", sleepHours)} hours")
                Slider(
                    value = sleepHours,
                    onValueChange = { sleepHours = it },
                    valueRange = 3.5f..10.0f
                )
                Text("Steps today: ${steps.toLong()}")
                Slider(
                    value = steps,
                    onValueChange = { steps = it },
                    valueRange = 500f..14000f
                )
            }
        },
        confirmButton = {
            Button(onClick = { onApply(sleepHours.toDouble(), steps.toLong()) }) {
                Text("Adapt Tone")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
