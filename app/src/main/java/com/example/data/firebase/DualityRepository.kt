package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.local.CampaignEntity
import com.example.data.local.CuratedQuoteCatalog
import com.example.data.local.CustomPersonaEntity
import com.example.data.local.CustomQuoteEntity
import com.example.data.local.DualityDatabase
import com.example.data.local.FavoriteQuoteEntity
import com.example.data.local.HabitCheckInEntity
import com.example.data.local.Quote
import com.example.data.local.WidgetStateStore
import com.example.domain.model.CampaignDoc
import com.example.domain.model.CardTemplateStyle
import com.example.domain.model.CommunityPostDoc
import com.example.domain.model.CustomPersonaDoc
import com.example.domain.model.CustomQuoteDoc
import com.example.domain.model.FavoriteQuoteDoc
import com.example.domain.model.MotivationMode
import com.example.domain.model.PersonaArchetype
import com.example.domain.model.PersonaDraft
import com.example.domain.model.PlanTier
import com.example.domain.model.PostCommentDoc
import com.example.domain.model.QuoteCategory
import com.example.domain.model.QuoteItem
import com.example.domain.model.QuoteMedium
import com.example.domain.model.UserProfileDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DualityRepository(
    private val db: FirebaseFirestore,
    private val localDb: DualityDatabase,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDb = DualityDatabase.getInstance(context.applicationContext)
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    // --- ROOM QUOTE DATABASE ---

    suspend fun seedRoomQuotes() {
        val dao = localDb.quoteDao()
        val seeds = CuratedQuoteCatalog.toRoomEntities()
        dao.upsertAll(seeds)
    }

    fun observeRoomQuotes(): Flow<List<Quote>> = localDb.quoteDao().observeAllQuotes()

    suspend fun insertRoomQuote(quote: Quote) {
        localDb.quoteDao().upsert(quote)
    }

    // --- USER PROFILE & PER-SIDE PERSONA MEMORY ---

    fun observeProfile(userId: String): Flow<UserProfileDoc?> = flow {
        if (userId.isBlank()) throw IllegalStateException("Blank user ID.")
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val user = auth.currentUser
                val safeName = (user?.displayName?.takeIf { it.isNotBlank() } ?: "Seeker").take(60)
                val photo = user?.photoUrl?.toString()?.take(500)
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "photoUrl" to photo,
                    "activeMode" to MotivationMode.HERO.name,
                    "archetype" to PersonaArchetype.STOIC_COMMANDER.name,
                    "lastHeroPersonaId" to PersonaArchetype.STOIC_COMMANDER.name,
                    "lastVillainPersonaId" to PersonaArchetype.COLD_PRAGMATIST.name,
                    "intensity" to 0.65,
                    "proUnlocked" to false,
                    "planTier" to PlanTier.FREE.name,
                    "autoMoodSwitch" to false,
                    "quietHoursStart" to 22L,
                    "quietHoursEnd" to 7L,
                    "streakDays" to 1L,
                    "checkInsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            // Merge any favorites saved offline from widget while guest
            val guestFavs = localDb.favoriteQuoteDao().getFavoritesOnce(WidgetStateStore.LOCAL_GUEST_UID)
            guestFavs.forEach { guestFav ->
                localDb.favoriteQuoteDao().upsert(guestFav.copy(userId = uid))
                localDb.favoriteQuoteDao().deleteById(WidgetStateStore.LOCAL_GUEST_UID, guestFav.id)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePersonaSettings(
        userId: String,
        mode: MotivationMode,
        activePersonaId: String,
        lastHeroPersonaId: String,
        lastVillainPersonaId: String,
        intensity: Double,
        autoMoodSwitch: Boolean,
        quietHoursStart: Int,
        quietHoursEnd: Int
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeIntensity = intensity.coerceIn(0.0, 1.0)
            val safeStart = quietHoursStart.coerceIn(0, 23).toLong()
            val safeEnd = quietHoursEnd.coerceIn(0, 23).toLong()
            db.collection("users").document(uid).update(
                mapOf(
                    "activeMode" to mode.name,
                    "archetype" to activePersonaId.take(128),
                    "lastHeroPersonaId" to lastHeroPersonaId.take(128),
                    "lastVillainPersonaId" to lastVillainPersonaId.take(128),
                    "intensity" to safeIntensity,
                    "autoMoodSwitch" to autoMoodSwitch,
                    "quietHoursStart" to safeStart,
                    "quietHoursEnd" to safeEnd,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProEntitlement(userId: String, proUnlocked: Boolean, planTier: PlanTier): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "proUnlocked" to proUnlocked,
                    "planTier" to planTier.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CUSTOM & CLONED PERSONAS ---

    fun observeOfflineCustomPersonas(userId: String): Flow<List<CustomPersonaEntity>> =
        localDb.customPersonaDao().observePersonas(userId)

    fun observeCloudCustomPersonas(userId: String): Flow<List<CustomPersonaDoc>> = flow {
        val path = "users/$userId/custom_personas"
        emitAll(
            db.collection("users").document(userId).collection("custom_personas")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(
                        CustomPersonaDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    localDb.customPersonaDao().upsertAll(
                        list.map { doc ->
                            CustomPersonaEntity(
                                id = doc.id,
                                userId = userId,
                                title = doc.title,
                                mode = doc.mode,
                                toneDescription = doc.toneDescription,
                                systemDirective = doc.systemDirective,
                                signatureStyle = doc.signatureStyle,
                                sampleQuote = doc.sampleQuote,
                                defaultCategory = doc.defaultCategory,
                                intensity = doc.intensity.toFloat(),
                                aiGenerated = doc.aiGenerated,
                                clonedFromPostId = doc.clonedFromPostId
                            )
                        }
                    )
                    list
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveCustomPersona(
        userId: String,
        draft: PersonaDraft,
        existingId: String? = null,
        clonedFromPostId: String? = null
    ): Result<String> {
        val personaId = existingId?.let { sanitizeDocId(it) } ?: "cp_${System.currentTimeMillis()}"
        val path = "users/$userId/custom_personas/$personaId"
        val cleanTitle = draft.title.trim().ifBlank { "Custom Voice" }.take(60)
        val cleanDesc = draft.toneDescription.trim().ifBlank { "Focused ${draft.mode.label} mindset." }.take(400)
        val cleanDir = draft.systemDirective.trim().ifBlank { "Deliver concise, disciplined guidance." }.take(600)
        val cleanStyle = draft.signatureStyle.trim().ifBlank { "Minimal, crisp" }.take(160)
        val cleanSample = draft.sampleQuote.trim().ifBlank { "Commit cleanly to what matters today." }.take(400)
        val safeIntensity = draft.intensity.toDouble().coerceIn(0.0, 1.0)

        localDb.customPersonaDao().upsert(
            CustomPersonaEntity(
                id = personaId,
                userId = userId,
                title = cleanTitle,
                mode = draft.mode.name,
                toneDescription = cleanDesc,
                systemDirective = cleanDir,
                signatureStyle = cleanStyle,
                sampleQuote = cleanSample,
                defaultCategory = draft.defaultCategory.label,
                intensity = safeIntensity.toFloat(),
                aiGenerated = draft.aiGenerated,
                clonedFromPostId = clonedFromPostId?.take(128)
            )
        )

        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("custom_personas").document(personaId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "mode" to draft.mode.name,
                        "toneDescription" to cleanDesc,
                        "systemDirective" to cleanDir,
                        "signatureStyle" to cleanStyle,
                        "sampleQuote" to cleanSample,
                        "defaultCategory" to draft.defaultCategory.label.take(40),
                        "intensity" to safeIntensity,
                        "aiGenerated" to draft.aiGenerated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "mode" to draft.mode.name,
                    "toneDescription" to cleanDesc,
                    "systemDirective" to cleanDir,
                    "signatureStyle" to cleanStyle,
                    "sampleQuote" to cleanSample,
                    "defaultCategory" to draft.defaultCategory.label.take(40),
                    "intensity" to safeIntensity,
                    "aiGenerated" to draft.aiGenerated,
                    "clonedFromPostId" to clonedFromPostId?.take(128),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(personaId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomPersona(userId: String, personaId: String): Result<Unit> {
        val safeId = sanitizeDocId(personaId)
        val path = "users/$userId/custom_personas/$safeId"
        localDb.customPersonaDao().deleteById(userId, safeId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("custom_personas").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- OFFLINE ROOM + CLOUD SYNCED FAVORITES ---

    fun observeOfflineFavorites(userId: String): Flow<List<FavoriteQuoteEntity>> =
        localDb.favoriteQuoteDao().observeFavorites(userId)

    fun observeCloudFavorites(userId: String): Flow<List<FavoriteQuoteDoc>> = flow {
        val path = "users/$userId/favorites"
        emitAll(
            db.collection("users").document(userId).collection("favorites")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(
                        FavoriteQuoteDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    localDb.favoriteQuoteDao().upsertAll(
                        list.map { doc ->
                            FavoriteQuoteEntity(
                                id = doc.id,
                                userId = userId,
                                text = doc.quoteText,
                                author = doc.author,
                                category = doc.category,
                                mode = doc.mode,
                                archetype = doc.archetype,
                                customRewritten = doc.customRewritten
                            )
                        }
                    )
                    list
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveFavorite(userId: String, quote: QuoteItem): Result<Unit> {
        val safeId = sanitizeDocId(quote.id)
        val path = "users/$userId/favorites/$safeId"
        val localEntity = FavoriteQuoteEntity(
            id = safeId,
            userId = userId,
            text = quote.text.take(500),
            author = quote.author.ifBlank { "Unknown" }.take(100),
            category = quote.category.label.take(40),
            mode = quote.mode.name,
            archetype = quote.archetypeId.take(128),
            customRewritten = quote.customRewritten
        )
        localDb.favoriteQuoteDao().upsert(localEntity)

        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("favorites").document(safeId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "quoteText" to localEntity.text,
                        "author" to localEntity.author,
                        "category" to localEntity.category,
                        "mode" to localEntity.mode,
                        "archetype" to localEntity.archetype,
                        "customRewritten" to localEntity.customRewritten,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "quoteText" to localEntity.text,
                        "author" to localEntity.author,
                        "category" to localEntity.category,
                        "mode" to localEntity.mode,
                        "archetype" to localEntity.archetype,
                        "customRewritten" to localEntity.customRewritten,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFavorite(userId: String, quoteId: String): Result<Unit> {
        val safeId = sanitizeDocId(quoteId)
        val path = "users/$userId/favorites/$safeId"
        localDb.favoriteQuoteDao().deleteById(userId, safeId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("favorites").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CUSTOM QUOTE VAULT ---

    fun observeOfflineCustomQuotes(userId: String): Flow<List<CustomQuoteEntity>> =
        localDb.customQuoteDao().observeCustomQuotes(userId)

    fun observeCloudCustomQuotes(userId: String): Flow<List<CustomQuoteDoc>> = flow {
        val path = "users/$userId/custom_quotes"
        emitAll(
            db.collection("users").document(userId).collection("custom_quotes")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(
                        CustomQuoteDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    localDb.customQuoteDao().upsertAll(
                        list.map { doc ->
                            CustomQuoteEntity(
                                id = doc.id,
                                userId = userId,
                                text = doc.quoteText,
                                author = doc.author,
                                category = doc.category,
                                mode = doc.mode,
                                archetype = doc.archetype
                            )
                        }
                    )
                    list
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addCustomQuote(
        userId: String,
        text: String,
        author: String,
        category: QuoteCategory,
        mode: MotivationMode,
        archetypeId: String,
        aiGenerated: Boolean = false
    ): Result<String> {
        val cleanText = text.trim().take(500)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Quote text cannot be empty."))
        val cleanAuthor = author.trim().ifBlank { "Personal Vault" }.take(100)
        val docId = "cq_${System.currentTimeMillis()}"
        val path = "users/$userId/custom_quotes/$docId"

        localDb.customQuoteDao().upsert(
            CustomQuoteEntity(
                id = docId,
                userId = userId,
                text = cleanText,
                author = cleanAuthor,
                category = category.label,
                mode = mode.name,
                archetype = archetypeId.take(128)
            )
        )
        localDb.quoteDao().upsert(
            Quote(
                id = docId,
                text = cleanText,
                author = cleanAuthor,
                category = category.label,
                isHero = mode == MotivationMode.HERO,
                medium = QuoteMedium.ORIGINAL.name,
                sourceTitle = "Personal Vault",
                archetypeId = archetypeId.take(128),
                aiGenerated = aiGenerated
            )
        )

        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("custom_quotes").document(docId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "quoteText" to cleanText,
                        "author" to cleanAuthor,
                        "category" to category.label.take(40),
                        "mode" to mode.name,
                        "archetype" to archetypeId.take(128),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomQuote(userId: String, quoteId: String): Result<Unit> {
        val safeId = sanitizeDocId(quoteId)
        val path = "users/$userId/custom_quotes/$safeId"
        localDb.customQuoteDao().deleteById(userId, safeId)
        localDb.quoteDao().deleteById(safeId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("custom_quotes").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CAMPAIGNS & HABIT CHECK-INS ---

    fun observeOfflineCampaigns(userId: String): Flow<List<CampaignEntity>> =
        localDb.campaignDao().observeCampaigns(userId)

    fun observeCloudCampaigns(userId: String): Flow<List<CampaignDoc>> = flow {
        val path = "users/$userId/campaigns"
        emitAll(
            db.collection("users").document(userId).collection("campaigns")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(
                        CampaignDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    localDb.campaignDao().upsertAll(
                        list.map { doc ->
                            CampaignEntity(
                                id = doc.id,
                                userId = userId,
                                quoteId = doc.quoteId,
                                quoteText = doc.quoteText,
                                author = doc.author,
                                mode = doc.mode,
                                durationDays = doc.durationDays.toInt(),
                                intervalHours = doc.intervalHours.toInt(),
                                weekdaysOnly = doc.weekdaysOnly,
                                smartCalendarTrigger = doc.smartCalendarTrigger,
                                smartHealthTrigger = doc.smartHealthTrigger,
                                active = doc.active,
                                completedCheckIns = doc.completedCheckIns.toInt()
                            )
                        }
                    )
                    list
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeRecentCheckIns(userId: String): Flow<List<HabitCheckInEntity>> =
        localDb.habitCheckInDao().observeRecentCheckIns(userId)

    suspend fun createCampaign(
        userId: String,
        quote: QuoteItem,
        durationDays: Int,
        intervalHours: Int,
        weekdaysOnly: Boolean,
        smartCalendarTrigger: Boolean,
        smartHealthTrigger: Boolean
    ): Result<String> {
        val docId = "camp_${System.currentTimeMillis()}"
        val path = "users/$userId/campaigns/$docId"
        val safeDays = durationDays.coerceIn(1, 365)
        val safeInterval = intervalHours.coerceIn(1, 24)

        val localEntity = CampaignEntity(
            id = docId,
            userId = userId,
            quoteId = sanitizeDocId(quote.id),
            quoteText = quote.text.take(500),
            author = quote.author.ifBlank { "Unknown" }.take(100),
            mode = quote.mode.name,
            durationDays = safeDays,
            intervalHours = safeInterval,
            weekdaysOnly = weekdaysOnly,
            smartCalendarTrigger = smartCalendarTrigger,
            smartHealthTrigger = smartHealthTrigger,
            active = true,
            completedCheckIns = 0
        )
        localDb.campaignDao().upsert(localEntity)

        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("campaigns").document(docId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "quoteId" to localEntity.quoteId,
                        "quoteText" to localEntity.quoteText,
                        "author" to localEntity.author,
                        "mode" to localEntity.mode,
                        "durationDays" to safeDays.toLong(),
                        "intervalHours" to safeInterval.toLong(),
                        "weekdaysOnly" to weekdaysOnly,
                        "smartCalendarTrigger" to smartCalendarTrigger,
                        "smartHealthTrigger" to smartHealthTrigger,
                        "active" to true,
                        "completedCheckIns" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCampaignActive(userId: String, campaign: CampaignEntity, active: Boolean): Result<Unit> {
        val safeId = sanitizeDocId(campaign.id)
        val path = "users/$userId/campaigns/$safeId"
        localDb.campaignDao().upsert(campaign.copy(active = active))
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("campaigns").document(safeId)
                .update(
                    mapOf(
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordCampaignCheckIn(
        userId: String,
        campaign: CampaignEntity,
        triggerSource: String
    ): Result<Unit> {
        val safeId = sanitizeDocId(campaign.id)
        val path = "users/$userId/campaigns/$safeId"
        val updatedCount = campaign.completedCheckIns + 1
        localDb.campaignDao().upsert(campaign.copy(completedCheckIns = updatedCount))
        localDb.habitCheckInDao().insert(
            HabitCheckInEntity(
                userId = userId,
                campaignId = safeId,
                mode = campaign.mode,
                triggerSource = triggerSource
            )
        )
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val batch = db.batch()
            val campRef = db.collection("users").document(uid).collection("campaigns").document(safeId)
            val profileRef = db.collection("users").document(uid)
            batch.update(
                campRef,
                mapOf(
                    "completedCheckIns" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                profileRef,
                mapOf(
                    "checkInsCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCampaign(userId: String, campaignId: String): Result<Unit> {
        val safeId = sanitizeDocId(campaignId)
        val path = "users/$userId/campaigns/$safeId"
        localDb.campaignDao().deleteById(userId, safeId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("campaigns").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- INTEGRATED COMMUNITY FEED ---

    fun observeCommunityPosts(userId: String): Flow<List<CommunityPostDoc>> = flow {
        val path = "community_posts"
        emitAll(
            db.collection("community_posts")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CommunityPostDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun hasUserLikedPost(postId: String, userId: String): Boolean {
        return try {
            db.collection("community_posts").document(postId)
                .collection("likes").document(userId)
                .get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun publishCommunityPost(
        userId: String,
        authorName: String,
        authorBadge: String,
        quote: QuoteItem,
        templateStyle: CardTemplateStyle
    ): Result<Unit> {
        val postId = "post_${System.currentTimeMillis()}"
        val path = "community_posts/$postId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.trim().ifBlank { "Seeker" }.take(60),
                "authorBadge" to authorBadge.take(24),
                "quoteText" to quote.text.trim().take(500),
                "quoteAuthor" to quote.author.trim().ifBlank { "Unknown" }.take(100),
                "category" to quote.category.label.take(40),
                "medium" to quote.medium.name.take(40),
                "mode" to quote.mode.name,
                "templateStyle" to templateStyle.name,
                "aiGenerated" to quote.aiGenerated,
                "personaTitle" to quote.personaTitle.take(60),
                "personaDescription" to quote.personaDescription.take(400),
                "personaStyle" to quote.personaStyle.take(160),
                "visibility" to "PUBLIC",
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("community_posts").document(postId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCommunityLike(postId: String, currentlyLiked: Boolean): Result<Boolean> {
        val path = "community_posts/$postId"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("community_posts").document(postId)
            val likeRef = postRef.collection("likes").document(uid)
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(!currentlyLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeComments(postId: String, userId: String): Flow<List<PostCommentDoc>> = flow {
        val path = "community_posts/$postId/comments"
        emitAll(
            db.collection("community_posts").document(postId)
                .collection("comments")
                .whereEqualTo("postVisibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PostCommentDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addComment(
        postId: String,
        authorName: String,
        body: String,
        mode: MotivationMode
    ): Result<Unit> {
        val cleanBody = body.trim().take(300)
        if (cleanBody.isEmpty()) return Result.failure(IllegalArgumentException("Comment cannot be empty."))
        val commentId = "c_${System.currentTimeMillis()}"
        val path = "community_posts/$postId/comments/$commentId"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("community_posts").document(postId)
            val commentRef = postRef.collection("comments").document(commentId)
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to postId,
                    "postVisibility" to "PUBLIC",
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Seeker" }.take(60),
                    "body" to cleanBody,
                    "mode" to mode.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> {
        val path = "community_posts/$postId"
        return try {
            requireUserId()
            db.collection("community_posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "item_${System.currentTimeMillis()}" }
    }
}
