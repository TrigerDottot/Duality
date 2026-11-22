package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AiVoiceRepository
import com.example.data.firebase.DualityRepository
import com.example.data.integrations.CalendarSyncManager
import com.example.data.integrations.CampaignNotificationManager
import com.example.data.integrations.HealthSyncManager
import com.example.data.local.ApiKeyVault
import com.example.data.local.CampaignEntity
import com.example.data.local.CuratedQuoteCatalog
import com.example.data.local.CustomPersonaEntity
import com.example.data.local.CustomQuoteEntity
import com.example.data.local.FavoriteQuoteEntity
import com.example.data.local.HabitCheckInEntity
import com.example.data.local.ProviderKeySummary
import com.example.data.local.Quote
import com.example.data.local.WidgetStateStore
import com.example.domain.model.ActivePersonaSummary
import com.example.domain.model.AiProvider
import com.example.domain.model.AiRewriteResult
import com.example.domain.model.CalendarBlock
import com.example.domain.model.CardTemplateStyle
import com.example.domain.model.CommunityPostDoc
import com.example.domain.model.HealthSnapshot
import com.example.domain.model.MotivationMode
import com.example.domain.model.PersonaArchetype
import com.example.domain.model.PersonaDraft
import com.example.domain.model.PlanTier
import com.example.domain.model.PostCommentDoc
import com.example.domain.model.QuoteCategory
import com.example.domain.model.QuoteItem
import com.example.domain.model.QuoteMedium
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserProfileDoc
import com.example.domain.pricing.PricingOfferEngine
import com.example.domain.pricing.PricingOfferState
import com.example.widget.CampaignQuoteWidget
import com.example.widget.DailyQuoteWidget
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiRewriteState {
    data object Idle : AiRewriteState
    data object Loading : AiRewriteState
    data class Success(val result: AiRewriteResult) : AiRewriteState
    data class Error(val message: String) : AiRewriteState
}

sealed interface PersonaDraftState {
    data object Idle : PersonaDraftState
    data object Generating : PersonaDraftState
    data class Ready(val draft: PersonaDraft) : PersonaDraftState
    data class Error(val message: String) : PersonaDraftState
}

sealed interface KeyValidationState {
    data object Idle : KeyValidationState
    data class Validating(val provider: AiProvider) : KeyValidationState
    data class Validated(val provider: AiProvider) : KeyValidationState
    data class Failed(val provider: AiProvider, val message: String) : KeyValidationState
}

class DualityViewModel(
    private val repository: DualityRepository,
    private val aiRepository: AiVoiceRepository,
    private val apiKeyVault: ApiKeyVault,
    private val widgetStateStore: WidgetStateStore,
    private val calendarManager: CalendarSyncManager,
    private val healthManager: HealthSyncManager,
    private val appContext: Context,
    val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfileDoc>> = repository.observeProfile(currentUserId)
        .map<UserProfileDoc?, UiState<UserProfileDoc>> { doc ->
            UiState.Success(doc ?: UserProfileDoc(userId = currentUserId))
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Profile stream error", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val roomQuotes: StateFlow<List<Quote>> = repository.observeRoomQuotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customPersonas: StateFlow<List<CustomPersonaEntity>> =
        repository.observeOfflineCustomPersonas(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val offlineFavorites: StateFlow<List<FavoriteQuoteEntity>> =
        repository.observeOfflineFavorites(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val offlineCustomQuotes: StateFlow<List<CustomQuoteEntity>> =
        repository.observeOfflineCustomQuotes(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val campaigns: StateFlow<List<CampaignEntity>> =
        repository.observeOfflineCampaigns(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recentCheckIns: StateFlow<List<HabitCheckInEntity>> =
        repository.observeRecentCheckIns(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val communityPostsState: StateFlow<UiState<List<CommunityPostDoc>>> =
        repository.observeCommunityPosts(currentUserId)
            .map<List<CommunityPostDoc>, UiState<List<CommunityPostDoc>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Community feed stream error", root)
                emit(UiState.Error(root.message ?: "Failed to load community feed"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val themePreference: StateFlow<ThemePreference> = widgetStateStore.themePreference
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemePreference.SYSTEM)

    val pricingOfferState: StateFlow<PricingOfferState> = widgetStateStore.paywallTrackingFlow
        .map { tracking ->
            PricingOfferEngine.buildOfferState(
                dismissCount = tracking.dismissCount,
                proGateHitCount = tracking.proGateHitCount,
                offerDeadlineMillis = tracking.offerDeadlineMillis
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            PricingOfferEngine.buildOfferState(0, 0, null)
        )

    private val _selectedCategory = MutableStateFlow(QuoteCategory.ALL)
    val selectedCategory: StateFlow<QuoteCategory> = _selectedCategory.asStateFlow()

    private val _selectedMedium = MutableStateFlow(QuoteMedium.ALL)
    val selectedMedium: StateFlow<QuoteMedium> = _selectedMedium.asStateFlow()

    private val _quoteIndex = MutableStateFlow(0)
    val quoteIndex: StateFlow<Int> = _quoteIndex.asStateFlow()

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _comments = MutableStateFlow<List<PostCommentDoc>>(emptyList())
    val comments: StateFlow<List<PostCommentDoc>> = _comments.asStateFlow()
    private var commentsJob: Job? = null

    private val _aiRewriteState = MutableStateFlow<AiRewriteState>(AiRewriteState.Idle)
    val aiRewriteState: StateFlow<AiRewriteState> = _aiRewriteState.asStateFlow()

    private val _personaDraftState = MutableStateFlow<PersonaDraftState>(PersonaDraftState.Idle)
    val personaDraftState: StateFlow<PersonaDraftState> = _personaDraftState.asStateFlow()

    private val _providerSummaries = MutableStateFlow(apiKeyVault.getAllSummaries())
    val providerSummaries: StateFlow<List<ProviderKeySummary>> = _providerSummaries.asStateFlow()

    private val _selectedAiProvider = MutableStateFlow(apiKeyVault.getSelectedProvider())
    val selectedAiProvider: StateFlow<AiProvider> = _selectedAiProvider.asStateFlow()

    private val _keyValidationState = MutableStateFlow<KeyValidationState>(KeyValidationState.Idle)
    val keyValidationState: StateFlow<KeyValidationState> = _keyValidationState.asStateFlow()

    val hasAiAccess: StateFlow<Boolean> = combine(profileState, _providerSummaries) { pState, summaries ->
        val isPro = (pState as? UiState.Success)?.data?.proUnlocked == true
        isPro || summaries.any { it.hasValidKey }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), apiKeyVault.firstValidByokProvider() != null)

    private val _calendarBlocks = MutableStateFlow<List<CalendarBlock>>(emptyList())
    val calendarBlocks: StateFlow<List<CalendarBlock>> = _calendarBlocks.asStateFlow()

    private val _healthSnapshot = MutableStateFlow(
        HealthSnapshot(
            sdkStatusLabel = healthManager.getSdkStatusLabel(),
            sdkAvailable = healthManager.isSdkAvailable(),
            permissionsGranted = false,
            sleepHoursLastNight = null,
            stepsToday = null,
            recommendedMode = MotivationMode.HERO,
            adaptiveReason = "Tap Sync Health to evaluate sleep & steps readiness."
        )
    )
    val healthSnapshot: StateFlow<HealthSnapshot> = _healthSnapshot.asStateFlow()

    private val _showPaywall = MutableStateFlow(false)
    val showPaywall: StateFlow<Boolean> = _showPaywall.asStateFlow()

    private val _paywallReason = MutableStateFlow<String?>(null)
    val paywallReason: StateFlow<String?> = _paywallReason.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val activeProfile: UserProfileDoc
        get() = (profileState.value as? UiState.Success)?.data ?: UserProfileDoc(userId = currentUserId)

    val activeModeFlow: StateFlow<MotivationMode> = profileState
        .map { state ->
            val profile = (state as? UiState.Success)?.data
            val rawMode = profile?.activeMode
            val baseMode = MotivationMode.entries.firstOrNull { it.name == rawMode } ?: MotivationMode.HERO
            if (profile?.autoMoodSwitch == true) {
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                when {
                    hour in 6..11 -> MotivationMode.VILLAIN
                    hour in 19..23 -> MotivationMode.HERO
                    else -> baseMode
                }
            } else baseMode
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MotivationMode.HERO)

    val activePersonaSummary: StateFlow<ActivePersonaSummary> = combine(
        profileState,
        activeModeFlow,
        customPersonas
    ) { pState, mode, customs ->
        val profile = (pState as? UiState.Success)?.data ?: UserProfileDoc(userId = currentUserId)
        val rawId = if (mode == MotivationMode.HERO) {
            profile.lastHeroPersonaId.ifBlank { profile.archetype }
        } else {
            profile.lastVillainPersonaId.ifBlank { profile.archetype }
        }
        resolvePersonaSummary(
            personaId = rawId,
            mode = mode,
            intensity = profile.intensity.toFloat(),
            customs = customs
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        resolvePersonaSummary(
            PersonaArchetype.STOIC_COMMANDER.name,
            MotivationMode.HERO,
            0.65f,
            emptyList()
        )
    )

    val visibleQuotes: StateFlow<List<QuoteItem>> = combine(
        activeModeFlow,
        _selectedCategory,
        _selectedMedium,
        roomQuotes,
        offlineCustomQuotes,
        customPersonas,
        profileState
    ) { values ->
        val mode = values[0] as MotivationMode
        val category = values[1] as QuoteCategory
        val medium = values[2] as QuoteMedium
        @Suppress("UNCHECKED_CAST")
        val dbQuotes = values[3] as List<Quote>
        @Suppress("UNCHECKED_CAST")
        val customs = values[4] as List<CustomQuoteEntity>
        @Suppress("UNCHECKED_CAST")
        val personas = values[5] as List<CustomPersonaEntity>
        @Suppress("UNCHECKED_CAST")
        val pState = values[6] as UiState<UserProfileDoc>

        val isPro = (pState as? UiState.Success)?.data?.proUnlocked == true
        val personaById = personas.associateBy { it.id }

        val customMapped = customs.map { c ->
            val matchedPersona = personaById[c.archetype] ?: personas.firstOrNull { it.title == c.archetype }
            val builtIn = PersonaArchetype.fromRaw(c.archetype)
            val isAi = c.author.startsWith("Duality AI", ignoreCase = true) || matchedPersona?.aiGenerated == true
            QuoteItem(
                id = c.id,
                text = c.text,
                author = c.author,
                category = QuoteCategory.fromRaw(c.category),
                mode = MotivationMode.entries.firstOrNull { it.name == c.mode } ?: mode,
                medium = QuoteMedium.ORIGINAL,
                sourceTitle = "Personal Vault",
                archetypeId = c.archetype,
                customCreated = true,
                customRewritten = isAi,
                aiGenerated = isAi,
                personaTitle = matchedPersona?.title ?: builtIn?.title ?: c.archetype,
                personaDescription = matchedPersona?.toneDescription ?: builtIn?.description ?: "",
                personaStyle = matchedPersona?.signatureStyle ?: if (isAi) "AI Voice" else ""
            )
        }

        val customIds = customMapped.map { it.id }.toSet()
        val roomMapped = dbQuotes
            .filterNot { customIds.contains(it.id) }
            .map { q ->
                val qMode = if (q.isHero) MotivationMode.HERO else MotivationMode.VILLAIN
                val matchedPersona = personaById[q.archetypeId]
                val builtIn = PersonaArchetype.fromRaw(q.archetypeId)
                QuoteItem(
                    id = q.id,
                    text = q.text,
                    author = q.author,
                    category = QuoteCategory.fromRaw(q.category),
                    mode = qMode,
                    medium = QuoteMedium.fromRaw(q.medium),
                    sourceTitle = q.sourceTitle,
                    archetypeId = q.archetypeId,
                    customCreated = q.medium == QuoteMedium.ORIGINAL.name,
                    customRewritten = q.aiGenerated,
                    aiGenerated = q.aiGenerated,
                    personaTitle = matchedPersona?.title ?: builtIn?.title ?: "",
                    personaDescription = matchedPersona?.toneDescription ?: builtIn?.description ?: "",
                    personaStyle = matchedPersona?.signatureStyle ?: ""
                )
            }

        val sourcePool = if (roomMapped.isEmpty()) CuratedQuoteCatalog.quotes else roomMapped
        val filtered = (customMapped + sourcePool).filter { quote ->
            val modeMatches = quote.mode == mode
            val packAllowed = !quote.category.proPack || isPro
            val catMatches = category == QuoteCategory.ALL || quote.category == category
            val mediumMatches = medium == QuoteMedium.ALL || quote.medium == medium
            modeMatches && packAllowed && catMatches && mediumMatches
        }

        if (filtered.isEmpty()) {
            sourcePool.filter { it.mode == mode && !it.category.proPack }
                .ifEmpty { CuratedQuoteCatalog.quotes.filter { it.mode == mode } }
        } else {
            filtered
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CuratedQuoteCatalog.quotes)

    init {
        viewModelScope.launch {
            repository.seedRoomQuotes()
            widgetStateStore.setActiveUserId(currentUserId)
            repository.ensureUserProfile(currentUserId)
        }
        viewModelScope.launch {
            repository.observeCloudFavorites(currentUserId).catch { }.collect { }
        }
        viewModelScope.launch {
            repository.observeCloudCustomQuotes(currentUserId).catch { }.collect { }
        }
        viewModelScope.launch {
            repository.observeCloudCustomPersonas(currentUserId).catch { }.collect { }
        }
        viewModelScope.launch {
            repository.observeCloudCampaigns(currentUserId).catch { }.collect { list ->
                val active = list.firstOrNull { it.active }
                val isPro = activeProfile.proUnlocked
                widgetStateStore.updateCampaignWidget(
                    campaignText = active?.quoteText ?: "Start a quote reminder campaign in Duality.",
                    campaignProgress = active?.let { "${it.completedCheckIns}/${it.durationDays}d" } ?: "Idle",
                    proUnlocked = isPro
                )
                CampaignQuoteWidget.refreshAll(appContext)
            }
        }
        viewModelScope.launch {
            communityPostsState.collect { state ->
                if (state is UiState.Success) {
                    val liked = mutableSetOf<String>()
                    state.data.take(25).forEach { post ->
                        if (repository.hasUserLikedPost(post.id, currentUserId)) {
                            liked.add(post.id)
                        }
                    }
                    _likedPostIds.value = liked
                }
            }
        }
        refreshCalendarBlocks()
        refreshHealthSnapshot()
    }

    /**
     * Remembers and restores the last selected persona for Hero vs Villain side
     * instead of resetting to defaults every time the user flips sides.
     */
    fun selectMode(mode: MotivationMode) {
        viewModelScope.launch {
            val profile = activeProfile
            val candidateId = if (mode == MotivationMode.HERO) {
                profile.lastHeroPersonaId.ifBlank { widgetStateStore.getLastPersonaForMode(MotivationMode.HERO) }
            } else {
                profile.lastVillainPersonaId.ifBlank { widgetStateStore.getLastPersonaForMode(MotivationMode.VILLAIN) }
            }
            val resolvedSummary = resolvePersonaSummary(
                personaId = candidateId,
                mode = mode,
                intensity = profile.intensity.toFloat(),
                customs = customPersonas.value
            )
            val resolvedHero = if (mode == MotivationMode.HERO) {
                resolvedSummary.id
            } else {
                profile.lastHeroPersonaId.ifBlank { PersonaArchetype.STOIC_COMMANDER.name }
            }
            val resolvedVillain = if (mode == MotivationMode.VILLAIN) {
                resolvedSummary.id
            } else {
                profile.lastVillainPersonaId.ifBlank { PersonaArchetype.COLD_PRAGMATIST.name }
            }

            widgetStateStore.saveLastPersonaForMode(mode, resolvedSummary.id)
            repository.updatePersonaSettings(
                userId = currentUserId,
                mode = mode,
                activePersonaId = resolvedSummary.id,
                lastHeroPersonaId = resolvedHero,
                lastVillainPersonaId = resolvedVillain,
                intensity = profile.intensity,
                autoMoodSwitch = profile.autoMoodSwitch,
                quietHoursStart = profile.quietHoursStart.toInt(),
                quietHoursEnd = profile.quietHoursEnd.toInt()
            ).onFailure { emitMessage(it.localizedMessage ?: "Failed to update mode.") }

            _quoteIndex.value = 0
            syncCurrentQuoteToWidget()
        }
    }

    fun selectCategory(category: QuoteCategory) {
        if (category.proPack && !activeProfile.proUnlocked) {
            openPaywall("Unlock exclusive ${category.label} quote packs with Duality Pro.")
            return
        }
        _selectedCategory.value = category
        _quoteIndex.value = 0
        syncCurrentQuoteToWidget()
    }

    fun selectMedium(medium: QuoteMedium) {
        _selectedMedium.value = medium
        _quoteIndex.value = 0
        syncCurrentQuoteToWidget()
    }

    fun cycleQuote(delta: Int = 1) {
        val list = visibleQuotes.value
        if (list.isEmpty()) return
        val next = (_quoteIndex.value + delta).mod(list.size)
        _quoteIndex.value = next
        syncCurrentQuoteToWidget()
    }

    private fun syncCurrentQuoteToWidget() {
        viewModelScope.launch {
            val quote = visibleQuotes.value.getOrNull(_quoteIndex.value) ?: return@launch
            val isFav = offlineFavorites.value.any { it.id == quote.id }
            widgetStateStore.updateWidgetQuote(quote, isFav, activeProfile.proUnlocked)
            DailyQuoteWidget.syncSnapshotToAllWidgets(appContext, widgetStateStore.readWidgetSnapshot())
        }
    }

    fun toggleFavorite(quote: QuoteItem) {
        viewModelScope.launch {
            val exists = offlineFavorites.value.any { it.id == quote.id }
            if (exists) {
                repository.removeFavorite(currentUserId, quote.id)
                emitMessage("Removed from Offline Vault")
            } else {
                repository.saveFavorite(currentUserId, quote)
                emitMessage("Saved offline & synced to Vault")
            }
            syncCurrentQuoteToWidget()
        }
    }

    fun addCustomQuote(text: String, author: String, category: QuoteCategory, mode: MotivationMode) {
        viewModelScope.launch {
            val personaId = activePersonaSummary.value.id
            repository.addCustomQuote(currentUserId, text, author, category, mode, personaId, aiGenerated = false)
                .onSuccess { emitMessage("Added to Personal Quote Vault") }
                .onFailure { emitMessage(it.localizedMessage ?: "Unable to save quote") }
        }
    }

    fun deleteCustomQuote(quoteId: String) {
        viewModelScope.launch {
            repository.deleteCustomQuote(currentUserId, quoteId)
        }
    }

    // --- BYOK API KEYS & AI PROVIDER CONTROL ---

    fun selectAiProvider(provider: AiProvider) {
        if (provider == AiProvider.INCLUDED_PRO && !activeProfile.proUnlocked) {
            openPaywall("Duality Pro AI uses included Gemini inference. Or add your own API key free below.")
            return
        }
        if (provider.requiresUserKey && !apiKeyVault.hasValidKey(provider)) {
            emitMessage("Add and verify a valid ${provider.displayName} API key first.")
            return
        }
        apiKeyVault.setSelectedProvider(provider)
        _selectedAiProvider.value = provider
    }

    fun validateAndSaveApiKey(provider: AiProvider, rawKey: String) {
        if (!provider.requiresUserKey) return
        viewModelScope.launch {
            _keyValidationState.value = KeyValidationState.Validating(provider)
            aiRepository.validateApiKey(provider, rawKey)
                .onSuccess {
                    apiKeyVault.saveValidatedKey(provider, rawKey)
                    _providerSummaries.value = apiKeyVault.getAllSummaries()
                    _selectedAiProvider.value = apiKeyVault.getSelectedProvider()
                    _keyValidationState.value = KeyValidationState.Validated(provider)
                    emitMessage("${provider.displayName} key verified and encrypted on-device")
                }
                .onFailure { err ->
                    _keyValidationState.value = KeyValidationState.Failed(
                        provider = provider,
                        message = err.localizedMessage ?: "Key validation failed."
                    )
                }
        }
    }

    fun removeApiKey(provider: AiProvider) {
        apiKeyVault.clearKey(provider)
        _providerSummaries.value = apiKeyVault.getAllSummaries()
        _selectedAiProvider.value = apiKeyVault.getSelectedProvider()
        _keyValidationState.value = KeyValidationState.Idle
        emitMessage("${provider.displayName} API key removed")
    }

    fun resetKeyValidationState() {
        _keyValidationState.value = KeyValidationState.Idle
    }

    // --- AI VOICE REWRITING & CUSTOM PERSONAS ---

    fun rewriteQuoteWithAi(
        quote: QuoteItem,
        targetMode: MotivationMode,
        persona: ActivePersonaSummary
    ) {
        val resolved = apiKeyVault.resolveUsableProvider(activeProfile.proUnlocked)
        if (resolved == null) {
            _aiRewriteState.value = AiRewriteState.Error(
                "AI features require Duality Pro or a verified Gemini / ChatGPT / Claude / DeepSeek API key."
            )
            return
        }
        viewModelScope.launch {
            _aiRewriteState.value = AiRewriteState.Loading
            aiRepository.rewriteQuoteInVoice(
                originalText = quote.text,
                author = quote.author,
                targetMode = targetMode,
                personaTitle = persona.title,
                personaDescription = persona.description,
                personaStyle = persona.signatureStyle,
                systemDirective = persona.systemDirective,
                intensity = activeProfile.intensity.toFloat(),
                provider = resolved.first,
                userApiKey = resolved.second
            ).onSuccess { result ->
                _aiRewriteState.value = AiRewriteState.Success(result)
            }.onFailure { err ->
                _aiRewriteState.value = AiRewriteState.Error(err.localizedMessage ?: "AI voice rewrite failed.")
            }
        }
    }

    fun saveAiRewriteToVault(result: AiRewriteResult, category: QuoteCategory) {
        viewModelScope.launch {
            val activePersona = activePersonaSummary.value
            val personaId = if (activePersona.title == result.personaTitle) activePersona.id else result.personaTitle
            repository.addCustomQuote(
                userId = currentUserId,
                text = result.rewrittenText,
                author = "Duality AI • ${result.personaTitle}",
                category = category,
                mode = result.mode,
                archetypeId = personaId,
                aiGenerated = true
            ).onSuccess {
                _aiRewriteState.value = AiRewriteState.Idle
                emitMessage("AI rewrite saved to Personal Vault")
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Failed to save rewrite")
            }
        }
    }

    fun publishAiRewriteToCommunity(
        result: AiRewriteResult,
        category: QuoteCategory,
        templateStyle: CardTemplateStyle
    ) {
        val aiQuote = QuoteItem(
            id = "ai_${System.currentTimeMillis()}",
            text = result.rewrittenText,
            author = "Duality AI • ${result.personaTitle}",
            category = category,
            mode = result.mode,
            medium = QuoteMedium.ORIGINAL,
            sourceTitle = "AI Voice Studio",
            archetypeId = result.personaTitle,
            customCreated = true,
            customRewritten = true,
            aiGenerated = true,
            personaTitle = result.personaTitle,
            personaDescription = result.personaDescription,
            personaStyle = result.personaStyle
        )
        publishToCommunity(aiQuote, templateStyle)
        _aiRewriteState.value = AiRewriteState.Idle
    }

    fun resetAiRewriteState() {
        _aiRewriteState.value = AiRewriteState.Idle
    }

    fun autogeneratePersonaDraft(title: String, mode: MotivationMode) {
        val resolved = apiKeyVault.resolveUsableProvider(activeProfile.proUnlocked)
        if (resolved == null) {
            _personaDraftState.value = PersonaDraftState.Error(
                "AI Persona generation requires Duality Pro or a verified BYOK API key. You can also fill all fields manually."
            )
            return
        }
        viewModelScope.launch {
            _personaDraftState.value = PersonaDraftState.Generating
            aiRepository.autogeneratePersona(
                title = title,
                mode = mode,
                provider = resolved.first,
                userApiKey = resolved.second
            ).onSuccess { draft ->
                _personaDraftState.value = PersonaDraftState.Ready(draft)
            }.onFailure { err ->
                _personaDraftState.value = PersonaDraftState.Error(
                    err.localizedMessage ?: "Could not autogenerate persona overview."
                )
            }
        }
    }

    fun resetPersonaDraftState() {
        _personaDraftState.value = PersonaDraftState.Idle
    }

    fun saveCustomPersona(
        draft: PersonaDraft,
        existingId: String? = null,
        activateImmediately: Boolean = true
    ) {
        viewModelScope.launch {
            repository.saveCustomPersona(currentUserId, draft, existingId)
                .onSuccess { savedId ->
                    emitMessage(if (existingId == null) "Persona '${draft.title}' saved" else "Persona '${draft.title}' updated")
                    if (activateImmediately) {
                        activatePersonaById(savedId, draft.mode, draft.intensity)
                    }
                }
                .onFailure {
                    emitMessage(it.localizedMessage ?: "Failed to save custom persona")
                }
        }
    }

    fun deleteCustomPersona(personaId: String) {
        viewModelScope.launch {
            repository.deleteCustomPersona(currentUserId, personaId)
                .onSuccess { emitMessage("Custom persona deleted") }
        }
    }

    fun activateCustomPersona(persona: CustomPersonaEntity) {
        val mode = MotivationMode.entries.firstOrNull { it.name == persona.mode } ?: MotivationMode.HERO
        viewModelScope.launch {
            activatePersonaById(persona.id, mode, persona.intensity)
            emitMessage("${persona.title} activated (${mode.label})")
        }
    }

    private suspend fun activatePersonaById(personaId: String, mode: MotivationMode, intensity: Float) {
        val profile = activeProfile
        val heroId = if (mode == MotivationMode.HERO) personaId else profile.lastHeroPersonaId
        val villainId = if (mode == MotivationMode.VILLAIN) personaId else profile.lastVillainPersonaId
        widgetStateStore.saveLastPersonaForMode(mode, personaId)
        repository.updatePersonaSettings(
            userId = currentUserId,
            mode = mode,
            activePersonaId = personaId,
            lastHeroPersonaId = heroId.ifBlank { PersonaArchetype.STOIC_COMMANDER.name },
            lastVillainPersonaId = villainId.ifBlank { PersonaArchetype.COLD_PRAGMATIST.name },
            intensity = intensity.toDouble(),
            autoMoodSwitch = profile.autoMoodSwitch,
            quietHoursStart = profile.quietHoursStart.toInt(),
            quietHoursEnd = profile.quietHoursEnd.toInt()
        )
        syncCurrentQuoteToWidget()
    }

    fun clonePersonaFromCommunityPost(post: CommunityPostDoc) {
        if (!activeProfile.proUnlocked) {
            openPaywall("Cloning AI personas from the Community Feed is a Duality Pro feature.")
            return
        }
        if (!post.aiGenerated) {
            emitMessage("Only AI-written quote cards carry a cloneable persona.")
            return
        }
        val mode = MotivationMode.entries.firstOrNull { it.name == post.mode } ?: MotivationMode.HERO
        val title = post.personaTitle.ifBlank { "${post.authorName}'s Voice" }.take(60)
        val desc = post.personaDescription.ifBlank {
            "Cloned from community AI card: \"${post.quoteText.take(120)}\""
        }.take(400)
        val style = post.personaStyle.ifBlank { "Focused, crisp, intentional" }.take(160)
        val draft = PersonaDraft(
            title = title,
            mode = mode,
            toneDescription = desc,
            systemDirective = "Write in the '$title' voice. $desc Keep phrasing $style.",
            signatureStyle = style,
            sampleQuote = post.quoteText,
            defaultCategory = QuoteCategory.fromRaw(post.category),
            intensity = 0.72f,
            aiGenerated = true
        )
        viewModelScope.launch {
            repository.saveCustomPersona(currentUserId, draft, clonedFromPostId = post.id)
                .onSuccess { savedId ->
                    activatePersonaById(savedId, mode, draft.intensity)
                    emitMessage("Cloned '$title' persona to your account & activated!")
                }
                .onFailure {
                    emitMessage(it.localizedMessage ?: "Unable to clone persona")
                }
        }
    }

    // --- CAMPAIGNS & HABIT CHECK-INS ---

    fun startCampaign(
        quote: QuoteItem,
        durationDays: Int,
        intervalHours: Int,
        weekdaysOnly: Boolean,
        smartCalendarTrigger: Boolean,
        smartHealthTrigger: Boolean
    ) {
        val isPro = activeProfile.proUnlocked
        val activeCount = campaigns.value.count { it.active }
        if (!isPro && activeCount >= 1) {
            openPaywall("Free includes 1 active quote campaign. Upgrade to Pro for unlimited simultaneous loops.")
            return
        }
        if (!isPro && (weekdaysOnly || smartCalendarTrigger || smartHealthTrigger || intervalHours != 6)) {
            openPaywall("Smart Calendar/Health triggers & custom cadence schedules require Duality Pro.")
            return
        }

        viewModelScope.launch {
            repository.createCampaign(
                userId = currentUserId,
                quote = quote,
                durationDays = durationDays,
                intervalHours = intervalHours,
                weekdaysOnly = weekdaysOnly,
                smartCalendarTrigger = smartCalendarTrigger,
                smartHealthTrigger = smartHealthTrigger
            ).onSuccess {
                CampaignNotificationManager.ensureNotificationChannel(appContext)
                CampaignNotificationManager.scheduleCampaignWorker(appContext, intervalHours.toLong())
                CampaignQuoteWidget.refreshAll(appContext)
                emitMessage("Campaign started for $durationDays days")
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Failed to start campaign")
            }
        }
    }

    fun toggleCampaignActive(campaign: CampaignEntity) {
        val isPro = activeProfile.proUnlocked
        if (!campaign.active && !isPro && campaigns.value.count { it.active } >= 1) {
            openPaywall("Pause your current active campaign or upgrade to Pro for simultaneous campaigns.")
            return
        }
        viewModelScope.launch {
            repository.toggleCampaignActive(currentUserId, campaign, !campaign.active)
            CampaignQuoteWidget.refreshAll(appContext)
        }
    }

    fun recordCampaignCheckIn(campaign: CampaignEntity, source: String = "MANUAL") {
        viewModelScope.launch {
            repository.recordCampaignCheckIn(currentUserId, campaign, source)
                .onSuccess {
                    CampaignQuoteWidget.refreshAll(appContext)
                    emitMessage("Check-in logged (${campaign.completedCheckIns + 1}/${campaign.durationDays}d)")
                }
        }
    }

    fun deleteCampaign(campaignId: String) {
        viewModelScope.launch {
            repository.deleteCampaign(currentUserId, campaignId)
            CampaignQuoteWidget.refreshAll(appContext)
        }
    }

    fun triggerSmartNotificationNow() {
        CampaignNotificationManager.ensureNotificationChannel(appContext)
        val active = campaigns.value.firstOrNull { it.active }
        val quote = active?.quoteText ?: visibleQuotes.value.firstOrNull()?.text
            ?: "Protect your morning focus."
        val title = active?.let { "Duality • ${it.mode} Campaign Check" } ?: "Duality • Daily Inspiration"
        val subtitle = active?.author ?: "Duality"

        val posted = CampaignNotificationManager.postInspirationNotification(
            context = appContext,
            notificationId = 1042,
            title = title,
            quoteText = quote,
            subtitle = subtitle
        )
        CampaignNotificationManager.triggerImmediateCheck(appContext)
        emitMessage(
            if (posted) "Smart notification dispatched"
            else "Enable notification permission to receive alerts"
        )
    }

    // --- COMMUNITY FEED ---

    fun publishToCommunity(quote: QuoteItem, templateStyle: CardTemplateStyle) {
        val profile = activeProfile
        val badge = when (PlanTier.fromRaw(profile.planTier)) {
            PlanTier.LIFETIME -> "APEX"
            PlanTier.ANNUAL, PlanTier.MONTHLY -> "PRO"
            PlanTier.FREE -> ""
        }
        viewModelScope.launch {
            repository.publishCommunityPost(
                userId = currentUserId,
                authorName = profile.displayName,
                authorBadge = badge,
                quote = quote,
                templateStyle = templateStyle
            ).onSuccess {
                emitMessage("Published to Community Feed")
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Failed to publish post")
            }
        }
    }

    fun toggleLike(post: CommunityPostDoc) {
        val currentlyLiked = _likedPostIds.value.contains(post.id)
        viewModelScope.launch {
            repository.toggleCommunityLike(post.id, currentlyLiked)
                .onSuccess { nowLiked ->
                    _likedPostIds.value = if (nowLiked) {
                        _likedPostIds.value + post.id
                    } else {
                        _likedPostIds.value - post.id
                    }
                }
                .onFailure { emitMessage(it.localizedMessage ?: "Unable to update like") }
        }
    }

    fun observeCommentsForPost(postId: String) {
        commentsJob?.cancel()
        commentsJob = viewModelScope.launch {
            repository.observeComments(postId, currentUserId)
                .catch { _comments.value = emptyList() }
                .collect { _comments.value = it }
        }
    }

    fun stopObservingComments() {
        commentsJob?.cancel()
        commentsJob = null
        _comments.value = emptyList()
    }

    fun addComment(postId: String, body: String) {
        val profile = activeProfile
        viewModelScope.launch {
            repository.addComment(
                postId = postId,
                authorName = profile.displayName,
                body = body,
                mode = activeModeFlow.value
            ).onFailure {
                emitMessage(it.localizedMessage ?: "Failed to post comment")
            }
        }
    }

    fun deleteCommunityPost(postId: String) {
        viewModelScope.launch {
            repository.deleteCommunityPost(postId)
                .onSuccess { emitMessage("Post deleted") }
        }
    }

    // --- PERSONA TUNING & SETTINGS ---

    fun updatePersonaTuning(
        archetype: PersonaArchetype,
        intensity: Float,
        autoMoodSwitch: Boolean,
        quietStart: Int,
        quietEnd: Int
    ) {
        if (!activeProfile.proUnlocked && (archetype.proRequired || autoMoodSwitch)) {
            openPaywall("Pro Archetypes & Mood-to-Mode Auto-Switching require Duality Pro.")
            return
        }
        val profile = activeProfile
        val heroId = if (archetype.mode == MotivationMode.HERO) archetype.name else profile.lastHeroPersonaId
        val villainId = if (archetype.mode == MotivationMode.VILLAIN) archetype.name else profile.lastVillainPersonaId
        viewModelScope.launch {
            widgetStateStore.saveLastPersonaForMode(archetype.mode, archetype.name)
            repository.updatePersonaSettings(
                userId = currentUserId,
                mode = archetype.mode,
                activePersonaId = archetype.name,
                lastHeroPersonaId = heroId.ifBlank { PersonaArchetype.STOIC_COMMANDER.name },
                lastVillainPersonaId = villainId.ifBlank { PersonaArchetype.COLD_PRAGMATIST.name },
                intensity = intensity.toDouble(),
                autoMoodSwitch = autoMoodSwitch,
                quietHoursStart = quietStart,
                quietHoursEnd = quietEnd
            ).onSuccess {
                syncCurrentQuoteToWidget()
                emitMessage("Persona tuning saved")
            }
        }
    }

    fun updateActivePersonaTuning(
        intensity: Float,
        autoMoodSwitch: Boolean,
        quietStart: Int,
        quietEnd: Int
    ) {
        if (!activeProfile.proUnlocked && autoMoodSwitch) {
            openPaywall("Mood-to-Mode Auto-Switching requires Duality Pro.")
            return
        }
        val profile = activeProfile
        val active = activePersonaSummary.value
        val heroId = if (active.mode == MotivationMode.HERO) active.id else profile.lastHeroPersonaId
        val villainId = if (active.mode == MotivationMode.VILLAIN) active.id else profile.lastVillainPersonaId
        viewModelScope.launch {
            repository.updatePersonaSettings(
                userId = currentUserId,
                mode = active.mode,
                activePersonaId = active.id,
                lastHeroPersonaId = heroId.ifBlank { PersonaArchetype.STOIC_COMMANDER.name },
                lastVillainPersonaId = villainId.ifBlank { PersonaArchetype.COLD_PRAGMATIST.name },
                intensity = intensity.toDouble(),
                autoMoodSwitch = autoMoodSwitch,
                quietHoursStart = quietStart,
                quietHoursEnd = quietEnd
            ).onSuccess { emitMessage("Persona tuning saved") }
        }
    }

    fun updateThemePreference(pref: ThemePreference) {
        viewModelScope.launch {
            widgetStateStore.setThemePreference(pref)
        }
    }

    fun upgradeToPro(planTier: PlanTier) {
        viewModelScope.launch {
            repository.updateProEntitlement(currentUserId, proUnlocked = true, planTier = planTier)
                .onSuccess {
                    _showPaywall.value = false
                    _paywallReason.value = null
                    emitMessage("Welcome to Duality ${planTier.label} — ads removed & studio unlocked")
                    syncCurrentQuoteToWidget()
                    CampaignQuoteWidget.refreshAll(appContext)
                }
                .onFailure {
                    emitMessage(it.localizedMessage ?: "Upgrade failed")
                }
        }
    }

    fun refreshCalendarBlocks() {
        viewModelScope.launch {
            _calendarBlocks.value = calendarManager.getUpcomingBlocks(windowHours = 24L)
        }
    }

    fun refreshHealthSnapshot() {
        viewModelScope.launch {
            _healthSnapshot.value = healthManager.readHealthSnapshot()
        }
    }

    fun applyManualWellnessCheckIn(sleepHours: Double, steps: Long) {
        val (mode, reason) = healthManager.computeAdaptiveRecommendation(sleepHours, steps)
        _healthSnapshot.value = _healthSnapshot.value.copy(
            sleepHoursLastNight = sleepHours,
            stepsToday = steps,
            recommendedMode = mode,
            adaptiveReason = "$reason (Manual Check-In)"
        )
        selectMode(mode)
        emitMessage("Tone adapted to ${mode.label} from wellness check-in")
    }

    fun openPaywall(reason: String? = null) {
        _paywallReason.value = reason
        _showPaywall.value = true
        viewModelScope.launch {
            widgetStateStore.recordProGateHit()
        }
    }

    fun dismissPaywall() {
        _showPaywall.value = false
        _paywallReason.value = null
        viewModelScope.launch {
            widgetStateStore.recordPaywallDismiss()
        }
    }

    fun emitMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    private fun resolvePersonaSummary(
        personaId: String,
        mode: MotivationMode,
        intensity: Float,
        customs: List<CustomPersonaEntity>
    ): ActivePersonaSummary {
        val customMatch = customs.firstOrNull { it.id == personaId && it.mode == mode.name }
        if (customMatch != null) {
            return ActivePersonaSummary(
                id = customMatch.id,
                title = customMatch.title,
                description = customMatch.toneDescription,
                systemDirective = customMatch.systemDirective,
                signatureStyle = customMatch.signatureStyle,
                mode = mode,
                isCustom = true,
                intensity = customMatch.intensity
            )
        }
        val builtIn = PersonaArchetype.fromRaw(personaId)?.takeIf { it.mode == mode }
            ?: PersonaArchetype.defaultForMode(mode)
        return ActivePersonaSummary(
            id = builtIn.name,
            title = builtIn.title,
            description = builtIn.description,
            systemDirective = builtIn.description,
            signatureStyle = if (builtIn.mode == MotivationMode.HERO) "Calm, grounded, commanding" else "Sharp, surgical, relentless",
            mode = mode,
            isCustom = false,
            intensity = intensity
        )
    }

    private companion object {
        const val TAG = "DualityVM"
    }
}
