package com.example

import com.example.data.integrations.AdMobController
import com.example.data.local.CuratedQuoteCatalog
import com.example.domain.model.PlanTier
import com.example.domain.model.QuoteMedium
import com.example.domain.pricing.OfferTier
import com.example.domain.pricing.PricingOfferEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun admobBannerId_resolvesValidUnitFormat() {
        val resolved = AdMobController.resolveBannerAdUnitId()
        assertTrue(AdMobController.isValidBannerUnitId(resolved))
        assertTrue(AdMobController.isValidBannerUnitId(AdMobController.TEST_BANNER_AD_UNIT_ID))
        assertFalse(AdMobController.isValidBannerUnitId("invalid-id"))
    }

    @Test
    fun curatedCatalog_coversAllMediumsAndBothPersonas() {
        val entities = CuratedQuoteCatalog.toRoomEntities()
        assertTrue(entities.size >= 35)
        assertTrue(entities.any { it.isHero })
        assertTrue(entities.any { !it.isHero })

        val mediums = CuratedQuoteCatalog.quotes.map { it.medium }.toSet()
        assertTrue(mediums.contains(QuoteMedium.BOOK))
        assertTrue(mediums.contains(QuoteMedium.MOVIE))
        assertTrue(mediums.contains(QuoteMedium.TV_SHOW))
        assertTrue(mediums.contains(QuoteMedium.SONG))
        assertTrue(mediums.contains(QuoteMedium.PHILOSOPHY))
    }

    @Test
    fun pricingOfferEngine_scalesForHesitantUsers() {
        val standard = PricingOfferEngine.buildOfferState(
            dismissCount = 0,
            proGateHitCount = 1,
            offerDeadlineMillis = null
        )
        assertEquals(OfferTier.STANDARD, standard.offerTier)
        assertEquals(3, standard.plans.size)
        assertTrue(standard.costBreakdown.isNotEmpty())

        val momentum = PricingOfferEngine.buildOfferState(
            dismissCount = 2,
            proGateHitCount = 2,
            offerDeadlineMillis = System.currentTimeMillis() + 3600_000L
        )
        assertEquals(OfferTier.MOMENTUM_25, momentum.offerTier)
        assertEquals("$22.49 / yr", momentum.plans.first { it.tier == PlanTier.ANNUAL }.offerPriceLabel)

        val commitment = PricingOfferEngine.buildOfferState(
            dismissCount = 4,
            proGateHitCount = 5,
            offerDeadlineMillis = System.currentTimeMillis() + 3600_000L
        )
        assertEquals(OfferTier.COMMITMENT_40, commitment.offerTier)
        assertEquals("$17.99 / yr", commitment.plans.first { it.tier == PlanTier.ANNUAL }.offerPriceLabel)
    }
}
