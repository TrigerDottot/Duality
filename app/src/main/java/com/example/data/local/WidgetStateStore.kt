package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.MotivationMode
import com.example.domain.model.PersonaArchetype
import com.example.domain.model.QuoteCategory
import com.example.domain.model.QuoteItem
import com.example.domain.model.QuoteMedium
import com.example.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dualityDataStore by preferencesDataStore(name = "duality_prefs")

data class WidgetSnapshotState(
    val quoteId: String,
    val quoteText: String,
    val author: String,
    val category: String,
    val mode: MotivationMode,
    val isFavorited: Boolean,
    val campaignText: String,
    val campaignProgress: String,
    val campaignIndex: Int,
    val proUnlocked: Boolean
)

data class PaywallTrackingData(
    val dismissCount: Int,
    val proGateHitCount: Int,
    val offerDeadlineMillis: Long?
)

class WidgetStateStore(private val context: Context) {
    private object Keys {
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val WIDGET_INDEX = intPreferencesKey("widget_quote_index")
        val WIDGET_QUOTE_ID = stringPreferencesKey("widget_quote_id")
        val WIDGET_QUOTE_TEXT = stringPreferencesKey("widget_quote_text")
        val WIDGET_AUTHOR = stringPreferencesKey("widget_author")
        val WIDGET_CATEGORY = stringPreferencesKey("widget_category")
        val WIDGET_MODE = stringPreferencesKey("widget_mode")
        val WIDGET_FAVORITED = booleanPreferencesKey("widget_favorited")
        val CAMPAIGN_TEXT = stringPreferencesKey("widget_campaign_text")
        val CAMPAIGN_PROGRESS = stringPreferencesKey("widget_campaign_progress")
        val CAMPAIGN_INDEX = intPreferencesKey("widget_campaign_index")
        val PRO_UNLOCKED = booleanPreferencesKey("pro_unlocked")

        // Remembered per-side personas
        val LAST_HERO_PERSONA_ID = stringPreferencesKey("last_hero_persona_id")
        val LAST_VILLAIN_PERSONA_ID = stringPreferencesKey("last_villain_persona_id")

        // Paywall sales & hesitation tracking
        val PAYWALL_DISMISS_COUNT = intPreferencesKey("paywall_dismiss_count")
        val PRO_GATE_HIT_COUNT = intPreferencesKey("pro_gate_hit_count")
        val OFFER_DEADLINE_MILLIS = longPreferencesKey("offer_deadline_millis")
    }

    val themePreference: Flow<ThemePreference> = context.dualityDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_PREFERENCE]
        ThemePreference.entries.firstOrNull { it.name == raw } ?: ThemePreference.SYSTEM
    }

    val paywallTrackingFlow: Flow<PaywallTrackingData> = context.dualityDataStore.data.map { prefs ->
        PaywallTrackingData(
            dismissCount = prefs[Keys.PAYWALL_DISMISS_COUNT] ?: 0,
            proGateHitCount = prefs[Keys.PRO_GATE_HIT_COUNT] ?: 0,
            offerDeadlineMillis = prefs[Keys.OFFER_DEADLINE_MILLIS]
        )
    }

    suspend fun setThemePreference(pref: ThemePreference) {
        context.dualityDataStore.edit { it[Keys.THEME_PREFERENCE] = pref.name }
    }

    suspend fun setActiveUserId(uid: String?) {
        context.dualityDataStore.edit { prefs ->
            if (uid.isNullOrBlank()) prefs.remove(Keys.ACTIVE_USER_ID)
            else prefs[Keys.ACTIVE_USER_ID] = uid
        }
    }

    suspend fun getActiveUserId(): String? =
        context.dualityDataStore.data.first()[Keys.ACTIVE_USER_ID]

    suspend fun saveLastPersonaForMode(mode: MotivationMode, personaId: String) {
        context.dualityDataStore.edit { prefs ->
            if (mode == MotivationMode.HERO) prefs[Keys.LAST_HERO_PERSONA_ID] = personaId
            else prefs[Keys.LAST_VILLAIN_PERSONA_ID] = personaId
        }
    }

    suspend fun getLastPersonaForMode(mode: MotivationMode): String {
        val prefs = context.dualityDataStore.data.first()
        return if (mode == MotivationMode.HERO) {
            prefs[Keys.LAST_HERO_PERSONA_ID] ?: PersonaArchetype.STOIC_COMMANDER.name
        } else {
            prefs[Keys.LAST_VILLAIN_PERSONA_ID] ?: PersonaArchetype.COLD_PRAGMATIST.name
        }
    }

    suspend fun recordPaywallDismiss() {
        val now = System.currentTimeMillis()
        context.dualityDataStore.edit { prefs ->
            val next = (prefs[Keys.PAYWALL_DISMISS_COUNT] ?: 0) + 1
            prefs[Keys.PAYWALL_DISMISS_COUNT] = next
            val currentDeadline = prefs[Keys.OFFER_DEADLINE_MILLIS] ?: 0L
            if (next >= 2 && currentDeadline < now) {
                prefs[Keys.OFFER_DEADLINE_MILLIS] = now + 24L * 3_600_000L
            }
        }
    }

    suspend fun recordProGateHit() {
        val now = System.currentTimeMillis()
        context.dualityDataStore.edit { prefs ->
            val next = (prefs[Keys.PRO_GATE_HIT_COUNT] ?: 0) + 1
            prefs[Keys.PRO_GATE_HIT_COUNT] = next
            val currentDeadline = prefs[Keys.OFFER_DEADLINE_MILLIS] ?: 0L
            if (next >= 3 && currentDeadline < now) {
                prefs[Keys.OFFER_DEADLINE_MILLIS] = now + 24L * 3_600_000L
            }
        }
    }

    suspend fun updateWidgetQuote(
        quote: QuoteItem,
        isFavorited: Boolean,
        proUnlocked: Boolean
    ) {
        context.dualityDataStore.edit { prefs ->
            prefs[Keys.WIDGET_QUOTE_ID] = quote.id
            prefs[Keys.WIDGET_QUOTE_TEXT] = quote.text
            prefs[Keys.WIDGET_AUTHOR] = quote.author
            prefs[Keys.WIDGET_CATEGORY] = quote.category.label
            prefs[Keys.WIDGET_MODE] = quote.mode.name
            prefs[Keys.WIDGET_FAVORITED] = isFavorited
            prefs[Keys.PRO_UNLOCKED] = proUnlocked
        }
    }

    suspend fun updateCampaignWidget(
        campaignText: String,
        campaignProgress: String,
        proUnlocked: Boolean
    ) {
        context.dualityDataStore.edit { prefs ->
            prefs[Keys.CAMPAIGN_TEXT] = campaignText
            prefs[Keys.CAMPAIGN_PROGRESS] = campaignProgress
            prefs[Keys.PRO_UNLOCKED] = proUnlocked
        }
    }

    suspend fun cycleCampaignWidgetIndex(totalCount: Int): Int {
        if (totalCount <= 0) return 0
        var next = 0
        context.dualityDataStore.edit { prefs ->
            val cur = prefs[Keys.CAMPAIGN_INDEX] ?: 0
            next = (cur + 1) % totalCount
            prefs[Keys.CAMPAIGN_INDEX] = next
        }
        return next
    }

    /**
     * Cycles reliably through Room Quote table (seeding if needed) so the Next widget button
     * always advances to the next quote even if the app process was killed.
     */
    suspend fun cycleWidgetQuote(): WidgetSnapshotState {
        val db = DualityDatabase.getInstance(context)
        val quoteDao = db.quoteDao()
        var pool = quoteDao.getAllQuotesOnce()
        if (pool.isEmpty()) {
            val seed = CuratedQuoteCatalog.toRoomEntities()
            quoteDao.upsertAll(seed)
            pool = seed
        }

        val prefs = context.dualityDataStore.data.first()
        val currentId = prefs[Keys.WIDGET_QUOTE_ID]
        val currentPos = pool.indexOfFirst { it.id == currentId }
        val nextIdx = if (currentPos >= 0) {
            (currentPos + 1) % pool.size
        } else {
            ((prefs[Keys.WIDGET_INDEX] ?: -1) + 1) % pool.size
        }
        val nextQuote = pool[nextIdx]
        val uid = prefs[Keys.ACTIVE_USER_ID] ?: LOCAL_GUEST_UID
        val isFav = db.favoriteQuoteDao().isFavorited(uid, nextQuote.id)

        context.dualityDataStore.edit { editable ->
            editable[Keys.WIDGET_INDEX] = nextIdx
            editable[Keys.WIDGET_QUOTE_ID] = nextQuote.id
            editable[Keys.WIDGET_QUOTE_TEXT] = nextQuote.text
            editable[Keys.WIDGET_AUTHOR] = nextQuote.author
            editable[Keys.WIDGET_CATEGORY] = nextQuote.category
            editable[Keys.WIDGET_MODE] = if (nextQuote.isHero) MotivationMode.HERO.name else MotivationMode.VILLAIN.name
            editable[Keys.WIDGET_FAVORITED] = isFav
        }
        return readWidgetSnapshot()
    }

    /**
     * Toggles the widget's saved state reliably in Room (Save <-> Undo Save) and updates DataStore
     * so repeated taps on Save/Saved toggle cleanly every time.
     */
    suspend fun toggleWidgetFavorite(): WidgetSnapshotState {
        val snapshot = readWidgetSnapshot()
        val db = DualityDatabase.getInstance(context)
        val favDao = db.favoriteQuoteDao()
        val uid = getActiveUserId()?.takeIf { it.isNotBlank() } ?: LOCAL_GUEST_UID
        val currentlyInRoom = favDao.isFavorited(uid, snapshot.quoteId) || snapshot.isFavorited

        if (currentlyInRoom) {
            favDao.deleteById(uid, snapshot.quoteId)
            favDao.deleteById(LOCAL_GUEST_UID, snapshot.quoteId)
            setWidgetFavorited(false)
        } else {
            val archetype = if (snapshot.mode == MotivationMode.HERO) {
                PersonaArchetype.STOIC_COMMANDER.name
            } else {
                PersonaArchetype.COLD_PRAGMATIST.name
            }
            favDao.upsert(
                FavoriteQuoteEntity(
                    id = snapshot.quoteId,
                    userId = uid,
                    text = snapshot.quoteText,
                    author = snapshot.author,
                    category = snapshot.category,
                    mode = snapshot.mode.name,
                    archetype = archetype
                )
            )
            setWidgetFavorited(true)
        }
        return readWidgetSnapshot()
    }

    suspend fun setWidgetFavorited(favorited: Boolean) {
        context.dualityDataStore.edit { it[Keys.WIDGET_FAVORITED] = favorited }
    }

    suspend fun readWidgetSnapshot(): WidgetSnapshotState {
        val prefs = context.dualityDataStore.data.first()
        val fallback = CuratedQuoteCatalog.quotes.first()
        val quoteId = prefs[Keys.WIDGET_QUOTE_ID] ?: fallback.id
        val uid = prefs[Keys.ACTIVE_USER_ID]?.takeIf { it.isNotBlank() } ?: LOCAL_GUEST_UID
        val favDao = DualityDatabase.getInstance(context).favoriteQuoteDao()
        val isFavInDb = favDao.isFavorited(uid, quoteId)
        val storedFav = prefs[Keys.WIDGET_FAVORITED] ?: isFavInDb

        val mode = MotivationMode.entries.firstOrNull {
            it.name == prefs[Keys.WIDGET_MODE]
        } ?: fallback.mode

        return WidgetSnapshotState(
            quoteId = quoteId,
            quoteText = prefs[Keys.WIDGET_QUOTE_TEXT] ?: fallback.text,
            author = prefs[Keys.WIDGET_AUTHOR] ?: fallback.author,
            category = prefs[Keys.WIDGET_CATEGORY] ?: fallback.category.label,
            mode = mode,
            isFavorited = storedFav,
            campaignText = prefs[Keys.CAMPAIGN_TEXT] ?: "Start a 14-day quote campaign in Duality.",
            campaignProgress = prefs[Keys.CAMPAIGN_PROGRESS] ?: "No active loop",
            campaignIndex = prefs[Keys.CAMPAIGN_INDEX] ?: 0,
            proUnlocked = prefs[Keys.PRO_UNLOCKED] ?: false
        )
    }

    companion object {
        const val LOCAL_GUEST_UID = "local_guest"
    }
}
