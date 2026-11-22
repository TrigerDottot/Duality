package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomPersonaEntity
import com.example.domain.model.ActivePersonaSummary
import com.example.domain.model.AiRewriteResult
import com.example.domain.model.CardAspectRatio
import com.example.domain.model.CardFontPairing
import com.example.domain.model.CardTemplateStyle
import com.example.domain.model.MotivationMode
import com.example.domain.model.PersonaArchetype
import com.example.domain.model.QuoteCategory
import com.example.domain.model.QuoteItem
import com.example.domain.model.QuoteMedium
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserProfileDoc
import com.example.ui.AiRewriteState
import com.example.ui.components.HeroVillainToggle
import com.example.ui.components.QuoteCardVisual

@Composable
fun HomeFeedScreen(
    profile: UserProfileDoc,
    activeMode: MotivationMode,
    activePersona: ActivePersonaSummary,
    customPersonas: List<CustomPersonaEntity>,
    selectedCategory: QuoteCategory,
    selectedMedium: QuoteMedium,
    quotes: List<QuoteItem>,
    quoteIndex: Int,
    favoriteIds: Set<String>,
    themePreference: ThemePreference,
    aiRewriteState: AiRewriteState,
    hasAiAccess: Boolean,
    activeAiProviderLabel: String,
    onSelectMode: (MotivationMode) -> Unit,
    onSelectCategory: (QuoteCategory) -> Unit,
    onSelectMedium: (QuoteMedium) -> Unit,
    onCycleQuote: (Int) -> Unit,
    onToggleFavorite: (QuoteItem) -> Unit,
    onToggleTheme: () -> Unit,
    onStartCampaign: (QuoteItem, Int, Int, Boolean, Boolean, Boolean) -> Unit,
    onPublishCommunity: (QuoteItem, CardTemplateStyle) -> Unit,
    onRewriteWithAi: (QuoteItem, MotivationMode, ActivePersonaSummary) -> Unit,
    onSaveAiRewrite: (AiRewriteResult, QuoteCategory) -> Unit,
    onPublishAiRewrite: (AiRewriteResult, QuoteCategory, CardTemplateStyle) -> Unit,
    onResetAiState: () -> Unit,
    onOpenAiKeys: () -> Unit,
    onOpenPaywall: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentQuote = quotes.getOrNull(quoteIndex.coerceIn(0, (quotes.size - 1).coerceAtLeast(0)))
    var showStudioSheet by remember { mutableStateOf(false) }
    var showCampaignDialog by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Minimal Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DUALITY",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (profile.autoMoodSwitch) {
                            "${activePersona.title} • Auto-Switch"
                        } else {
                            activePersona.title
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroVillainToggle(
                        activeMode = activeMode,
                        onSelectMode = onSelectMode
                    )
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("theme_quick_toggle")
                    ) {
                        Icon(
                            imageVector = if (themePreference == ThemePreference.LIGHT) {
                                Icons.Rounded.DarkMode
                            } else {
                                Icons.Rounded.LightMode
                            },
                            contentDescription = "Toggle light or dark mode"
                        )
                    }
                }
            }

            // Category Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuoteCategory.entries.forEach { category ->
                    val locked = category.proPack && !profile.proUnlocked
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { onSelectCategory(category) },
                        label = { Text(category.label) },
                        leadingIcon = if (locked) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Pro Pack",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else null,
                        modifier = Modifier.testTag("category_chip_${category.name.lowercase()}")
                    )
                }
            }

            // Medium / Source Filter Strip (Books, Movies, TV Shows, Songs, Philosophy)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    QuoteMedium.ALL,
                    QuoteMedium.BOOK,
                    QuoteMedium.MOVIE,
                    QuoteMedium.TV_SHOW,
                    QuoteMedium.SONG,
                    QuoteMedium.PHILOSOPHY
                ).forEach { medium ->
                    FilterChip(
                        selected = selectedMedium == medium,
                        onClick = { onSelectMedium(medium) },
                        label = { Text(medium.label) },
                        modifier = Modifier.testTag("medium_chip_${medium.name.lowercase()}")
                    )
                }
            }

            // Editorial Quote Stage
            if (currentQuote != null) {
                val isFavorited = favoriteIds.contains(currentQuote.id)
                val defaultTemplate = if (activeMode == MotivationMode.HERO) {
                    if (profile.proUnlocked) CardTemplateStyle.HERO_MARBLE else CardTemplateStyle.MINIMAL_LIGHT
                } else {
                    if (profile.proUnlocked) CardTemplateStyle.VILLAIN_OBSIDIAN else CardTemplateStyle.MINIMAL_DARK
                }

                AnimatedContent(
                    targetState = currentQuote,
                    transitionSpec = {
                        (fadeIn() + slideInVertically { it / 8 }) togetherWith
                            (fadeOut() + slideOutVertically { -it / 8 })
                    },
                    label = "quote_stage"
                ) { quote ->
                    QuoteCardVisual(
                        quote = quote,
                        template = defaultTemplate,
                        aspectRatio = CardAspectRatio.SQUARE,
                        fontPairing = CardFontPairing.EDITORIAL_SERIF,
                        showWatermark = !profile.proUnlocked,
                        modifier = Modifier.testTag("home_quote_card")
                    )
                }

                // Minimalist Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(
                            onClick = { onCycleQuote(-1) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("prev_quote_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous quote")
                        }
                        FilledTonalIconButton(
                            onClick = { onCycleQuote(1) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("next_quote_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next quote")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(
                            onClick = { onToggleFavorite(currentQuote) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("favorite_quote_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorited) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = if (isFavorited) "Remove from favorites" else "Save quote offline",
                                tint = if (isFavorited) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        FilledTonalIconButton(
                            onClick = { showCampaignDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("launch_campaign_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Remind me this quote"
                            )
                        }

                        FilledTonalIconButton(
                            onClick = {
                                onResetAiState()
                                showAiDialog = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("ai_rewrite_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "AI Voice Rewrite"
                            )
                        }

                        Button(
                            onClick = { showStudioSheet = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("open_studio_button"),
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                }

                // Subtle Habit Loop CTA Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showCampaignDialog = true }
                        .testTag("campaign_quick_card"),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lock this quote as a daily campaign",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Repeat this single line across 7–30 days with Calendar & Health triggers.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Start",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    if (showStudioSheet && currentQuote != null) {
        StudioCardSheet(
            quote = currentQuote,
            isPro = profile.proUnlocked,
            onDismiss = { showStudioSheet = false },
            onPublishToCommunity = onPublishCommunity,
            onOpenPaywall = onOpenPaywall,
            onNotify = onNotify
        )
    }

    if (showCampaignDialog && currentQuote != null) {
        CampaignComposerDialog(
            quote = currentQuote,
            isPro = profile.proUnlocked,
            onDismiss = { showCampaignDialog = false },
            onConfirm = { days, interval, weekdaysOnly, smartCal, smartHealth ->
                showCampaignDialog = false
                onStartCampaign(currentQuote, days, interval, weekdaysOnly, smartCal, smartHealth)
            },
            onOpenPaywall = onOpenPaywall
        )
    }

    if (showAiDialog && currentQuote != null) {
        AiVoiceRewriteDialog(
            quote = currentQuote,
            isPro = profile.proUnlocked,
            hasAiAccess = hasAiAccess,
            activeAiProviderLabel = activeAiProviderLabel,
            initialMode = activeMode,
            activePersona = activePersona,
            customPersonas = customPersonas,
            aiRewriteState = aiRewriteState,
            onDismiss = {
                onResetAiState()
                showAiDialog = false
            },
            onRewrite = { mode, personaSummary ->
                onRewriteWithAi(currentQuote, mode, personaSummary)
            },
            onSaveResult = { result ->
                onSaveAiRewrite(result, currentQuote.category)
                showAiDialog = false
            },
            onShareResultToCommunity = { result ->
                val tpl = if (result.mode == MotivationMode.HERO) {
                    CardTemplateStyle.MINIMAL_LIGHT
                } else CardTemplateStyle.MINIMAL_DARK
                onPublishAiRewrite(result, currentQuote.category, tpl)
                showAiDialog = false
            },
            onOpenAiKeys = {
                showAiDialog = false
                onOpenAiKeys()
            },
            onOpenPaywall = { reason ->
                showAiDialog = false
                onOpenPaywall(reason)
            }
        )
    }
}

@Composable
private fun CampaignComposerDialog(
    quote: QuoteItem,
    isPro: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int, Boolean, Boolean, Boolean) -> Unit,
    onOpenPaywall: (String) -> Unit
) {
    var durationDays by remember { mutableIntStateOf(14) }
    var intervalHours by remember { mutableIntStateOf(6) }
    var weekdaysOnly by remember { mutableStateOf(false) }
    var smartCalendar by remember { mutableStateOf(false) }
    var smartHealth by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quote Reminder Campaign") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "\"${quote.text}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Period", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(7, 14, 30).forEach { days ->
                        FilterChip(
                            selected = durationDays == days,
                            onClick = { durationDays = days },
                            label = { Text("${days}d") }
                        )
                    }
                }

                Text("Cadence (Hours)", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(2, 4, 6, 12, 24).forEach { hrs ->
                        val locked = hrs != 6 && !isPro
                        FilterChip(
                            selected = intervalHours == hrs,
                            onClick = {
                                if (locked) onOpenPaywall("Custom cadence intervals require Duality Pro.")
                                else intervalHours = hrs
                            },
                            label = { Text("${hrs}h") },
                            leadingIcon = if (locked) {
                                { Icon(Icons.Rounded.Lock, contentDescription = "Pro", modifier = Modifier.size(13.dp)) }
                            } else null
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Weekdays only", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = weekdaysOnly,
                        onCheckedChange = {
                            if (it && !isPro) onOpenPaywall("Weekdays-only scheduling requires Duality Pro.")
                            else weekdaysOnly = it
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Smart Calendar Trigger", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Fire before high-stakes blocks",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = smartCalendar,
                        onCheckedChange = {
                            if (it && !isPro) onOpenPaywall("Smart Calendar triggers require Duality Pro.")
                            else smartCalendar = it
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Smart Health Tone Adapt", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Adapt voice from sleep & steps",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = smartHealth,
                        onCheckedChange = {
                            if (it && !isPro) onOpenPaywall("Smart Health adaptation requires Duality Pro.")
                            else smartHealth = it
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(durationDays, intervalHours, weekdaysOnly, smartCalendar, smartHealth) },
                modifier = Modifier.testTag("confirm_campaign_button")
            ) {
                Text("Start Campaign")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AiVoiceRewriteDialog(
    quote: QuoteItem,
    isPro: Boolean,
    hasAiAccess: Boolean,
    activeAiProviderLabel: String,
    initialMode: MotivationMode,
    activePersona: ActivePersonaSummary,
    customPersonas: List<CustomPersonaEntity>,
    aiRewriteState: AiRewriteState,
    onDismiss: () -> Unit,
    onRewrite: (MotivationMode, ActivePersonaSummary) -> Unit,
    onSaveResult: (AiRewriteResult) -> Unit,
    onShareResultToCommunity: (AiRewriteResult) -> Unit,
    onOpenAiKeys: () -> Unit,
    onOpenPaywall: (String) -> Unit
) {
    var targetMode by remember { mutableStateOf(initialMode) }
    var selectedPersona by remember { mutableStateOf(activePersona) }

    val customForMode = remember(customPersonas, targetMode) {
        customPersonas.filter { it.mode == targetMode.name }.map { c ->
            ActivePersonaSummary(
                id = c.id,
                title = c.title,
                description = c.toneDescription,
                systemDirective = c.systemDirective,
                signatureStyle = c.signatureStyle,
                mode = targetMode,
                isCustom = true,
                intensity = c.intensity
            )
        }
    }

    val builtInForMode = remember(targetMode) {
        PersonaArchetype.entries.filter { it.mode == targetMode }.map { arch ->
            ActivePersonaSummary(
                id = arch.name,
                title = arch.title,
                description = arch.description,
                systemDirective = arch.description,
                signatureStyle = if (arch.mode == MotivationMode.HERO) "Calm, grounded, commanding" else "Sharp, surgical, relentless",
                mode = targetMode,
                isCustom = false,
                intensity = activePersona.intensity
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("AI Voice Rewrite") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeAiProviderLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hasAiAccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onOpenAiKeys) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Keys")
                        }
                    }
                }

                if (!hasAiAccess) {
                    Text(
                        text = "AI features run only when you add a valid Gemini, ChatGPT, Claude, or DeepSeek API key or subscribe to Duality Pro.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenAiKeys, modifier = Modifier.weight(1f)) {
                            Text("Add API Key")
                        }
                        Button(
                            onClick = { onOpenPaywall("Subscribe to Duality Pro to use included Gemini AI cleanly with zero setup.") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Go Pro")
                        }
                    }
                } else {
                    Text(
                        text = "Rephrase this quote in any Hero, Villain, or Custom persona voice:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MotivationMode.entries.forEach { mode ->
                            FilterChip(
                                selected = targetMode == mode,
                                onClick = {
                                    targetMode = mode
                                    val firstCustom = customPersonas.firstOrNull { it.mode == mode.name }
                                    selectedPersona = if (firstCustom != null) {
                                        ActivePersonaSummary(
                                            id = firstCustom.id,
                                            title = firstCustom.title,
                                            description = firstCustom.toneDescription,
                                            systemDirective = firstCustom.systemDirective,
                                            signatureStyle = firstCustom.signatureStyle,
                                            mode = mode,
                                            isCustom = true,
                                            intensity = firstCustom.intensity
                                        )
                                    } else {
                                        val def = PersonaArchetype.defaultForMode(mode)
                                        ActivePersonaSummary(
                                            id = def.name,
                                            title = def.title,
                                            description = def.description,
                                            systemDirective = def.description,
                                            signatureStyle = "Focused, decisive",
                                            mode = mode,
                                            isCustom = false,
                                            intensity = activePersona.intensity
                                        )
                                    }
                                },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (customForMode + builtInForMode).forEach { persona ->
                            val builtInEnum = PersonaArchetype.fromRaw(persona.id)
                            val locked = !persona.isCustom && (builtInEnum?.proRequired == true) && !isPro && !hasAiAccess
                            FilterChip(
                                selected = selectedPersona.id == persona.id,
                                onClick = {
                                    if (locked) onOpenPaywall("Unlock ${persona.title} with Duality Pro.")
                                    else selectedPersona = persona
                                },
                                label = {
                                    Text(if (persona.isCustom) "★ ${persona.title}" else persona.title)
                                }
                            )
                        }
                    }
                }

                when (aiRewriteState) {
                    AiRewriteState.Idle -> Unit
                    AiRewriteState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Rewriting in ${selectedPersona.title} voice...")
                        }
                    }
                    is AiRewriteState.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = aiRewriteState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    is AiRewriteState.Success -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "\"${aiRewriteState.result.rewrittenText}\"",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${aiRewriteState.result.personaTitle} · ${aiRewriteState.result.voiceNotes}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (aiRewriteState is AiRewriteState.Success) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onShareResultToCommunity(aiRewriteState.result) },
                        modifier = Modifier.testTag("share_ai_community_button")
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Publish")
                    }
                    Button(
                        onClick = { onSaveResult(aiRewriteState.result) },
                        modifier = Modifier.testTag("save_ai_rewrite_button")
                    ) {
                        Text("Save Vault")
                    }
                }
            } else if (hasAiAccess) {
                Button(
                    onClick = { onRewrite(targetMode, selectedPersona) },
                    enabled = aiRewriteState !is AiRewriteState.Loading,
                    modifier = Modifier.testTag("generate_ai_rewrite_button")
                ) {
                    Text("Rewrite")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
