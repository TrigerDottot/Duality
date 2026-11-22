package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.firebase.AiVoiceRepository
import com.example.data.firebase.DualityRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOutUser
import com.example.data.integrations.AdMobController
import com.example.data.integrations.CalendarSyncManager
import com.example.data.integrations.CampaignNotificationManager
import com.example.data.integrations.HealthSyncManager
import com.example.data.local.ApiKeyVault
import com.example.data.local.CustomPersonaEntity
import com.example.data.local.DualityDatabase
import com.example.data.local.WidgetStateStore
import com.example.domain.model.AiProvider
import com.example.domain.model.MotivationMode
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserProfileDoc
import com.example.ui.DualityViewModel
import com.example.ui.UiState
import com.example.ui.components.AdMobBannerBar
import com.example.ui.screens.AiProviderKeysSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.PaywallSheet
import com.example.ui.screens.PersonaBuilderSheet
import com.example.ui.screens.ProfileAndPaywallScreen
import com.example.ui.screens.VaultAndCampaignsScreen
import com.example.ui.theme.DualityTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.serialization.Serializable

@Serializable
data object TodayRoute

@Serializable
data object CommunityRoute

@Serializable
data object VaultRoute

@Serializable
data object ProfileRoute

private data class NavDestinationItem(
    val label: String,
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory: Configure App Check with launch intent before setContent or ViewModels
        configureAppCheck(this, intent)
        CampaignNotificationManager.ensureNotificationChannel(this)
        AdMobController.initialize(this)

        enableEdgeToEdge()
        setContent {
            DualityRoot()
        }
    }
}

@Composable
fun DualityRoot(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { },
                onUnauthenticated = { },
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        DualityTheme(mode = MotivationMode.VILLAIN, darkTheme = true) {
            AuthScreen(onAuthSuccess = { })
        }
    } else {
        key(user.uid) {
            AuthenticatedDualityApp(
                currentUserId = user.uid,
                credentialManager = credentialManager
            )
        }
    }
}

@Composable
private fun AuthenticatedDualityApp(
    currentUserId: String,
    credentialManager: CredentialManager
) {
    val viewModel: DualityViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val localDb = DualityDatabase.getInstance(app)
                val repository = DualityRepository(firestore, localDb)
                DualityViewModel(
                    repository = repository,
                    aiRepository = AiVoiceRepository(),
                    apiKeyVault = ApiKeyVault(app),
                    widgetStateStore = WidgetStateStore(app),
                    calendarManager = CalendarSyncManager(app),
                    healthManager = HealthSyncManager(app),
                    appContext = app,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data ?: UserProfileDoc(userId = currentUserId)
    val activeMode by viewModel.activeModeFlow.collectAsStateWithLifecycle()
    val activePersona by viewModel.activePersonaSummary.collectAsStateWithLifecycle()
    val customPersonas by viewModel.customPersonas.collectAsStateWithLifecycle()
    val themePref by viewModel.themePreference.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedMedium by viewModel.selectedMedium.collectAsStateWithLifecycle()
    val quotes by viewModel.visibleQuotes.collectAsStateWithLifecycle()
    val quoteIndex by viewModel.quoteIndex.collectAsStateWithLifecycle()
    val favorites by viewModel.offlineFavorites.collectAsStateWithLifecycle()
    val customQuotes by viewModel.offlineCustomQuotes.collectAsStateWithLifecycle()
    val campaigns by viewModel.campaigns.collectAsStateWithLifecycle()
    val checkIns by viewModel.recentCheckIns.collectAsStateWithLifecycle()
    val communityPostsState by viewModel.communityPostsState.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val comments by viewModel.comments.collectAsStateWithLifecycle()
    val aiRewriteState by viewModel.aiRewriteState.collectAsStateWithLifecycle()
    val personaDraftState by viewModel.personaDraftState.collectAsStateWithLifecycle()
    val providerSummaries by viewModel.providerSummaries.collectAsStateWithLifecycle()
    val selectedAiProvider by viewModel.selectedAiProvider.collectAsStateWithLifecycle()
    val keyValidationState by viewModel.keyValidationState.collectAsStateWithLifecycle()
    val hasAiAccess by viewModel.hasAiAccess.collectAsStateWithLifecycle()
    val pricingOfferState by viewModel.pricingOfferState.collectAsStateWithLifecycle()
    val calendarBlocks by viewModel.calendarBlocks.collectAsStateWithLifecycle()
    val healthSnapshot by viewModel.healthSnapshot.collectAsStateWithLifecycle()
    val showPaywall by viewModel.showPaywall.collectAsStateWithLifecycle()
    val paywallReason by viewModel.paywallReason.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var showAiKeysSheet by remember { mutableStateOf(false) }
    var showPersonaBuilder by remember { mutableStateOf(false) }
    var editingPersona by remember { mutableStateOf<CustomPersonaEntity?>(null) }

    val activeAiLabel = remember(profile.proUnlocked, selectedAiProvider, providerSummaries) {
        when {
            profile.proUnlocked && selectedAiProvider == AiProvider.INCLUDED_PRO -> "Engine: Duality Pro Gemini"
            providerSummaries.any { it.provider == selectedAiProvider && it.hasValidKey } ->
                "Engine: ${selectedAiProvider.displayName} (BYOK)"
            profile.proUnlocked -> "Engine: Duality Pro Gemini"
            else -> {
                val firstValid = providerSummaries.firstOrNull { it.hasValidKey }
                if (firstValid != null) "Engine: ${firstValid.provider.displayName} (BYOK)"
                else "AI Locked (No Key or Pro)"
            }
        }
    }

    val isDark = when (themePref) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 720

    val navItems = remember {
        listOf(
            NavDestinationItem("Today", TodayRoute, Icons.Rounded.AutoStories, Icons.Outlined.AutoStories, "nav_today"),
            NavDestinationItem("Feed", CommunityRoute, Icons.Rounded.Public, Icons.Outlined.Public, "nav_community"),
            NavDestinationItem("Vault", VaultRoute, Icons.Rounded.Bookmarks, Icons.Outlined.Bookmarks, "nav_vault"),
            NavDestinationItem("Profile", ProfileRoute, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
        )
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    DualityTheme(mode = activeMode, darkTheme = isDark) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!isWideScreen) {
                    Column {
                        if (!profile.proUnlocked) {
                            AdMobBannerBar(
                                onRemoveAdsClick = {
                                    viewModel.openPaywall("Remove all ads cleanly and unlock Duality Pro.")
                                }
                            )
                        }
                        NavigationBar {
                            navItems.forEach { item ->
                                val selected = currentDestination?.hasRoute(item.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(item.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = TodayRoute
                        ) {
                            composable<TodayRoute> {
                                HomeFeedScreen(
                                    profile = profile,
                                    activeMode = activeMode,
                                    activePersona = activePersona,
                                    customPersonas = customPersonas,
                                    selectedCategory = selectedCategory,
                                    selectedMedium = selectedMedium,
                                    quotes = quotes,
                                    quoteIndex = quoteIndex,
                                    favoriteIds = favoriteIds,
                                    themePreference = themePref,
                                    aiRewriteState = aiRewriteState,
                                    hasAiAccess = hasAiAccess,
                                    activeAiProviderLabel = activeAiLabel,
                                    onSelectMode = viewModel::selectMode,
                                    onSelectCategory = viewModel::selectCategory,
                                    onSelectMedium = viewModel::selectMedium,
                                    onCycleQuote = viewModel::cycleQuote,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onToggleTheme = {
                                        val next = if (isDark) ThemePreference.LIGHT else ThemePreference.DARK
                                        viewModel.updateThemePreference(next)
                                    },
                                    onStartCampaign = viewModel::startCampaign,
                                    onPublishCommunity = viewModel::publishToCommunity,
                                    onRewriteWithAi = viewModel::rewriteQuoteWithAi,
                                    onSaveAiRewrite = viewModel::saveAiRewriteToVault,
                                    onPublishAiRewrite = viewModel::publishAiRewriteToCommunity,
                                    onResetAiState = viewModel::resetAiRewriteState,
                                    onOpenAiKeys = { showAiKeysSheet = true },
                                    onOpenPaywall = viewModel::openPaywall,
                                    onNotify = viewModel::emitMessage
                                )
                            }

                            composable<CommunityRoute> {
                                CommunityScreen(
                                    currentUserId = currentUserId,
                                    postsState = communityPostsState,
                                    likedPostIds = likedPostIds,
                                    favoriteIds = favoriteIds,
                                    comments = comments,
                                    isPro = profile.proUnlocked,
                                    activeMode = activeMode,
                                    currentFeaturedQuote = quotes.getOrNull(quoteIndex) ?: quotes.firstOrNull(),
                                    onToggleLike = viewModel::toggleLike,
                                    onToggleSave = viewModel::toggleFavorite,
                                    onPublishQuote = viewModel::publishToCommunity,
                                    onClonePersona = viewModel::clonePersonaFromCommunityPost,
                                    onOpenComments = viewModel::observeCommentsForPost,
                                    onCloseComments = viewModel::stopObservingComments,
                                    onAddComment = viewModel::addComment,
                                    onDeletePost = viewModel::deleteCommunityPost,
                                    onOpenPaywall = viewModel::openPaywall,
                                    onNotify = viewModel::emitMessage
                                )
                            }

                            composable<VaultRoute> {
                                VaultAndCampaignsScreen(
                                    profile = profile,
                                    favorites = favorites,
                                    customQuotes = customQuotes,
                                    campaigns = campaigns,
                                    recentCheckIns = checkIns,
                                    calendarBlocks = calendarBlocks,
                                    healthSnapshot = healthSnapshot,
                                    activeMode = activeMode,
                                    onRemoveFavorite = viewModel::toggleFavorite,
                                    onAddCustomQuote = viewModel::addCustomQuote,
                                    onDeleteCustomQuote = viewModel::deleteCustomQuote,
                                    onToggleCampaignActive = viewModel::toggleCampaignActive,
                                    onLogCheckIn = { camp -> viewModel.recordCampaignCheckIn(camp) },
                                    onDeleteCampaign = viewModel::deleteCampaign,
                                    onTriggerSmartNotification = viewModel::triggerSmartNotificationNow,
                                    onRefreshCalendar = viewModel::refreshCalendarBlocks,
                                    onRefreshHealth = viewModel::refreshHealthSnapshot,
                                    onManualWellnessCheckIn = viewModel::applyManualWellnessCheckIn,
                                    onOpenPaywall = viewModel::openPaywall,
                                    onNotify = viewModel::emitMessage
                                )
                            }

                            composable<ProfileRoute> {
                                ProfileAndPaywallScreen(
                                    profile = profile,
                                    activePersona = activePersona,
                                    customPersonas = customPersonas,
                                    themePreference = themePref,
                                    hasAiAccess = hasAiAccess,
                                    selectedAiProvider = selectedAiProvider,
                                    providerSummaries = providerSummaries,
                                    onUpdateTheme = viewModel::updateThemePreference,
                                    onUpdateBuiltInPersona = viewModel::updatePersonaTuning,
                                    onUpdateActiveTuning = viewModel::updateActivePersonaTuning,
                                    onActivateCustomPersona = viewModel::activateCustomPersona,
                                    onOpenPersonaBuilder = { personaToEdit ->
                                        viewModel.resetPersonaDraftState()
                                        editingPersona = personaToEdit
                                        showPersonaBuilder = true
                                    },
                                    onDeleteCustomPersona = viewModel::deleteCustomPersona,
                                    onOpenAiKeys = { showAiKeysSheet = true },
                                    onOpenPaywall = viewModel::openPaywall,
                                    onSignOut = {
                                        signOutUser(
                                            credentialManager = credentialManager,
                                            scope = scope
                                        )
                                    }
                                )
                            }
                        }
                    }

                    if (isWideScreen && !profile.proUnlocked) {
                        AdMobBannerBar(
                            onRemoveAdsClick = {
                                viewModel.openPaywall("Remove all ads cleanly and unlock Duality Pro.")
                            }
                        )
                    }
                }
            }
        }

        if (showPaywall) {
            PaywallSheet(
                reason = paywallReason,
                offerState = pricingOfferState,
                onDismiss = viewModel::dismissPaywall,
                onSelectPlan = viewModel::upgradeToPro,
                onOpenAiKeys = { showAiKeysSheet = true }
            )
        }

        if (showAiKeysSheet) {
            AiProviderKeysSheet(
                isPro = profile.proUnlocked,
                selectedProvider = selectedAiProvider,
                providerSummaries = providerSummaries,
                keyValidationState = keyValidationState,
                onSelectProvider = viewModel::selectAiProvider,
                onValidateAndSaveKey = viewModel::validateAndSaveApiKey,
                onRemoveKey = viewModel::removeApiKey,
                onOpenPaywall = { reason ->
                    showAiKeysSheet = false
                    viewModel.openPaywall(reason)
                },
                onDismiss = {
                    viewModel.resetKeyValidationState()
                    showAiKeysSheet = false
                }
            )
        }

        if (showPersonaBuilder) {
            PersonaBuilderSheet(
                existingPersona = editingPersona,
                initialMode = activeMode,
                hasAiAccess = hasAiAccess,
                draftState = personaDraftState,
                onAutogenerate = viewModel::autogeneratePersonaDraft,
                onSavePersona = viewModel::saveCustomPersona,
                onResetDraftState = viewModel::resetPersonaDraftState,
                onOpenAiKeys = {
                    showPersonaBuilder = false
                    showAiKeysSheet = true
                },
                onOpenPaywall = { reason ->
                    showPersonaBuilder = false
                    viewModel.openPaywall(reason)
                },
                onDismiss = {
                    viewModel.resetPersonaDraftState()
                    editingPersona = null
                    showPersonaBuilder = false
                }
            )
        }
    }
}
