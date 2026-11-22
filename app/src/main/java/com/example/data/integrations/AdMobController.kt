package com.example.data.integrations

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

object AdMobController {

    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"

    private const val TAG = "AdMobController"

    private val BANNER_SECRET_FIELD_ALIASES = listOf(
        "ADMOB_BANNER_AD_ID",
        "ADMOB_BANNER_AD_UNIT_ID",
        "ADMOB_BANNER_ID",
        "BANNER_AD_UNIT_ID",
        "BANNER_AD_ID",
        "ADMOB_AD_UNIT_ID",
        "AD_MOB_BANNER_ID"
    )

    private val initStarted = AtomicBoolean(false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    fun initialize(context: Context) {
        if (!initStarted.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        scope.launch {
            try {
                MobileAds.initialize(appContext) {
                    _isInitialized.value = true
                }
            } catch (e: Exception) {
                Log.w(TAG, "MobileAds.initialize failed gracefully", e)
                initStarted.set(false)
            }
        }
    }

    /**
     * Resolves the AdMob Banner Ad Unit ID injected into BuildConfig via Secrets Gradle Plugin.
     * Primary key is `ADMOB_BANNER_AD_ID`; if still set to the `.env.example` test default,
     * checks common alternate secret names before falling back to Google's official test banner ID.
     */
    fun resolveBannerAdUnitId(): String {
        val primary = BuildConfig.ADMOB_BANNER_AD_ID.trim()
        if (isValidBannerUnitId(primary) && primary != TEST_BANNER_AD_UNIT_ID) {
            return primary
        }

        for (fieldName in BANNER_SECRET_FIELD_ALIASES) {
            val candidate = readBuildConfigString(fieldName)
            if (!candidate.isNullOrBlank() &&
                isValidBannerUnitId(candidate) &&
                candidate != TEST_BANNER_AD_UNIT_ID
            ) {
                return candidate
            }
        }

        return if (isValidBannerUnitId(primary)) primary else TEST_BANNER_AD_UNIT_ID
    }

    fun isValidBannerUnitId(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.startsWith("ca-app-pub-") && trimmed.contains('/')
    }

    private fun readBuildConfigString(fieldName: String): String? {
        return try {
            val field = BuildConfig::class.java.getField(fieldName)
            (field.get(null) as? String)?.trim()
        } catch (_: Exception) {
            null
        }
    }
}
