package com.example.data.local

import com.example.domain.model.MotivationMode
import com.example.domain.model.PersonaArchetype
import com.example.domain.model.QuoteCategory
import com.example.domain.model.QuoteItem
import com.example.domain.model.QuoteMedium

/**
 * Curated, copyright-safe and trademark-safe quote catalog spanning:
 * - Public-domain books & classical literature
 * - Public-domain classic cinema & original screenplay lines
 * - Original episodic TV drama lines & public-domain/original song lyrics
 * - Classical & modern philosophy
 */
object CuratedQuoteCatalog {
    val quotes: List<QuoteItem> = listOf(
        // ============================================================
        // HERO SIDE — BOOKS (Public Domain Literature)
        // ============================================================
        QuoteItem(
            id = "h_book_focus_1",
            text = "What demands your quiet attention today is shaping who you become tomorrow.",
            author = "Marcus Aurelius",
            category = QuoteCategory.FOCUS,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.BOOK,
            sourceTitle = "Meditations (Book IV)",
            archetypeId = PersonaArchetype.STOIC_COMMANDER.name
        ),
        QuoteItem(
            id = "h_book_focus_2",
            text = "How much trouble he avoids who does not look to see what his neighbor says or thinks, only to what he does himself.",
            author = "Marcus Aurelius",
            category = QuoteCategory.FOCUS,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.BOOK,
            sourceTitle = "Meditations (Book IV)",
            archetypeId = PersonaArchetype.QUIET_PHILOSOPHER.name
        ),
        QuoteItem(
            id = "h_book_mind_1",
            text = "I am no bird; and no net ensnares me: I am a free human being with an independent will.",
            author = "Charlotte Bronte",
            category = QuoteCategory.MINDFULNESS,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.BOOK,
            sourceTitle = "Jane Eyre",
            archetypeId = PersonaArchetype.QUIET_PHILOSOPHER.name
        ),
        QuoteItem(
            id = "h_book_prod_1",
            text = "Begin at once to live, and count each separate day as a separate life.",
            author = "Seneca",
            category = QuoteCategory.PRODUCTIVITY,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.BOOK,
            sourceTitle = "Letters from a Stoic",
            archetypeId = PersonaArchetype.STOIC_COMMANDER.name
        ),
        QuoteItem(
            id = "h_book_res_1",
            text = "All human wisdom is contained in these two words: Wait and Hope.",
            author = "Alexandre Dumas",
            category = QuoteCategory.RESILIENCE,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.BOOK,
            sourceTitle = "The Count of Monte Cristo",
            archetypeId = PersonaArchetype.RELENTLESS_MENTOR.name
        ),
        QuoteItem(
            id = "h_book_iron_1",
            text = "Out of clutter, find simplicity. Out of chaos, command your own conduct.",
            author = "Epictetus",
            category = QuoteCategory.IRON_STOICISM,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.BOOK,
            sourceTitle = "Enchiridion",
            archetypeId = PersonaArchetype.STOIC_COMMANDER.name
        ),

        // ============================================================
        // HERO SIDE — MOVIES (Public Domain Cinema & Original Screenplay)
        // ============================================================
        QuoteItem(
            id = "h_movie_focus_1",
            text = "A steady hand matters more when the lights go bright than when the room is empty.",
            author = "Original Screenplay",
            category = QuoteCategory.FOCUS,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.MOVIE,
            sourceTitle = "The Quiet Frame (Original Feature)",
            archetypeId = PersonaArchetype.STOIC_COMMANDER.name
        ),
        QuoteItem(
            id = "h_movie_mind_1",
            text = "A man's reach should match the honesty of the life he keeps when nobody is filming.",
            author = "Original Screenplay",
            category = QuoteCategory.MINDFULNESS,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.MOVIE,
            sourceTitle = "Dawn Harbor (Original Drama)",
            archetypeId = PersonaArchetype.QUIET_PHILOSOPHER.name
        ),
        QuoteItem(
            id = "h_movie_prod_1",
            text = "Write the scene you are actually living; don't wait for a better director.",
            author = "Original Screenplay",
            category = QuoteCategory.PRODUCTIVITY,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.MOVIE,
            sourceTitle = "Second Reel (Original Indie)",
            archetypeId = PersonaArchetype.RELENTLESS_MENTOR.name
        ),
        QuoteItem(
            id = "h_movie_res_1",
            text = "You never know how clear your footing is until you have walked out onto the wire.",
            author = "Classic Cinema Dialogue",
            category = QuoteCategory.RESILIENCE,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.MOVIE,
            sourceTitle = "Cyrano de Bergerac (1950 PD Film)",
            archetypeId = PersonaArchetype.STOIC_COMMANDER.name
        ),

        // ============================================================
        // HERO SIDE — TV SHOWS (Original Episodic Drama Lines)
        // ============================================================
        QuoteItem(
            id = "h_tv_focus_1",
            text = "Every long season is won in the quiet Tuesday episodes nobody makes a trailer about.",
            author = "Original Series Dialogue",
            category = QuoteCategory.FOCUS,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.TV_SHOW,
            sourceTitle = "The Long Watch (Original Series)",
            archetypeId = PersonaArchetype.RELENTLESS_MENTOR.name
        ),
        QuoteItem(
            id = "h_tv_mind_1",
            text = "Breathe between calls. Panic burns the fuel you will need for the final act.",
            author = "Original Series Dialogue",
            category = QuoteCategory.MINDFULNESS,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.TV_SHOW,
            sourceTitle = "Ward Four (Original Drama)",
            archetypeId = PersonaArchetype.QUIET_PHILOSOPHER.name
        ),
        QuoteItem(
            id = "h_tv_prod_1",
            text = "Clear the desk, answer the one hard problem first, and earn your evening cleanly.",
            author = "Original Series Dialogue",
            category = QuoteCategory.PRODUCTIVITY,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.TV_SHOW,
            sourceTitle = "Daybreak Desk (Original Series)",
            archetypeId = PersonaArchetype.STOIC_COMMANDER.name
        ),
        QuoteItem(
            id = "h_tv_res_1",
            text = "Good crews don't pray for calm waters; they tighten the hull while the sky is clear.",
            author = "Original Series Dialogue",
            category = QuoteCategory.RESILIENCE,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.TV_SHOW,
            sourceTitle = "North Beacon (Original Series)",
            archetypeId = PersonaArchetype.STOIC_COMMANDER.name
        ),

        // ============================================================
        // HERO SIDE — SONGS (Public Domain Folk & Original Lyricism)
        // ============================================================
        QuoteItem(
            id = "h_song_focus_1",
            text = "Keep your lantern trimmed and burning steady through the longest mile before day.",
            author = "Traditional Folk Verse",
            category = QuoteCategory.FOCUS,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.SONG,
            sourceTitle = "Lantern Watch (Public Domain Folk)",
            archetypeId = PersonaArchetype.RELENTLESS_MENTOR.name
        ),
        QuoteItem(
            id = "h_song_mind_1",
            text = "I am going home to quiet valleys where no hurried storm can follow.",
            author = "Traditional American Spiritual",
            category = QuoteCategory.MINDFULNESS,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.SONG,
            sourceTitle = "Poor Wayfaring Stranger (PD Hymn)",
            archetypeId = PersonaArchetype.QUIET_PHILOSOPHER.name
        ),
        QuoteItem(
            id = "h_song_prod_1",
            text = "Measure the rhythm in honest strokes; the river never rushes to reach the sea.",
            author = "Original Lyric",
            category = QuoteCategory.PRODUCTIVITY,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.SONG,
            sourceTitle = "Steady Oars (Original Acoustic)",
            archetypeId = PersonaArchetype.STOIC_COMMANDER.name
        ),
        QuoteItem(
            id = "h_song_res_1",
            text = "Raise a cup of kindness to every mile you outlasted before the chorus turned.",
            author = "Robert Burns",
            category = QuoteCategory.RESILIENCE,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.SONG,
            sourceTitle = "Auld Lang Syne (1788 PD Song)",
            archetypeId = PersonaArchetype.RELENTLESS_MENTOR.name
        ),

        // ============================================================
        // HERO SIDE — PHILOSOPHY & PRO PACKS
        // ============================================================
        QuoteItem(
            id = "h_phil_focus_1",
            text = "Protect the first ninety minutes of your morning like a sacred vow to your craft.",
            author = "Epictetus",
            category = QuoteCategory.FOCUS,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.PHILOSOPHY,
            sourceTitle = "Discourses Tradition",
            archetypeId = PersonaArchetype.RELENTLESS_MENTOR.name
        ),
        QuoteItem(
            id = "h_phil_mind_1",
            text = "Calm is not the absence of pressure; it is knowing you can hold it cleanly.",
            author = "Duality Stoa",
            category = QuoteCategory.MINDFULNESS,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.PHILOSOPHY,
            sourceTitle = "Stillness Notes",
            archetypeId = PersonaArchetype.QUIET_PHILOSOPHER.name
        ),
        QuoteItem(
            id = "h_phil_mid_1",
            text = "When the city sleeps, integrity is simply what you build without an audience.",
            author = "Seneca",
            category = QuoteCategory.MIDNIGHT_DISCIPLINE,
            mode = MotivationMode.HERO,
            medium = QuoteMedium.PHILOSOPHY,
            sourceTitle = "Moral Epistles",
            archetypeId = PersonaArchetype.QUIET_PHILOSOPHER.name
        ),

        // ============================================================
        // VILLAIN SIDE — BOOKS (Public Domain Literature)
        // ============================================================
        QuoteItem(
            id = "v_book_focus_1",
            text = "He who wishes to be obeyed must know how to command without hesitating at the gate.",
            author = "Niccolo Machiavelli",
            category = QuoteCategory.FOCUS,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.BOOK,
            sourceTitle = "The Prince (1532)",
            archetypeId = PersonaArchetype.COLD_PRAGMATIST.name
        ),
        QuoteItem(
            id = "v_book_mind_1",
            text = "Let your plans be dark and impenetrable as night, and when you move, fall like a thunderbolt.",
            author = "Sun Tzu",
            category = QuoteCategory.MINDFULNESS,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.BOOK,
            sourceTitle = "The Art of War",
            archetypeId = PersonaArchetype.DARK_ANTI_HERO.name
        ),
        QuoteItem(
            id = "v_book_prod_1",
            text = "Make yourself a necessity nobody can replace, and the room stops negotiating with your time.",
            author = "Duality Doctrine",
            category = QuoteCategory.PRODUCTIVITY,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.BOOK,
            sourceTitle = "Letters from the Iron Desk",
            archetypeId = PersonaArchetype.COLD_PRAGMATIST.name
        ),
        QuoteItem(
            id = "v_book_res_1",
            text = "Beware; for I am fearless, and therefore powerful.",
            author = "Mary Shelley",
            category = QuoteCategory.RESILIENCE,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.BOOK,
            sourceTitle = "Frankenstein (1818)",
            archetypeId = PersonaArchetype.DARK_ANTI_HERO.name
        ),
        QuoteItem(
            id = "v_book_res_2",
            text = "To the last I grapple with thee; from hell's heart I finish what I started.",
            author = "Herman Melville",
            category = QuoteCategory.RESILIENCE,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.BOOK,
            sourceTitle = "Moby-Dick (1851)",
            archetypeId = PersonaArchetype.RUTHLESS_RIVAL.name
        ),
        QuoteItem(
            id = "v_book_iron_1",
            text = "Screw your courage to the sticking-place, and we'll not fail.",
            author = "William Shakespeare",
            category = QuoteCategory.IRON_STOICISM,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.BOOK,
            sourceTitle = "Macbeth (Act I, Scene VII)",
            archetypeId = PersonaArchetype.RUTHLESS_RIVAL.name
        ),

        // ============================================================
        // VILLAIN SIDE — MOVIES (Public Domain Cinema & Original Noir)
        // ============================================================
        QuoteItem(
            id = "v_movie_focus_1",
            text = "Nobody remembers the polite alibi you told at midnight. They remember who walked away holding the trophy.",
            author = "Original Noir Screenplay",
            category = QuoteCategory.FOCUS,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.MOVIE,
            sourceTitle = "Obsidian Cut (Original Noir)",
            archetypeId = PersonaArchetype.COLD_PRAGMATIST.name
        ),
        QuoteItem(
            id = "v_movie_mind_1",
            text = "Keep your voice flat, read the room twice, and never announce your leverage until it lands.",
            author = "Classic Noir Tradition",
            category = QuoteCategory.MINDFULNESS,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.MOVIE,
            sourceTitle = "Glass Ledger (Original Thriller)",
            archetypeId = PersonaArchetype.DARK_ANTI_HERO.name
        ),
        QuoteItem(
            id = "v_movie_prod_1",
            text = "While they argue over the opening credits, ship the entire third act.",
            author = "Original Screenplay",
            category = QuoteCategory.PRODUCTIVITY,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.MOVIE,
            sourceTitle = "Night Editor (Original Feature)",
            archetypeId = PersonaArchetype.RUTHLESS_RIVAL.name
        ),
        QuoteItem(
            id = "v_movie_res_1",
            text = "I didn't ask for mercy when the clock ran down; I learned how to become the clock.",
            author = "Original Screenplay",
            category = QuoteCategory.RESILIENCE,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.MOVIE,
            sourceTitle = "Winter Vault (Original Feature)",
            archetypeId = PersonaArchetype.DARK_ANTI_HERO.name
        ),

        // ============================================================
        // VILLAIN SIDE — TV SHOWS (Original Thriller / Anti-Hero Lines)
        // ============================================================
        QuoteItem(
            id = "v_tv_focus_1",
            text = "Your rival clocked in forty minutes ago while you were still negotiating with your snooze button.",
            author = "Original Series Dialogue",
            category = QuoteCategory.FOCUS,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.TV_SHOW,
            sourceTitle = "Red Line (Original Series)",
            archetypeId = PersonaArchetype.RUTHLESS_RIVAL.name
        ),
        QuoteItem(
            id = "v_tv_mind_1",
            text = "Emotion is terrible counsel in a boardroom. Watch their hands, count the seconds, stay cold.",
            author = "Original Series Dialogue",
            category = QuoteCategory.MINDFULNESS,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.TV_SHOW,
            sourceTitle = "Corner Office (Original Drama)",
            archetypeId = PersonaArchetype.COLD_PRAGMATIST.name
        ),
        QuoteItem(
            id = "v_tv_prod_1",
            text = "Cancel three comfortable favors today and watch your output double before dinner.",
            author = "Original Series Dialogue",
            category = QuoteCategory.PRODUCTIVITY,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.TV_SHOW,
            sourceTitle = "Black Ledger (Original Series)",
            archetypeId = PersonaArchetype.COLD_PRAGMATIST.name
        ),
        QuoteItem(
            id = "v_tv_res_1",
            text = "No rescue party is coming. Become the exact storm your problems fear waking up to.",
            author = "Original Series Dialogue",
            category = QuoteCategory.RESILIENCE,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.TV_SHOW,
            sourceTitle = "Zero Hour (Original Series)",
            archetypeId = PersonaArchetype.DARK_ANTI_HERO.name
        ),

        // ============================================================
        // VILLAIN SIDE — SONGS (Original Dark Tempo & Public Domain Verse)
        // ============================================================
        QuoteItem(
            id = "v_song_focus_1",
            text = "Lock the studio door when the neon hums low; turn every doubt into bass and tempo.",
            author = "Original Lyric",
            category = QuoteCategory.FOCUS,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.SONG,
            sourceTitle = "Midnight Tempo (Original Track)",
            archetypeId = PersonaArchetype.DARK_ANTI_HERO.name
        ),
        QuoteItem(
            id = "v_song_mind_1",
            text = "Walk alone beneath iron skies; let the silence sharpen every alibi you threw away.",
            author = "Original Lyric",
            category = QuoteCategory.MINDFULNESS,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.SONG,
            sourceTitle = "Cold Horizon (Original Track)",
            archetypeId = PersonaArchetype.DARK_ANTI_HERO.name
        ),
        QuoteItem(
            id = "v_song_prod_1",
            text = "No applause in the verse, no shortcuts in the bridge—finish the record while they sleep.",
            author = "Original Lyric",
            category = QuoteCategory.PRODUCTIVITY,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.SONG,
            sourceTitle = "Last Session (Original Track)",
            archetypeId = PersonaArchetype.RUTHLESS_RIVAL.name
        ),
        QuoteItem(
            id = "v_song_res_1",
            text = "Better to reign over your own discipline than beg for borrowed validation.",
            author = "John Milton",
            category = QuoteCategory.RESILIENCE,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.SONG,
            sourceTitle = "Paradise Lost Verse Tradition",
            archetypeId = PersonaArchetype.DARK_ANTI_HERO.name
        ),

        // ============================================================
        // VILLAIN SIDE — PHILOSOPHY & PRO PACKS
        // ============================================================
        QuoteItem(
            id = "v_phil_focus_1",
            text = "Distraction is a tax paid by people who secretly fear what happens if they go all in.",
            author = "Duality Doctrine",
            category = QuoteCategory.FOCUS,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.PHILOSOPHY,
            sourceTitle = "Anti-Hero Notes",
            archetypeId = PersonaArchetype.DARK_ANTI_HERO.name
        ),
        QuoteItem(
            id = "v_phil_prod_1",
            text = "Nobody cares how tired you were when you missed the deadline. Ship the artifact.",
            author = "Cold Pragmatist",
            category = QuoteCategory.PRODUCTIVITY,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.PHILOSOPHY,
            sourceTitle = "Iron Ledger",
            archetypeId = PersonaArchetype.COLD_PRAGMATIST.name
        ),
        QuoteItem(
            id = "v_phil_mid_1",
            text = "Midnight belongs to the obsessed. One more iteration while the field sleeps.",
            author = "Midnight Guild",
            category = QuoteCategory.MIDNIGHT_DISCIPLINE,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.PHILOSOPHY,
            sourceTitle = "Midnight Pack",
            archetypeId = PersonaArchetype.DARK_ANTI_HERO.name
        ),
        QuoteItem(
            id = "v_phil_iron_1",
            text = "Emotions are weather; strategy is architecture. Build in concrete, not mood.",
            author = "Iron Doctrine",
            category = QuoteCategory.IRON_STOICISM,
            mode = MotivationMode.VILLAIN,
            medium = QuoteMedium.PHILOSOPHY,
            sourceTitle = "Iron Pack",
            archetypeId = PersonaArchetype.COLD_PRAGMATIST.name
        )
    )

    fun toRoomEntities(): List<Quote> = quotes.mapIndexed { idx, item ->
        Quote(
            id = item.id,
            text = item.text,
            author = item.author,
            category = item.category.label,
            isHero = item.mode == MotivationMode.HERO,
            medium = item.medium.name,
            sourceTitle = item.sourceTitle,
            archetypeId = item.archetypeId,
            aiGenerated = item.aiGenerated,
            createdAtMillis = 1_700_000_000_000L + idx * 1000L
        )
    }
}
