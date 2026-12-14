package com.majid.appblocker.enforcement

import com.majid.appblocker.domain.model.EnforcementDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BlockDecisionMessageMapperTest {

    @Test
    fun `returns null for Allow decision`() {
        assertNull(BlockDecisionMessageMapper.toPayload(EnforcementDecision.Allow))
    }

    @Test
    fun `maps BlockAppLaunch to clear user payload`() {
        val payload = BlockDecisionMessageMapper.toPayload(
            EnforcementDecision.BlockAppLaunch("Instagram", "com.instagram.android"),
        )
        assertNotNull(payload)
        assertEquals("App Blocked", payload!!.title)
        assertEquals("Instagram", payload.targetName)
    }

    @Test
    fun `maps BlockAppInstallation to clear user payload`() {
        val payload = BlockDecisionMessageMapper.toPayload(
            EnforcementDecision.BlockAppInstallation("TikTok", "com.android.vending"),
        )
        assertNotNull(payload)
        assertEquals("Installation Blocked", payload!!.title)
        assertEquals("TikTok", payload.targetName)
    }
}
