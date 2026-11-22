package com.example.domain.pricing

import com.example.domain.model.PlanTier

enum class OfferTier {
    STANDARD,
    MOMENTUM_25,
    COMMITMENT_40
}

data class PlanOfferOption(
    val tier: PlanTier,
    val title: String,
    val regularPriceLabel: String,
    val offerPriceLabel: String,
    val badge: String,
    val subtext: String,
    val isDiscounted: Boolean
)

data class CostBreakdownItem(
    val label: String,
    val detail: String,
    val share: String
)

data class PricingOfferState(
    val offerTier: OfferTier,
    val bannerTitle: String?,
    val bannerSubtitle: String?,
    val remainingHours: Int?,
    val plans: List<PlanOfferOption>,
    val costBreakdown: List<CostBreakdownItem>
)

/**
 * Computes transparent straight pricing anchored on actual infrastructure costs
 * (Firebase Auth/Firestore/App Check, Gemini Flash-Lite inference, Play Store 15% + $25 reg,
 * and ongoing maintenance) plus adaptive offers for hesitant users.
 */
object PricingOfferEngine {

    private val baseCostBreakdown = listOf(
        CostBreakdownItem(
            label = "Gemini Included AI & Fair-Use Pool",
            detail = "Runs on Gemini Flash-Lite with token caps & smart caching so monthly AI stays predictable.",
            share = "~28%"
        ),
        CostBreakdownItem(
            label = "Firebase Cloud Sync & Community",
            detail = "Real-time Firestore sync, App Check attestation, and Google Sign-In across devices.",
            share = "~18%"
        ),
        CostBreakdownItem(
            label = "Google Play Fee & Registry",
            detail = "15% Google Play service fee + developer registry & compliance upkeep.",
            share = "~16%"
        ),
        CostBreakdownItem(
            label = "Maintenance & New Packs",
            detail = "Ongoing Android OS, Glance widget, Health Connect updates, and curated quote packs.",
            share = "~38%"
        )
    )

    fun buildOfferState(
        dismissCount: Int,
        proGateHitCount: Int,
        offerDeadlineMillis: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ): PricingOfferState {
        val offerTier = when {
            dismissCount >= 4 || (dismissCount >= 3 && proGateHitCount >= 5) -> OfferTier.COMMITMENT_40
            dismissCount >= 2 || proGateHitCount >= 3 -> OfferTier.MOMENTUM_25
            else -> OfferTier.STANDARD
        }

        val remainingHours = if (offerTier != OfferTier.STANDARD && offerDeadlineMillis != null && offerDeadlineMillis > nowMillis) {
            (((offerDeadlineMillis - nowMillis) / 3_600_000L).toInt()).coerceIn(1, 48)
        } else if (offerTier != OfferTier.STANDARD) {
            24
        } else null

        val plans = when (offerTier) {
            OfferTier.STANDARD -> listOf(
                PlanOfferOption(
                    tier = PlanTier.MONTHLY,
                    title = "Monthly",
                    regularPriceLabel = "$4.99 / mo",
                    offerPriceLabel = "$4.99 / mo",
                    badge = "FLEXIBLE",
                    subtext = "Included Gemini AI + Cloud Sync",
                    isDiscounted = false
                ),
                PlanOfferOption(
                    tier = PlanTier.ANNUAL,
                    title = "Annual",
                    regularPriceLabel = "$29.99 / yr",
                    offerPriceLabel = "$29.99 / yr",
                    badge = "BEST VALUE • $2.50/mo",
                    subtext = "Save 50% vs Monthly • Full AI",
                    isDiscounted = false
                ),
                PlanOfferOption(
                    tier = PlanTier.LIFETIME,
                    title = "Lifetime",
                    regularPriceLabel = "$69.99 once",
                    offerPriceLabel = "$69.99 once",
                    badge = "OWN FOREVER",
                    subtext = "Zero ads forever + Studio + BYOK",
                    isDiscounted = false
                )
            )

            OfferTier.MOMENTUM_25 -> listOf(
                PlanOfferOption(
                    tier = PlanTier.MONTHLY,
                    title = "Monthly",
                    regularPriceLabel = "$4.99 / mo",
                    offerPriceLabel = "$3.99 / mo",
                    badge = "20% OFF",
                    subtext = "First 3 months at $3.99/mo",
                    isDiscounted = true
                ),
                PlanOfferOption(
                    tier = PlanTier.ANNUAL,
                    title = "Annual",
                    regularPriceLabel = "$29.99 / yr",
                    offerPriceLabel = "$22.49 / yr",
                    badge = "25% MOMENTUM OFFER",
                    subtext = "$1.87/mo first year • Full AI",
                    isDiscounted = true
                ),
                PlanOfferOption(
                    tier = PlanTier.LIFETIME,
                    title = "Lifetime",
                    regularPriceLabel = "$69.99",
                    offerPriceLabel = "$54.99 once",
                    badge = "$15 OFF",
                    subtext = "One-time sustainable unlock",
                    isDiscounted = true
                )
            )

            OfferTier.COMMITMENT_40 -> listOf(
                PlanOfferOption(
                    tier = PlanTier.MONTHLY,
                    title = "Monthly",
                    regularPriceLabel = "$4.99 / mo",
                    offerPriceLabel = "$3.49 / mo",
                    badge = "30% OFF",
                    subtext = "Low-friction monthly start",
                    isDiscounted = true
                ),
                PlanOfferOption(
                    tier = PlanTier.ANNUAL,
                    title = "Annual",
                    regularPriceLabel = "$29.99 / yr",
                    offerPriceLabel = "$17.99 / yr",
                    badge = "40% OFF + 7D TRIAL",
                    subtext = "$1.50/mo • Try free for 7 days",
                    isDiscounted = true
                ),
                PlanOfferOption(
                    tier = PlanTier.LIFETIME,
                    title = "Lifetime",
                    regularPriceLabel = "$69.99",
                    offerPriceLabel = "$44.99 once",
                    badge = "FINAL PASS",
                    subtext = "Permanent unlock + future packs",
                    isDiscounted = true
                )
            )
        }

        val (bannerTitle, bannerSubtitle) = when (offerTier) {
            OfferTier.STANDARD -> null to null
            OfferTier.MOMENTUM_25 ->
                "Still deciding? 25% Momentum Offer unlocked" to
                    "Lock in Pro for ${remainingHours ?: 24}h at $22.49/yr — or use your own API key free anytime."
            OfferTier.COMMITMENT_40 ->
                "Final Commitment Offer: 40% Off + 7-Day Free Trial" to
                    "Expires in ${remainingHours ?: 24}h. Covers cloud & AI costs sustainably without locking you into ads."
        }

        return PricingOfferState(
            offerTier = offerTier,
            bannerTitle = bannerTitle,
            bannerSubtitle = bannerSubtitle,
            remainingHours = remainingHours,
            plans = plans,
            costBreakdown = baseCostBreakdown
        )
    }
}
