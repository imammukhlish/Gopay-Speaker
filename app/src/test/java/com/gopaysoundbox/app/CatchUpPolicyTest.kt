package com.gopaysoundbox.app

import com.gopaysoundbox.app.core.CatchUpPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatchUpPolicyTest {

    @Test
    fun `returns false on first-ever setup with zero heartbeat`() {
        assertFalse(
            CatchUpPolicy.shouldCatchUp(
                postTimeMs = 1_000_000L,
                lastHeartbeatMs = 0L,
                nowMs = 1_005_000L
            )
        )
    }

    @Test
    fun `catches up notification posted during brief service downtime`() {
        val lastHeartbeat = 1_000_000L
        val postedDuringDowntime = 1_120_000L // 2 minutes after last heartbeat
        val reconnectedAt = 1_180_000L // 3 minutes after last heartbeat
        assertTrue(
            CatchUpPolicy.shouldCatchUp(
                postTimeMs = postedDuringDowntime,
                lastHeartbeatMs = lastHeartbeat,
                nowMs = reconnectedAt
            )
        )
    }

    @Test
    fun `includes 60 second overlap before last heartbeat`() {
        val lastHeartbeat = 1_000_000L
        val postedJustBeforeKill = 955_000L // 45s before last heartbeat
        val reconnectedAt = 1_020_000L
        assertTrue(
            CatchUpPolicy.shouldCatchUp(
                postTimeMs = postedJustBeforeKill,
                lastHeartbeatMs = lastHeartbeat,
                nowMs = reconnectedAt
            )
        )
    }

    @Test
    fun `ignores notifications older than 15 minute catch-up window`() {
        val now = 2_000_000L
        val tooOld = now - (16 * 60 * 1000L)
        assertFalse(
            CatchUpPolicy.shouldCatchUp(
                postTimeMs = tooOld,
                lastHeartbeatMs = tooOld - 10_000L,
                nowMs = now
            )
        )
    }
}
