package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.integrations.CardShareRenderer
import com.example.domain.model.CardAspectRatio
import com.example.domain.model.CardFontPairing
import com.example.domain.model.CardTemplateStyle
import com.example.domain.model.MotivationMode
import com.example.domain.model.QuoteItem
import com.example.ui.components.QuoteCardVisual

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioCardSheet(
    quote: QuoteItem,
    isPro: Boolean,
    onDismiss: () -> Unit,
    onPublishToCommunity: (QuoteItem, CardTemplateStyle) -> Unit,
    onOpenPaywall: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTemplate by remember(quote.id) {
        mutableStateOf(
            if (quote.mode == MotivationMode.HERO) CardTemplateStyle.MINIMAL_LIGHT
            else CardTemplateStyle.MINIMAL_DARK
        )
    }
    var selectedRatio by remember { mutableStateOf(CardAspectRatio.SQUARE) }
    var selectedFont by remember { mutableStateOf(CardFontPairing.EDITORIAL_SERIF) }
    var hideWatermark by remember(isPro) { mutableStateOf(isPro) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Card Studio",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = if (isPro) "Studio Pro unlocked • High-res export" else "Customize & share your quote card",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            QuoteCardVisual(
                quote = quote,
                template = selectedTemplate,
                aspectRatio = selectedRatio,
                fontPairing = selectedFont,
                showWatermark = !hideWatermark,
                modifier = Modifier
                    .fillMaxWidth(if (selectedRatio == CardAspectRatio.STORY) 0.65f else 0.88f)
                    .align(Alignment.CenterHorizontally)
            )

            // Template Picker
            Text("Template", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CardTemplateStyle.entries.forEach { tpl ->
                    FilterChip(
                        selected = selectedTemplate == tpl,
                        onClick = {
                            if (tpl.proRequired && !isPro) {
                                onOpenPaywall("Unlock studio templates (${tpl.label}) with Duality Pro.")
                            } else {
                                selectedTemplate = tpl
                            }
                        },
                        label = { Text(tpl.label) },
                        leadingIcon = if (tpl.proRequired && !isPro) {
                            { Icon(Icons.Rounded.Lock, contentDescription = "Pro", modifier = Modifier.size(14.dp)) }
                        } else null
                    )
                }
            }

            // Aspect Ratio Picker
            Text("Aspect Ratio", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CardAspectRatio.entries.forEach { ratio ->
                    FilterChip(
                        selected = selectedRatio == ratio,
                        onClick = {
                            if (ratio.proRequired && !isPro) {
                                onOpenPaywall("Export 4:5 Carousel and 9:16 Story/Reel formats with Duality Pro.")
                            } else {
                                selectedRatio = ratio
                            }
                        },
                        label = { Text(ratio.label) },
                        leadingIcon = if (ratio.proRequired && !isPro) {
                            { Icon(Icons.Rounded.Lock, contentDescription = "Pro", modifier = Modifier.size(14.dp)) }
                        } else null
                    )
                }
            }

            // Font Pairing Picker
            Text("Typography", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CardFontPairing.entries.forEach { font ->
                    FilterChip(
                        selected = selectedFont == font,
                        onClick = {
                            if (font.proRequired && !isPro) {
                                onOpenPaywall("Unlock extra typography pairings (${font.label}) with Duality Pro.")
                            } else {
                                selectedFont = font
                            }
                        },
                        label = { Text(font.label) },
                        leadingIcon = if (font.proRequired && !isPro) {
                            { Icon(Icons.Rounded.Lock, contentDescription = "Pro", modifier = Modifier.size(14.dp)) }
                        } else null
                    )
                }
            }

            // Watermark Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Remove Duality Watermark", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (isPro) "Clean export without watermark" else "Pro feature",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = hideWatermark,
                    onCheckedChange = { checked ->
                        if (checked && !isPro) {
                            onOpenPaywall("Remove the Duality watermark with Pro.")
                        } else {
                            hideWatermark = checked
                        }
                    },
                    modifier = Modifier.testTag("studio_watermark_switch")
                )
            }

            // Actions
            Button(
                onClick = {
                    CardShareRenderer.renderAndShareCard(
                        context = context,
                        quote = quote,
                        template = selectedTemplate,
                        aspectRatio = selectedRatio,
                        fontPairing = selectedFont,
                        showWatermark = !hideWatermark
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("studio_share_image_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share Image Card")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onPublishToCommunity(quote, selectedTemplate)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("studio_post_community_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Community")
                }

                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString("\"${quote.text}\" — ${quote.author}"))
                        onNotify("Quote copied to clipboard")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("studio_copy_text_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy")
                }
            }
        }
    }
}
