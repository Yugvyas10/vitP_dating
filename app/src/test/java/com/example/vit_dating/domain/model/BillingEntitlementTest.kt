package com.example.vit_dating.domain.model

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.data.repository.LocalPreviewBillingRepository
import com.example.vit_dating.data.repository.UnconfiguredBillingRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BillingEntitlementTest {

    @Test
    fun onlyActiveOrGracePeriodVitPlusGrantsPremium() {
        assertTrue(EntitlementInfo(SubscriptionTier.VIT_PLUS, EntitlementStatus.ACTIVE).isVitPlusActive)
        assertTrue(EntitlementInfo(SubscriptionTier.VIT_PLUS, EntitlementStatus.GRACE_PERIOD).isVitPlusActive)
        assertFalse(EntitlementInfo(SubscriptionTier.VIT_PLUS, EntitlementStatus.EXPIRED).isVitPlusActive)
        assertFalse(EntitlementInfo(SubscriptionTier.VIT_PLUS, EntitlementStatus.REVOKED).isVitPlusActive)
        assertFalse(EntitlementInfo(SubscriptionTier.FREE, EntitlementStatus.ACTIVE).isVitPlusActive)
    }

    @Test
    fun localPreviewBillingNeverGrantsFakePremium() = runTest {
        val repo = LocalPreviewBillingRepository()
        assertFalse(repo.entitlement.value.isVitPlusActive)
        val verify = repo.verifyAndPersistPurchase("vit_plus_monthly", "fake-token")
        assertTrue(verify is AppResult.Failure)
        assertFalse(repo.entitlement.value.isVitPlusActive)
    }

    @Test
    fun unconfiguredBillingFailsClosed() = runTest {
        val repo = UnconfiguredBillingRepository()
        assertTrue(repo.refreshEntitlement() is AppResult.Failure)
        assertTrue(repo.verifyAndPersistPurchase("vit_plus_monthly", "token") is AppResult.Failure)
        assertTrue(repo.deleteAccount() is AppResult.Failure)
    }
}
