package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MotivationMode(val label: String) {
    HERO("Hero"),
    VILLAIN("Villain")
}

enum class QuoteMedium(val label: String) {
    ALL("All Sources"),
    BOOK("Books"),
    MOVIE("Movies"),
    TV_SHOW("TV Shows"),
    SONG("Songs"),
    PHILOSOPHY("Philosophy"),
    ORIGINAL("Personal");

    companion object {
        fun fromRaw(raw: String?): QuoteMedium =
            entries.firstOrNull { it.name == raw || it.label.equals(raw, ignoreCase = true) } ?: PHILOSOPHY
    }
}

enum class CommunitySortOrder(val label: String) {
    NEWEST("Recent"),
    POPULAR("Most Popular")
}

enum class AiProvider(
    val displayName: String,
    val subtitle: String,
    val keyHint: String,
    val requiresUserKey: Boolean
) {
    INCLUDED_PRO(
        displayName = "Duality Pro AI",
        subtitle = "Included Gemini Flash-Lite (Zero Setup)",
        keyHint = "",
        requiresUserKey = false
    ),
    GEMINI(
        displayName = "Gemini API",
        subtitle = "Google AI Studio Key",
        keyHint = "AIza...",
        requiresUserKey = true
    ),
    OPENAI(
        displayName = "ChatGPT (OpenAI)",
        subtitle = "OpenAI gpt-4o-mini Key",
        keyHint = "sk-...",
        requiresUserKey = true
    ),
    CLAUDE(
        displayName = "Claude (Anthropic)",
        subtitle = "Anthropic claude-3-5-haiku Key",
        keyHint = "sk-ant-...",
        requiresUserKey = true
    ),
    DEEPSEEK(
        displayName = "DeepSeek",
        subtitle = "DeepSeek Chat API Key",
        keyHint = "sk-...",
        requiresUserKey = true
    );

    companion object {
        fun fromRaw(raw: String?): AiProvider =
            entries.firstOrNull { it.name == raw } ?: INCLUDED_PRO
    }
}

enum class PersonaArchetype(
    val mode: MotivationMode,
    val title: String,
    val description: String,
    val proRequired: Boolean
) {
    STOIC_COMMANDER(
        mode = MotivationMode.HERO,
        title = "Stoic Commander",
        description = "Measured duty, calm authority, clarity under pressure.",
        proRequired = false
    ),
    RELENTLESS_MENTOR(
        mode = MotivationMode.HERO,
        title = "Relentless Mentor",
        description = "Warm accountability that refuses to let you settle.",
        proRequired = true
    ),
    QUIET_PHILOSOPHER(
        mode = MotivationMode.HERO,
        title = "Quiet Philosopher",
        description = "Grounded stillness, presence, and long-horizon patience.",
        proRequired = true
    ),
    COLD_PRAGMATIST(
        mode = MotivationMode.VILLAIN,
        title = "Cold Pragmatist",
        description = "Zero excuses. Pure leverage, execution, and results.",
        proRequired = false
    ),
    RUTHLESS_RIVAL(
        mode = MotivationMode.VILLAIN,
        title = "Ruthless Rival",
        description = "Sharp competitive edge designed to outwork the room.",
        proRequired = true
    ),
    DARK_ANTI_HERO(
        mode = MotivationMode.VILLAIN,
        title = "Dark Anti-Hero",
        description = "Defiant focus built in solitude when nobody is clapping.",
        proRequired = true
    );

    companion object {
        fun fromRaw(raw: String?): PersonaArchetype? =
            entries.firstOrNull { it.name == raw }

        fun defaultForMode(mode: MotivationMode): PersonaArchetype =
            if (mode == MotivationMode.HERO) STOIC_COMMANDER else COLD_PRAGMATIST
    }
}

enum class QuoteCategory(val label: String, val proPack: Boolean) {
    ALL("All", false),
    FOCUS("Focus", false),
    MINDFULNESS("Mindfulness", false),
    PRODUCTIVITY("Productivity", false),
    RESILIENCE("Resilience", false),
    MIDNIGHT_DISCIPLINE("Midnight Discipline", true),
    IRON_STOICISM("Iron Stoicism", true);

    companion object {
        fun fromRaw(raw: String?): QuoteCategory =
            entries.firstOrNull { it.name == raw || it.label.equals(raw, ignoreCase = true) } ?: FOCUS
    }
}

enum class CardTemplateStyle(val label: String, val proRequired: Boolean) {
    MINIMAL_DARK("Minimal Obsidian", false),
    MINIMAL_LIGHT("Minimal Alabaster", false),
    HERO_MARBLE("Champagne Marble", true),
    VILLAIN_OBSIDIAN("Crimson Rim", true),
    BRUTALIST_MONO("Brutalist Mono", true),
    GEOMETRIC_SPLIT("Editorial Split", true);

    companion object {
        fun fromRaw(raw: String?): CardTemplateStyle =
            entries.firstOrNull { it.name == raw } ?: MINIMAL_DARK
    }
}

enum class CardAspectRatio(val label: String, val ratio: Float, val proRequired: Boolean) {
    SQUARE("1:1 Square", 1f, false),
    PORTRAIT("4:5 Carousel", 4f / 5f, true),
    STORY("9:16 Story", 9f / 16f, true)
}

enum class CardFontPairing(val label: String, val proRequired: Boolean) {
    EDITORIAL_SERIF("Playfair Serif", false),
    LUXURY_GARAMOND("Cormorant Luxury", true),
    SHARP_GROTESK("Space Grotesk", true),
    MONOSPACE_TYPE("JetBrains Mono", true)
}

enum class PlanTier(val label: String) {
    FREE("Free"),
    MONTHLY("Monthly Pro"),
    ANNUAL("Annual Pro"),
    LIFETIME("Lifetime Pass");

    companion object {
        fun fromRaw(raw: String?): PlanTier =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

data class QuoteItem(
    val id: String,
    val text: String,
    val author: String,
    val category: QuoteCategory,
    val mode: MotivationMode,
    val medium: QuoteMedium = QuoteMedium.PHILOSOPHY,
    val sourceTitle: String = "",
    val archetypeId: String = PersonaArchetype.defaultForMode(mode).name,
    val customCreated: Boolean = false,
    val customRewritten: Boolean = false,
    val aiGenerated: Boolean = false,
    val personaTitle: String = "",
    val personaDescription: String = "",
    val personaStyle: String = ""
)

data class ActivePersonaSummary(
    val id: String,
    val title: String,
    val description: String,
    val systemDirective: String,
    val signatureStyle: String,
    val mode: MotivationMode,
    val isCustom: Boolean,
    val intensity: Float
)

data class PersonaDraft(
    val title: String,
    val mode: MotivationMode,
    val toneDescription: String,
    val systemDirective: String,
    val signatureStyle: String,
    val sampleQuote: String,
    val defaultCategory: QuoteCategory,
    val intensity: Float,
    val aiGenerated: Boolean
)

// --- Firestore Models (Strictly aligned with firestore.rules & firebase-blueprint.json) ---

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Seeker",
    val photoUrl: String? = null,
    val activeMode: String = MotivationMode.HERO.name,
    val archetype: String = PersonaArchetype.STOIC_COMMANDER.name,
    val lastHeroPersonaId: String = PersonaArchetype.STOIC_COMMANDER.name,
    val lastVillainPersonaId: String = PersonaArchetype.COLD_PRAGMATIST.name,
    val intensity: Double = 0.65,
    val proUnlocked: Boolean = false,
    val planTier: String = PlanTier.FREE.name,
    val autoMoodSwitch: Boolean = false,
    val quietHoursStart: Long = 22L,
    val quietHoursEnd: Long = 7L,
    val streakDays: Long = 0L,
    val checkInsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomPersonaDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mode: String = MotivationMode.HERO.name,
    val toneDescription: String = "",
    val systemDirective: String = "",
    val signatureStyle: String = "",
    val sampleQuote: String = "",
    val defaultCategory: String = QuoteCategory.FOCUS.label,
    val intensity: Double = 0.7,
    val aiGenerated: Boolean = false,
    val clonedFromPostId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteQuoteDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val quoteText: String = "",
    val author: String = "",
    val category: String = QuoteCategory.FOCUS.label,
    val mode: String = MotivationMode.HERO.name,
    val archetype: String = PersonaArchetype.STOIC_COMMANDER.name,
    val customRewritten: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomQuoteDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val quoteText: String = "",
    val author: String = "",
    val category: String = QuoteCategory.FOCUS.label,
    val mode: String = MotivationMode.HERO.name,
    val archetype: String = PersonaArchetype.STOIC_COMMANDER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CampaignDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val quoteId: String = "",
    val quoteText: String = "",
    val author: String = "",
    val mode: String = MotivationMode.HERO.name,
    val durationDays: Long = 14L,
    val intervalHours: Long = 6L,
    val weekdaysOnly: Boolean = false,
    val smartCalendarTrigger: Boolean = false,
    val smartHealthTrigger: Boolean = false,
    val active: Boolean = true,
    val completedCheckIns: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPostDoc(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorBadge: String = "",
    val quoteText: String = "",
    val quoteAuthor: String = "",
    val category: String = QuoteCategory.FOCUS.label,
    val medium: String = QuoteMedium.PHILOSOPHY.name,
    val mode: String = MotivationMode.HERO.name,
    val templateStyle: String = CardTemplateStyle.MINIMAL_DARK.name,
    val aiGenerated: Boolean = false,
    val personaTitle: String = "",
    val personaDescription: String = "",
    val personaStyle: String = "",
    val visibility: String = "PUBLIC",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostCommentDoc(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postVisibility: String = "PUBLIC",
    val authorId: String = "",
    val authorName: String = "",
    val body: String = "",
    val mode: String = MotivationMode.HERO.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CalendarBlock(
    val id: Long,
    val title: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val highStakes: Boolean
)

data class HealthSnapshot(
    val sdkStatusLabel: String,
    val sdkAvailable: Boolean,
    val permissionsGranted: Boolean,
    val sleepHoursLastNight: Double?,
    val stepsToday: Long?,
    val recommendedMode: MotivationMode,
    val adaptiveReason: String
)

data class AiRewriteResult(
    val rewrittenText: String,
    val voiceNotes: String,
    val mode: MotivationMode,
    val personaTitle: String,
    val personaDescription: String,
    val personaStyle: String,
    val providerUsed: AiProvider
)
