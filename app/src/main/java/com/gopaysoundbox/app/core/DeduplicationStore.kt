package com.gopaysoundbox.app.core

/**
 * Thread-safe bounded ring buffer for deduplicating notifications across service rebinds
 * and rapid notification updates.
 */
class DeduplicationStore(
    private val maxEntries: Int = 150,
    private val rapidWindowMs: Long = 3_000L,
    initialKeys: List<String> = emptyList(),
    private val onKeysChanged: ((List<String>) -> Unit)? = null
) {
    private val lock = Any()
    private val seenKeys = ArrayDeque<String>()
    private val seenKeySet = HashSet<String>()
    private val recentIdAmounts = HashMap<Pair<Int, Long>, Long>()

    init {
        initialKeys.takeLast(maxEntries).forEach { key ->
            if (seenKeySet.add(key)) {
                seenKeys.addLast(key)
            }
        }
    }

    fun shouldProcess(
        notificationKey: String,
        whenTime: Long,
        notificationId: Int,
        amount: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val primaryKey = "$notificationKey|$whenTime"
        val rapidKey = notificationId to amount

        val snapshot: List<String>
        synchronized(lock) {
            if (seenKeySet.contains(primaryKey)) {
                return false
            }

            // Prune expired entries from rapid-update map
            val iterator = recentIdAmounts.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (nowMs - entry.value > rapidWindowMs) {
                    iterator.remove()
                }
            }

            val lastSeenAt = recentIdAmounts[rapidKey]
            if (lastSeenAt != null && (nowMs - lastSeenAt) <= rapidWindowMs) {
                return false
            }

            seenKeys.addLast(primaryKey)
            seenKeySet.add(primaryKey)
            while (seenKeys.size > maxEntries) {
                val removed = seenKeys.removeFirst()
                seenKeySet.remove(removed)
            }

            recentIdAmounts[rapidKey] = nowMs
            snapshot = seenKeys.toList()
        }

        onKeysChanged?.invoke(snapshot)
        return true
    }

    fun clear() {
        synchronized(lock) {
            seenKeys.clear()
            seenKeySet.clear()
            recentIdAmounts.clear()
        }
        onKeysChanged?.invoke(emptyList())
    }
}
