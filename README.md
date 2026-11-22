<div align="center">

<img src="app/src/main/res/drawable/img_duality_icon_fg.jpg" alt="Duality App Icon" width="128" style="border-radius: 28px;" />

# DUALITY

### *Two sides of discipline. One minimalist quote & habit-campaign engine.*

<p>
  <strong>Switch seamlessly between calm Hero clarity and sharp Villain execution — with offline quote vaults, AI voice rewriting, Studio-grade share cards, interactive Glance widgets, Calendar &amp; Health Connect triggers, and a real-time community feed.</strong>
</p>

<p>
  <img src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Min%20SDK-24-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Min SDK 24" />
  <img src="https://img.shields.io/badge/Target%20SDK-36-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Target SDK 36" />
  <img src="https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore%20%7C%20AI%20Logic-FFCA28?style=for-the-badge&logo=firebase&logoColor=black" alt="Firebase" />
  <img src="https://img.shields.io/badge/Room-2.7.0-0F9D58?style=for-the-badge&logo=sqlite&logoColor=white" alt="Room" />
  <img src="https://img.shields.io/badge/Glance-Widgets-0175C2?style=for-the-badge&logo=android&logoColor=white" alt="Glance Widgets" />
  <img src="https://img.shields.io/badge/AdMob-25.5.0-EA4335?style=for-the-badge&logo=googleadmob&logoColor=white" alt="Google AdMob" />
</p>

<p>
  <a href="#-the-duality-philosophy">Duality Modes</a> •
  <a href="#-key-features">Key Features</a> •
  <a href="#-ai-providers--byok-vault">AI &amp; BYOK</a> •
  <a href="#-architecture">Architecture</a> •
  <a href="#-getting-started">Getting Started</a> •
  <a href="#-testing">Testing</a>
</p>

</div>

---

## 🌓 The Duality Philosophy

Most motivation apps give you one sterile voice. **Duality** adapts to what the moment actually demands—and **remembers your last-used persona independently for each side** so switching modes feels instantaneous and personal.

<table>
  <tr>
    <td width="50%" align="center">
      <img src="app/src/main/res/drawable/img_hero_card_bg.jpg" alt="Hero Mode Aesthetic" width="100%" />
      <h3>⚔️ HERO MODE</h3>
      <p><em>Measured duty, grounded stillness, and resilient accountability.</em></p>
      <p>
        <code>Stoic Commander</code> · <code>Relentless Mentor</code> · <code>Quiet Philosopher</code>
      </p>
    </td>
    <td width="50%" align="center">
      <img src="app/src/main/res/drawable/img_villain_card_bg.jpg" alt="Villain Mode Aesthetic" width="100%" />
      <h3>🖤 VILLAIN MODE</h3>
      <p><em>Zero excuses. Cold leverage, competitive edge, and solitary execution.</em></p>
      <p>
        <code>Cold Pragmatist</code> · <code>Ruthless Rival</code> · <code>Dark Anti-Hero</code>
      </p>
    </td>
  </tr>
</table>

---

## ✨ Key Features

### 📚 Offline-First Room Vault & Curated Library
- **Room Database (`DualityDatabase` v2)**: Local `Quote` entity storing text, author, medium, category (`Focus`, `Mindfulness`, `Productivity`, `Resilience`, plus Pro packs), Hero/Villain persona boolean, saved state, and AI provenance.
- **40+ Copyright-Safe Curated Quotes**: Hand-picked catalog (`CuratedQuoteCatalog`) spanning **Books**, **Movies**, **TV Shows**, **Songs**, and **Philosophy**, alongside your own personal mantras synced to Cloud Firestore.

### 🤖 AI Voice Rewriting, Custom Persona Studio & Cloning
- **Two Paths to AI**:
  - **Included Pro AI**: Powered by **Firebase AI Logic** (`gemini-3.5-flash-lite`) protected by **Firebase App Check**, with response caching and token/rate safeguards for predictable running costs.
  - **Bring-Your-Own-Key (BYOK)**: Connect your personal API key for **Gemini**, **ChatGPT (`gpt-4o-mini`)**, **Claude (`claude-3-5-haiku`)**, or **DeepSeek** (`AiVoiceRepository`).
- **Hardware-Backed Key Vault**: User API keys are encrypted locally on-device via **Android KeyStore AES-256-GCM** (`ApiKeyVault`)—never stored in plaintext or pushed to the cloud.
- **Custom Persona Builder**: Provide a persona title and Hero/Villain side—AI auto-drafts the tone description, system directive, signature style, sample quote, category, and intensity for you to review and edit (or author manually from scratch).
- **Pro AI Persona Cloning**: Spot an AI-crafted voice you love in the Community Feed? Clone its persona configuration straight into your account in one tap.

### 🎨 Studio-Grade Quote Cards & Social Sharing
- Export high-resolution quote cards ready for any platform via `CardShareRenderer` and `FileProvider`.
- **6 Curated Templates**: `Minimal Obsidian`, `Minimal Alabaster`, `Champagne Marble` *(Pro)*, `Crimson Rim` *(Pro)*, `Brutalist Mono` *(Pro)*, and `Editorial Split` *(Pro)*.
- **Aspect Ratios**: `1:1 Square`, `4:5 Carousel` *(Pro)*, and `9:16 Story` *(Pro)*, plus watermark removal on Pro.

### ⏱️ Habit Campaigns, Google Calendar & Health Connect Sync
- **"Remind me this one quote throughout this period"**: Schedule multi-day quote repetition loops backed by **WorkManager** (`CampaignWorker`) and rich notifications (`CampaignNotificationManager`).
- **Context-Aware Pro Triggers**:
  - **Calendar Integration (`CalendarSyncManager`)**: Automatically surface a sharp quote right before high-stakes calendar blocks and deep-work sessions.
  - **Health Connect Integration (`HealthSyncManager`)**: Reads sleep and step metrics to serve calmer Focus/Mindfulness lines on low-recovery days or sharper Villain nudges when movement goals lag.
  - **Custom Cadence & Quiet Hours**: Unlimited concurrent campaigns, weekdays-only schedules, and Do-Not-Disturb windows.

### 📱 Interactive Jetpack Glance Home-Screen Widgets
- **`DailyQuoteWidget`**: Displays your active quote with interactive **Next** cycling and bi-directional **Save / Unsave** bookmarking directly from the home screen.
- **`CampaignQuoteWidget`**: Multi-campaign progress widget horizontally resizable down to **`2×2`**, featuring clean responsive typography and tap-to-cycle campaign switching.

### 🌐 Real-Time Community Feed
- Publish formatted quote cards directly to **Cloud Firestore**, react with likes, and leave comments.
- Sort by **Recent** or **Most Popular**, and filter dynamically by **Hero / Villain**, **Category**, and **Source Medium**.

### 💰 Google AdMob & Transparent Pro Paywall
- **Non-Intrusive AdMob Adaptive Banner (`AdMobBannerBar`)**: Anchored adaptive banner at the bottom of the screen on the Free tier with lifecycle-aware `AdView` management and a one-tap **Remove Ads** CTA.
- **Honest Pricing & Hesitation Engine (`PricingOfferEngine`)**: Transparent breakdown of infrastructure costs (Gemini AI pool, Firebase Sync, Google Play fee/registry, ongoing maintenance) alongside adaptive time-boxed offers (`MOMENTUM_25`, `COMMITMENT_40`) and instant ad removal upon upgrading to Pro.

---

## 🛠 Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Language & UI** | Kotlin `2.4.21`, Jetpack Compose, Material Design 3, Navigation Compose (`kotlinx.serialization`) |
| **State & Async** | MVVM, `ViewModel`, `StateFlow`, Kotlin Coroutines & Flow |
| **Local Storage** | Room `2.7.0` (KSP), DataStore Preferences `1.1.7`, Android KeyStore (AES-256-GCM) |
| **Cloud & Auth** | Firebase Auth + Jetpack Credential Manager (Google Sign-In), Cloud Firestore, Firebase App Check |
| **Generative AI** | Firebase AI Logic (`gemini-3.5-flash-lite`) + OkHttp BYOK Clients (Gemini, OpenAI, Anthropic, DeepSeek) |
| **System & Widgets** | Jetpack Glance `1.1.1`, WorkManager `2.10.0`, Health Connect `1.1.0`, Android Calendar Provider |
| **Monetization** | Google Mobile Ads SDK (`play-services-ads` `25.5.0`), Secrets Gradle Plugin `2.0.1` |
| **Testing** | JUnit 4, Robolectric `4.16.1`, Coroutines Test |

---

## 🏗 Architecture

```mermaid
flowchart TB
    UI["Jetpack Compose UI (Material 3)<br/>HomeFeed · Community · Vault · Studio · Profile/Paywall"]
    Widgets["Jetpack Glance Widgets<br/>DailyQuoteWidget · CampaignQuoteWidget"]
    VM["DualityViewModel (StateFlow / MVVM)"]

    subgraph Domain["Domain Layer"]
        Models["DualityModels"]
        Pricing["PricingOfferEngine"]
    end

    subgraph Data["Data & Integrations Layer"]
        Room["DualityDatabase (Room v2)<br/>+ CuratedQuoteCatalog"]
        Firestore["DualityRepository<br/>+ AuthManager & AppCheck"]
        AI["AiVoiceRepository<br/>(Firebase AI + BYOK)"]
        Vault["ApiKeyVault<br/>(KeyStore AES-256-GCM)"]
        System["CampaignWorker · CalendarSync<br/>HealthSync · CardShareRenderer"]
        Ads["AdMobController<br/>+ AdMobBannerBar"]
    end

    UI --> VM
    Widgets --> Room
    VM --> Domain
    VM --> Data
    AI --> Vault
    System --> Room
```

### Repository Structure

```text
├── .env.example                                  # Default test AdMob secret placeholders
├── firestore.rules                               # Zero-trust Firestore security rules
├── firebase-blueprint.json                       # Schema & rules blueprint
├── gradle/libs.versions.toml                     # Centralized version catalog
└── app/src/main/
    ├── AndroidManifest.xml                       # Permissions, Glance receivers, Health Connect, AdMob ID
    └── java/com/example/
        ├── MainActivity.kt                       # Edge-to-edge host, Navigation Compose, AdMob init
        ├── domain/
        │   ├── model/DualityModels.kt            # Personas, categories, mediums, card templates
        │   └── pricing/PricingOfferEngine.kt     # Cost transparency & hesitation offer logic
        ├── data/
        │   ├── firebase/
        │   │   ├── AiVoiceRepository.kt          # Pro Gemini + BYOK (Gemini/OpenAI/Claude/DeepSeek)
        │   │   ├── AppCheckConfig.kt             # Play Integrity / Debug App Check setup
        │   │   ├── AuthManager.kt                # Credential Manager Google Sign-In
        │   │   ├── DualityRepository.kt          # Firestore profiles, feed, campaigns, clones
        │   │   └── FirestoreErrorHandler.kt      # Resilient permission & network mapping
        │   ├── integrations/
        │   │   ├── AdMobController.kt            # MobileAds init & BuildConfig secret resolution
        │   │   ├── CalendarSyncManager.kt        # Pre-event motivation triggers
        │   │   ├── CampaignNotificationManager.kt# Rich habit reminder notifications
        │   │   ├── CampaignWorker.kt             # Background WorkManager campaign scheduler
        │   │   ├── CardShareRenderer.kt          # Bitmap studio card rendering & sharing
        │   │   └── HealthSyncManager.kt          # Health Connect steps & sleep tone adaptation
        │   └── local/
        │       ├── ApiKeyVault.kt                # Hardware-backed AES-256-GCM BYOK vault
        │       ├── CuratedQuoteCatalog.kt        # 40+ copyright-safe multi-medium quotes
        │       ├── DualityDatabase.kt            # Room Quote entity, DAO, and database v2
        │       └── WidgetStateStore.kt           # Shared state backing home-screen widgets
        ├── widget/
        │   ├── DailyQuoteWidget.kt               # Interactive daily quote Glance widget
        │   └── CampaignQuoteWidget.kt            # Min 2x2 multi-campaign Glance widget
        └── ui/
            ├── DualityViewModel.kt               # Central unidirectional UI state & actions
            ├── components/
            │   ├── AdMobBannerBar.kt             # Lifecycle-aware adaptive banner composable
            │   └── QuoteCardVisual.kt            # Animated Hero/Villain toggle & quote cards
            ├── screens/
            │   ├── AuthScreen.kt                 # Google Sign-In onboarding
            │   ├── HomeFeedScreen.kt             # Daily dual-mode feed & quick actions
            │   ├── CommunityScreen.kt            # Social feed, likes, comments & AI cloning
            │   ├── VaultAndCampaignsScreen.kt    # Saved vault, custom mantras & habit campaigns
            │   ├── PersonaAndAiSheets.kt         # Persona studio, AI rewriter & BYOK key settings
            │   ├── StudioCardSheet.kt            # Visual card customizer & exporter
            │   └── ProfileAndPaywallScreen.kt    # Sync status, permissions & Pro upgrade paywall
            └── theme/                            # Material 3 color schemes, typography & shapes
```

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio** (Meerkat / Narwhal or newer with AGP `9.1.1`)
- **JDK 11+**
- **Android SDK 36** (`minSdk = 24`, `targetSdk = 36`)

### 1. Clone the Repository
```bash
git clone <your-repo-url>
cd duality
```

### 2. Configure Firebase
1. Place your Firebase project's `google-services.json` inside `app/`.
2. Enable **Google Sign-In** in Firebase Authentication, **Cloud Firestore**, and **Firebase AI Logic** (+ **App Check**).
3. Deploy the security rules included at the repo root:
   ```bash
   firebase deploy --only firestore:rules
   ```

### 3. Configure AdMob Secrets
This project uses the **Secrets Gradle Plugin** backed by `.env` (falling back to Google's official test AdMob IDs in `.env.example` for safe local debug builds).

Create a `.env` file in the project root (or set these keys in your CI / AI Studio Secrets panel):
```env
ADMOB_APP_ID=ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy
ADMOB_BANNER_AD_ID=ca-app-pub-xxxxxxxxxxxxxxxx/zzzzzzzzzz
```
> **Note:** Never commit `.env` or `google-services.json` containing production credentials to a public repository if you want to keep publisher IDs private.

### 4. Build & Run
```bash
# Build Debug APK
./gradlew assembleDebug

# Install on a connected device or emulator
./gradlew installDebug
```

---

## 🧪 Testing

Duality includes JVM unit tests (`ExampleUnitTest`) covering pricing logic, curated catalog coverage, and AdMob configuration, plus **Robolectric** tests (`ExampleRobolectricTest`).

```bash
# Run unit & Robolectric test suite
./gradlew :app:testDebugUnitTest

# Validate Firestore security rules locally (requires Firebase Emulator Suite)
node --test firestore.test.js
```

---

<div align="center">

**Built with Kotlin, Jetpack Compose, and ruthless attention to craft.**

*Choose your voice. Own your habits.*

</div>
