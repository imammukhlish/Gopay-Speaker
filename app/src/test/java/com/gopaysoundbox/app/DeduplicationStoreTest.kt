package com.gopaysoundbox.app

import com.gopaysoundbox.app.core.DeduplicationStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeduplicationStoreTest {

    @Test
    fun `blocks exact duplicate key and whenTime`() {
        val store = DeduplicationStore()
        val first = store.shouldProcess("0|com.gojek.gopaymerchant|279|null|10445", 1000L, 279, 50_000L, 10_000L)
        val second = store.shouldProcess("0|com.gojek.gopaymerchant|279|null|10445", 1000L, 279, 50_000L, 20_000L)

        assertTrue(first)
        assertFalse(second)
    }

    @Test
    fun `blocks rapid update with same id and amount within 3 seconds`() {
        val store = DeduplicationStore(rapidWindowMs = 3_000L)
        assertTrue(store.shouldProcess("key1", 1000L, 279, 50_000L, 10_000L))
        assertFalse(store.shouldProcess("key2", 1500L, 279, 50_000L, 11_500L))
        // After 3 seconds, a genuinely new notification with a new key/whenTime is allowed
        assertTrue(store.shouldProcess("key3", 5000L, 279, 50_000L, 15_000L))
    }

    @Test
    fun `allows same amount simultaneously if notification keys and ids differ`() {
        val store = DeduplicationStore()
        assertTrue(store.shouldProcess("keyA", 1000L, 279, 15_000L, 10_000L))
        assertTrue(store.shouldProcess("keyB", 1001L, 280, 15_000L, 10_200L))
    }

    @Test
    fun `respects max capacity ring buffer and persists keys`() {
        var persisted: List<String> = emptyList()
        val store = DeduplicationStore(maxEntries = 3, onKeysChanged = { persisted = it })

        assertTrue(store.shouldProcess("k1", 1L, 1, 1000L, 1000L))
        assertTrue(store.shouldProcess("k2", 2L, 2, 2000L, 2000L))
        assertTrue(store.shouldProcess("k3", 3L, 3, 3000L, 3000L))
        assertTrue(store.shouldProcess("k4", 4L, 4, 4000L, 4000L))

        assertTrue(persisted.size == 3)
        // k1 was evicted; k4 is still retained
        assertFalse(store.shouldProcess("k4", 4L, 4, 4000L, 10_000L))
        assertTrue(store.shouldProcess("k1", 1L, 1, 1000L, 10_000L))
    }
}
