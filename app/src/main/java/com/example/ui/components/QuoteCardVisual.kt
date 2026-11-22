package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.CardAspectRatio
import com.example.domain.model.CardFontPairing
import com.example.domain.model.CardTemplateStyle
import com.example.domain.model.MotivationMode
import com.example.domain.model.QuoteItem
import com.example.ui.theme.CormorantGaramondFont
import com.example.ui.theme.HeroChampagneGold
import com.example.ui.theme.HeroNightGold
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.PlayfairDisplayFont
import com.example.ui.theme.PlusJakartaSansFont
import com.example.ui.theme.SpaceGroteskFont
import com.example.ui.theme.VillainCrimson

@Composable
fun HeroVillainToggle(
    activeMode: MotivationMode,
    onSelectMode: (MotivationMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "toggle_bg"
    )
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MotivationMode.entries.forEach { mode ->
            val selected = mode == activeMode
            val pillColor by animateColorAsState(
                targetValue = when {
                    selected && mode == MotivationMode.HERO -> HeroNightGold
                    selected && mode == MotivationMode.VILLAIN -> VillainCrimson
                    else -> Color.Transparent
                },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "pill_${mode.name}"
            )
            val contentColor = when {
                selected && mode == MotivationMode.HERO -> Color(0xFF14161A)
                selected && mode == MotivationMode.VILLAIN -> Color.White
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(pillColor)
                    .clickable { onSelectMode(mode) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("mode_toggle_${mode.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (mode == MotivationMode.HERO) {
                        Icons.Rounded.Shield
                    } else {
                        Icons.Rounded.LocalFireDepartment
                    },
                    contentDescription = mode.label,
                    tint = contentColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun QuoteCardVisual(
    quote: QuoteItem,
    template: CardTemplateStyle,
    aspectRatio: CardAspectRatio,
    fontPairing: CardFontPairing,
    showWatermark: Boolean,
    modifier: Modifier = Modifier
) {
    val isLight = template == CardTemplateStyle.MINIMAL_LIGHT || template == CardTemplateStyle.HERO_MARBLE
    val textColor = if (isLight) Color(0xFF14161A) else Color(0xFFF5F2EB)
    val mutedColor = if (isLight) Color(0xFF5A5E66) else Color(0xFF9BA3B4)
    val accentColor = when {
        quote.mode == MotivationMode.HERO && isLight -> HeroChampagneGold
        quote.mode == MotivationMode.HERO -> HeroNightGold
        else -> VillainCrimson
    }

    val quoteFont = when (fontPairing) {
        CardFontPairing.EDITORIAL_SERIF -> PlayfairDisplayFont
        CardFontPairing.LUXURY_GARAMOND -> CormorantGaramondFont
        CardFontPairing.SHARP_GROTESK -> SpaceGroteskFont
        CardFontPairing.MONOSPACE_TYPE -> JetBrainsMonoFont
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio.ratio)
            .clip(RoundedCornerShape(24.dp))
            .border(
                width = 1.dp,
                color = accentColor.copy(alpha = 0.25f),
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        when (template) {
            CardTemplateStyle.MINIMAL_DARK -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0D1017))
                )
            }
            CardTemplateStyle.MINIMAL_LIGHT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF6F3EC))
                )
            }
            CardTemplateStyle.HERO_MARBLE -> {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_card_bg),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x55F6F3EC))
                )
            }
            CardTemplateStyle.VILLAIN_OBSIDIAN -> {
                Image(
                    painter = painterResource(id = R.drawable.img_villain_card_bg),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x660A0C10))
                )
            }
            CardTemplateStyle.BRUTALIST_MONO -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF111318))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val lineColor = Color.White.copy(alpha = 0.08f)
                        drawLine(lineColor, Offset(24.dp.toPx(), 0f), Offset(24.dp.toPx(), size.height), 1.dp.toPx())
                        drawLine(lineColor, Offset(size.width - 24.dp.toPx(), 0f), Offset(size.width - 24.dp.toPx(), size.height), 1.dp.toPx())
                    }
                }
            }
            CardTemplateStyle.GEOMETRIC_SPLIT -> {
                val endColor = if (quote.mode == MotivationMode.HERO) Color(0xFF2B2212) else Color(0xFF310D13)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF12151C), endColor)
                            )
                        )
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${quote.mode.label.uppercase()} • ${quote.category.label.uppercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor
                )
                val badgeLabel = when {
                    quote.aiGenerated && quote.personaTitle.isNotBlank() -> "AI • ${quote.personaTitle.uppercase()}"
                    quote.customRewritten -> "AI VOICE"
                    quote.customCreated -> "VAULT"
                    quote.sourceTitle.isNotBlank() -> quote.medium.label.uppercase()
                    else -> ""
                }
                if (badgeLabel.isNotBlank()) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedColor
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = quote.text,
                    fontFamily = quoteFont,
                    fontSize = if (quote.text.length > 130) 21.sp else 25.sp,
                    lineHeight = if (quote.text.length > 130) 29.sp else 34.sp,
                    color = textColor
                )
                val attribution = if (quote.sourceTitle.isNotBlank() && quote.sourceTitle != quote.author) {
                    "— ${quote.author} · ${quote.sourceTitle}"
                } else {
                    "— ${quote.author}"
                }
                Text(
                    text = attribution,
                    fontFamily = PlusJakartaSansFont,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = mutedColor
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showWatermark) {
                    Text(
                        text = "DUALITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedColor.copy(alpha = 0.75f)
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                        .alpha(0.8f)
                )
            }
        }
    }
}
