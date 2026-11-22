package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CustomPersonaEntity
import com.example.data.local.ProviderKeySummary
import com.example.domain.model.ActivePersonaSummary
import com.example.domain.model.AiProvider
import com.example.domain.model.MotivationMode
import com.example.domain.model.PersonaArchetype
import com.example.domain.model.PlanTier
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserProfileDoc
import com.example.domain.pricing.OfferTier
import com.example.domain.pricing.PlanOfferOption
import com.example.domain.pricing.PricingOfferState
import com.example.ui.theme.HeroNightGold
import com.example.ui.theme.VillainCrimson

@Composable
fun ProfileAndPaywallScreen(
    profile: UserProfileDoc,
    activePersona: ActivePersonaSummary,
    customPersonas: List<CustomPersonaEntity>,
    themePreference: ThemePreference,
    hasAiAccess: Boolean,
    selectedAiProvider: AiProvider,
    providerSummaries: List<ProviderKeySummary>,
    onUpdateTheme: (ThemePreference) -> Unit,
    onUpdateBuiltInPersona: (PersonaArchetype, Float, Boolean, Int, Int) -> Unit,
    onUpdateActiveTuning: (Float, Boolean, Int, Int) -> Unit,
    onActivateCustomPersona: (CustomPersonaEntity) -> Unit,
    onOpenPersonaBuilder: (CustomPersonaEntity?) -> Unit,
    onDeleteCustomPersona: (String) -> Unit,
    onOpenAiKeys: () -> Unit,
    onOpenPaywall: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var intensity by remember(profile.intensity) { mutableFloatStateOf(profile.intensity.toFloat()) }
    var autoSwitch by remember(profile.autoMoodSwitch) { mutableStateOf(profile.autoMoodSwitch) }
    val plan = PlanTier.fromRaw(profile.planTier)
    val verifiedKeyCount = providerSummaries.count { it.hasValidKey }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "Profile & Persona",
                style = MaterialTheme.typography.headlineLarge
            )

            // User Identity Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (!profile.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = profile.photoUrl,
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = profile.displayName.take(1).uppercase(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Column {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "${plan.label} • ${profile.streakDays}d streak",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (profile.proUnlocked) HeroNightGold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!profile.proUnlocked) {
                        Button(
                            onClick = { onOpenPaywall("Remove all ads and unlock full Duality Pro.") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("profile_upgrade_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Go Pro")
                        }
                    }
                }
            }

            // AI Engine & BYOK Keys Card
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("AI Providers & API Keys", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = when {
                                        profile.proUnlocked && selectedAiProvider == AiProvider.INCLUDED_PRO ->
                                            "Active: Duality Pro Included Gemini"
                                        verifiedKeyCount > 0 ->
                                            "Active: ${selectedAiProvider.displayName} ($verifiedKeyCount key verified)"
                                        else -> "Locked — Add Gemini, ChatGPT, Claude, DeepSeek key or Go Pro"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hasAiAccess) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenAiKeys,
                            modifier = Modifier.testTag("open_ai_keys_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (hasAiAccess) "Configure" else "Add Key")
                        }
                    }
                }
            }

            // Appearance Selector
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemePreference.entries.forEach { pref ->
                            FilterChip(
                                selected = themePreference == pref,
                                onClick = { onUpdateTheme(pref) },
                                label = { Text(pref.label) },
                                modifier = Modifier.testTag("theme_pref_${pref.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Custom & Built-In Hero / Villain Persona Archetypes
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Hero / Villain Voice Tuning", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Last selected persona is remembered per side.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onOpenPersonaBuilder(null) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("create_persona_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New")
                        }
                    }

                    // Custom & Cloned Personas
                    if (customPersonas.isNotEmpty()) {
                        Text(
                            text = "Your Custom & Cloned Personas",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        customPersonas.forEach { persona ->
                            val isSelected = activePersona.id == persona.id
                            val pMode = MotivationMode.entries.firstOrNull { it.name == persona.mode }
                                ?: MotivationMode.HERO
                            val accent = if (pMode == MotivationMode.HERO) HeroNightGold else VillainCrimson

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) accent.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .border(
                                        width = if (isSelected) 1.dp else 0.dp,
                                        color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onActivateCustomPersona(persona) }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${pMode.label.uppercase()} • ${persona.title}${if (persona.aiGenerated) " (AI)" else ""}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = accent
                                    )
                                    Text(
                                        text = persona.toneDescription,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isSelected) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Active", tint = accent)
                                    }
                                    IconButton(onClick = { onOpenPersonaBuilder(persona) }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit persona")
                                    }
                                    IconButton(onClick = { onDeleteCustomPersona(persona.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete persona")
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Built-In Archetypes",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    PersonaArchetype.entries.forEach { arch ->
                        val locked = arch.proRequired && !profile.proUnlocked
                        val selected = activePersona.id == arch.name
                        val accent = if (arch.mode == MotivationMode.HERO) HeroNightGold else VillainCrimson

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) accent.copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                )
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    if (locked) {
                                        onOpenPaywall("Unlock ${arch.title} voice archetype with Duality Pro.")
                                    } else {
                                        onUpdateBuiltInPersona(
                                            arch,
                                            intensity,
                                            autoSwitch,
                                            profile.quietHoursStart.toInt(),
                                            profile.quietHoursEnd.toInt()
                                        )
                                    }
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${arch.mode.label.uppercase()} • ${arch.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent
                                )
                                Text(
                                    text = arch.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (locked) {
                                Icon(Icons.Rounded.Lock, contentDescription = "Pro", modifier = Modifier.size(18.dp))
                            } else if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = accent)
                            }
                        }
                    }

                    Text(
                        text = "Voice Intensity: ${(intensity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = intensity,
                        onValueChange = { intensity = it },
                        onValueChangeFinished = {
                            onUpdateActiveTuning(
                                intensity,
                                autoSwitch,
                                profile.quietHoursStart.toInt(),
                                profile.quietHoursEnd.toInt()
                            )
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mood-to-Mode Auto-Switching", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Villain in morning execution blocks (6a–12p), Hero in evening wind-down.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoSwitch,
                            onCheckedChange = { checked ->
                                if (checked && !profile.proUnlocked) {
                                    onOpenPaywall("Mood-to-Mode Auto-Switching is a Duality Pro feature.")
                                } else {
                                    autoSwitch = checked
                                    onUpdateActiveTuning(
                                        intensity,
                                        checked,
                                        profile.quietHoursStart.toInt(),
                                        profile.quietHoursEnd.toInt()
                                    )
                                }
                            },
                            modifier = Modifier.testTag("auto_mood_switch")
                        )
                    }

                    // Pro Quiet Hours Window
                    val quietWindows = listOf(
                        Triple("10 PM – 7 AM", 22, 7),
                        Triple("11 PM – 6 AM", 23, 6),
                        Triple("9 PM – 8 AM", 21, 8)
                    )
                    Text("Quiet Hours (Do-Not-Disturb)", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quietWindows.forEach { (label, startH, endH) ->
                            val isSelected = profile.quietHoursStart.toInt() == startH &&
                                profile.quietHoursEnd.toInt() == endH
                            val locked = !profile.proUnlocked && !(startH == 22 && endH == 7)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (locked) {
                                        onOpenPaywall("Custom Quiet Hours windows require Duality Pro.")
                                    } else {
                                        onUpdateActiveTuning(
                                            intensity,
                                            autoSwitch,
                                            startH,
                                            endH
                                        )
                                    }
                                },
                                label = { Text(label) },
                                leadingIcon = if (locked) {
                                    { Icon(Icons.Rounded.Lock, contentDescription = "Pro", modifier = Modifier.size(14.dp)) }
                                } else null
                            )
                        }
                    }
                }
            }

            // Home Widgets Info Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Home Screen Widgets", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Add Duality Daily (cycle Next → & Save/Undo offline) or Duality Campaigns (horizontally resizable 2x2 to 4x2 habit pulse with one-tap Check In +1 & Loop Switcher).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Sign Out
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out")
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaywallSheet(
    reason: String?,
    offerState: PricingOfferState,
    onDismiss: () -> Unit,
    onSelectPlan: (PlanTier) -> Unit,
    onOpenAiKeys: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPlan by remember { mutableStateOf(PlanTier.ANNUAL) }
    var showCostBreakdown by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Duality Pro",
                style = MaterialTheme.typography.displayMedium
            )
            Text(
                text = reason ?: "Zero ads, included Gemini AI, persona cloning, and unlimited smart habit loops.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Dynamic Sales & Offers Banner for hesitant users
            if (offerState.offerTier != OfferTier.STANDARD && offerState.bannerTitle != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HeroNightGold.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, HeroNightGold.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .testTag("hesitation_offer_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalOffer,
                            contentDescription = null,
                            tint = HeroNightGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = offerState.bannerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = HeroNightGold,
                                fontWeight = FontWeight.Bold
                            )
                            offerState.bannerSubtitle?.let { sub ->
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProBullet("Zero Ads across every screen")
                ProBullet("Included Gemini AI rewriting & persona autogeneration (no setup)")
                ProBullet("Clone any AI persona from the Community Feed")
                ProBullet("Unlimited simultaneous quote campaigns & quiet hours")
                ProBullet("Smart Google Calendar & Health Connect adaptive triggers")
                ProBullet("Studio export without watermark + Story/Carousel aspect ratios")
            }

            // Monthly / Annual / Lifetime Plan Options
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                offerState.plans.forEach { option ->
                    PlanOfferCard(
                        option = option,
                        selected = selectedPlan == option.tier,
                        onClick = { selectedPlan = option.tier },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("plan_${option.tier.name.lowercase()}_card")
                    )
                }
            }

            Button(
                onClick = { onSelectPlan(selectedPlan) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_upgrade_pro_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                val chosenOption = offerState.plans.firstOrNull { it.tier == selectedPlan }
                Text(
                    text = "Unlock ${chosenOption?.title ?: selectedPlan.label} — ${chosenOption?.offerPriceLabel ?: ""}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Transparent Cost Breakdown
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCostBreakdown = !showCostBreakdown }
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Transparent Pricing Breakdown",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Icon(
                            imageVector = if (showCostBreakdown) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle breakdown"
                        )
                    }
                    if (showCostBreakdown) {
                        offerState.costBreakdown.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        item.detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    item.share,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            TextButton(
                onClick = {
                    onDismiss()
                    onOpenAiKeys()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Have your own Gemini, ChatGPT, Claude, or DeepSeek key? Use it free →")
            }
        }
    }
}

@Composable
private fun ProBullet(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PlanOfferCard(
    option: PlanOfferOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = option.badge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = option.title,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = option.subtext,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            if (option.isDiscounted) {
                Text(
                    text = option.regularPriceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = TextDecoration.LineThrough
                )
            }
            Text(
                text = option.offerPriceLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
