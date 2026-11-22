package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomPersonaEntity
import com.example.data.local.ProviderKeySummary
import com.example.domain.model.AiProvider
import com.example.domain.model.MotivationMode
import com.example.domain.model.PersonaDraft
import com.example.domain.model.QuoteCategory
import com.example.ui.KeyValidationState
import com.example.ui.PersonaDraftState
import com.example.ui.theme.HeroNightGold
import com.example.ui.theme.VillainCrimson

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiProviderKeysSheet(
    isPro: Boolean,
    selectedProvider: AiProvider,
    providerSummaries: List<ProviderKeySummary>,
    keyValidationState: KeyValidationState,
    onSelectProvider: (AiProvider) -> Unit,
    onValidateAndSaveKey: (AiProvider, String) -> Unit,
    onRemoveKey: (AiProvider) -> Unit,
    onOpenPaywall: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editingProvider by remember { mutableStateOf<AiProvider?>(null) }
    var draftKey by remember { mutableStateOf("") }

    LaunchedEffect(keyValidationState) {
        if (keyValidationState is KeyValidationState.Validated) {
            editingProvider = null
            draftKey = ""
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("AI Engine & BYOK Keys", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Use Duality Pro AI or bring your own Gemini, ChatGPT, Claude, or DeepSeek key.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Included Pro AI Option
            val proActive = isPro && selectedProvider == AiProvider.INCLUDED_PRO
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (proActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (proActive) 1.5.dp else 1.dp,
                        color = if (proActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable {
                        if (isPro) onSelectProvider(AiProvider.INCLUDED_PRO)
                        else onOpenPaywall("Duality Pro includes Gemini Flash-Lite AI with zero API key setup.")
                    }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = AiProvider.INCLUDED_PRO.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isPro) "Active pool included with your Pro plan"
                            else "Included for Pro subscribers — or enter your own API key free below",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!isPro) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Pro", modifier = Modifier.size(18.dp))
                    } else if (proActive) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // BYOK Provider Cards
            providerSummaries.forEach { summary ->
                val provider = summary.provider
                val isSelected = selectedProvider == provider && summary.hasValidKey
                val isEditing = editingProvider == provider
                val isValidating = keyValidationState is KeyValidationState.Validating && keyValidationState.provider == provider
                val errorMsg = (keyValidationState as? KeyValidationState.Failed)?.takeIf { it.provider == provider }?.message

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(16.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(provider.displayName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (summary.hasValidKey) "Verified • ${summary.maskedKey}" else provider.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (summary.hasValidKey) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (summary.hasValidKey) {
                                    if (!isSelected) {
                                        TextButton(onClick = { onSelectProvider(provider) }) {
                                            Text("Use")
                                        }
                                    } else {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Active",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                    }
                                    IconButton(onClick = { onRemoveKey(provider) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove API key")
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        editingProvider = if (isEditing) null else provider
                                        draftKey = ""
                                    },
                                    modifier = Modifier.testTag("edit_key_${provider.name.lowercase()}")
                                ) {
                                    Text(if (isEditing) "Close" else if (summary.hasValidKey) "Replace" else "Add Key")
                                }
                            }
                        }

                        if (isEditing) {
                            OutlinedTextField(
                                value = draftKey,
                                onValueChange = { draftKey = it },
                                label = { Text("${provider.displayName} Key (${provider.keyHint})") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("api_key_input_${provider.name.lowercase()}")
                            )

                            if (errorMsg != null) {
                                Text(
                                    text = errorMsg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Button(
                                onClick = { onValidateAndSaveKey(provider, draftKey) },
                                enabled = draftKey.isNotBlank() && !isValidating,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verify_key_${provider.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (isValidating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Validating Key...")
                                } else {
                                    Text("Verify & Save Encrypted")
                                }
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "API keys are encrypted with Android KeyStore AES-256-GCM on your device and never uploaded to cloud storage.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonaBuilderSheet(
    existingPersona: CustomPersonaEntity?,
    initialMode: MotivationMode,
    hasAiAccess: Boolean,
    draftState: PersonaDraftState,
    onAutogenerate: (String, MotivationMode) -> Unit,
    onSavePersona: (PersonaDraft, String?) -> Unit,
    onResetDraftState: () -> Unit,
    onOpenAiKeys: () -> Unit,
    onOpenPaywall: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existingPersona?.id) { mutableStateOf(existingPersona?.title ?: "") }
    var mode by remember(existingPersona?.id) {
        mutableStateOf(
            existingPersona?.let { p ->
                MotivationMode.entries.firstOrNull { it.name == p.mode } ?: initialMode
            } ?: initialMode
        )
    }
    var overviewOpen by remember(existingPersona?.id) { mutableStateOf(existingPersona != null) }
    var toneDescription by remember(existingPersona?.id) { mutableStateOf(existingPersona?.toneDescription ?: "") }
    var systemDirective by remember(existingPersona?.id) { mutableStateOf(existingPersona?.systemDirective ?: "") }
    var signatureStyle by remember(existingPersona?.id) { mutableStateOf(existingPersona?.signatureStyle ?: "") }
    var sampleQuote by remember(existingPersona?.id) { mutableStateOf(existingPersona?.sampleQuote ?: "") }
    var defaultCategory by remember(existingPersona?.id) {
        mutableStateOf(
            existingPersona?.let { QuoteCategory.fromRaw(it.defaultCategory) } ?: QuoteCategory.FOCUS
        )
    }
    var intensity by remember(existingPersona?.id) { mutableFloatStateOf(existingPersona?.intensity ?: 0.72f) }
    var aiGenerated by remember(existingPersona?.id) { mutableStateOf(existingPersona?.aiGenerated ?: false) }

    LaunchedEffect(draftState) {
        if (draftState is PersonaDraftState.Ready) {
            val d = draftState.draft
            title = d.title
            mode = d.mode
            toneDescription = d.toneDescription
            systemDirective = d.systemDirective
            signatureStyle = d.signatureStyle
            sampleQuote = d.sampleQuote
            defaultCategory = d.defaultCategory
            intensity = d.intensity
            aiGenerated = d.aiGenerated
            overviewOpen = true
            onResetDraftState()
        }
    }

    val accent = if (mode == MotivationMode.HERO) HeroNightGold else VillainCrimson

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existingPersona != null) "Edit Persona" else "Custom Persona Builder",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Give your persona a title and Hero/Villain side, then let AI draft an editable overview or craft every trait yourself.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 60) title = it },
                label = { Text("Persona Title (e.g., Spartan Architect)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("persona_title_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MotivationMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { mode = m },
                        label = { Text("${m.label} Side") },
                        modifier = Modifier.testTag("persona_side_${m.name.lowercase()}")
                    )
                }
            }

            if (!overviewOpen) {
                if (draftState is PersonaDraftState.Generating) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Drafting overview for \"$title\"...")
                    }
                }

                if (draftState is PersonaDraftState.Error) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = draftState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (hasAiAccess) {
                    Button(
                        onClick = { onAutogenerate(title, mode) },
                        enabled = title.isNotBlank() && draftState !is PersonaDraftState.Generating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("persona_autogenerate_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Autogenerate Overview with AI")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "AI Autogenerate Locked",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Requires a valid Gemini / ChatGPT / Claude / DeepSeek API key or Duality Pro.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onOpenAiKeys, modifier = Modifier.weight(1f)) {
                                    Text("Add API Key")
                                }
                                Button(
                                    onClick = { onOpenPaywall("Unlock included Duality Pro AI to autogenerate custom personas.") },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Go Pro")
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        aiGenerated = false
                        overviewOpen = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("persona_fill_manual_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Fill Manually from Start")
                }
            } else {
                // Editable Overview
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (aiGenerated) "AI Overview Ready — Edit as needed" else "Manual Persona Overview",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent
                        )
                        if (hasAiAccess) {
                            TextButton(
                                onClick = { onAutogenerate(title, mode) },
                                enabled = title.isNotBlank() && draftState !is PersonaDraftState.Generating
                            ) {
                                Text("Regenerate")
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = toneDescription,
                    onValueChange = { if (it.length <= 400) toneDescription = it },
                    label = { Text("Tone & Mindset Overview") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = systemDirective,
                    onValueChange = { if (it.length <= 600) systemDirective = it },
                    label = { Text("Voice Directive (How quotes should sound)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = signatureStyle,
                    onValueChange = { if (it.length <= 160) signatureStyle = it },
                    label = { Text("Signature Style Tags") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = sampleQuote,
                    onValueChange = { if (it.length <= 400) sampleQuote = it },
                    label = { Text("Sample Signature Quote") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Default Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        QuoteCategory.FOCUS,
                        QuoteCategory.MINDFULNESS,
                        QuoteCategory.PRODUCTIVITY,
                        QuoteCategory.RESILIENCE
                    ).forEach { cat ->
                        FilterChip(
                            selected = defaultCategory == cat,
                            onClick = { defaultCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }

                Text(
                    text = "Voice Intensity: ${(intensity * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = intensity,
                    onValueChange = { intensity = it },
                    valueRange = 0.25f..1.0f
                )

                Button(
                    onClick = {
                        onSavePersona(
                            PersonaDraft(
                                title = title.trim().ifBlank { "Custom Persona" },
                                mode = mode,
                                toneDescription = toneDescription.trim(),
                                systemDirective = systemDirective.trim(),
                                signatureStyle = signatureStyle.trim(),
                                sampleQuote = sampleQuote.trim(),
                                defaultCategory = defaultCategory,
                                intensity = intensity,
                                aiGenerated = aiGenerated
                            ),
                            existingPersona?.id
                        )
                        onDismiss()
                    },
                    enabled = title.isNotBlank() && toneDescription.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_custom_persona_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save & Activate Persona", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
