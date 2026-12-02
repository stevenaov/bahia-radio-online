package com.bahiaradio.online.player

/**
 * Tracks transitions in the public `/sonando` `locutor` field so the app notifies
 * listeners when a live host enters the booth (or hands over to another host)
 * without spamming repeated notifications on brief API hiccups or initial app launch.
 */
class LiveDjTransitionTracker(
    private val absencePollsBeforeReset: Int = 6,
) {
    private var initialized = false
    private var activeNormalizedDj: String? = null
    private var consecutiveEmptyPolls = 0

    /**
     * Feeds the latest polled `locutor` value.
     *
     * @return The clean display name of the live host when a notification should be posted,
     * or `null` when no notification is warranted.
     */
    fun onPolledDjName(rawDjName: String): String? {
        val clean = rawDjName.trim()
        val normalized = clean.lowercase()

        if (!initialized) {
            initialized = true
            if (clean.isNotEmpty()) {
                activeNormalizedDj = normalized
            }
            return null
        }

        if (clean.isEmpty()) {
            if (activeNormalizedDj != null) {
                consecutiveEmptyPolls++
                if (consecutiveEmptyPolls >= absencePollsBeforeReset) {
                    activeNormalizedDj = null
                    consecutiveEmptyPolls = 0
                }
            }
            return null
        }

        consecutiveEmptyPolls = 0
        if (normalized == activeNormalizedDj) {
            return null
        }

        activeNormalizedDj = normalized
        return clean
    }
}
