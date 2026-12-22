package com.movtery.zalithlauncher.ui.activities

/** A window preference only. Never change game timing, VSync or resolution. */
internal enum class GameDisplayPolicy {
    SYSTEM, SIXTY, MAXIMUM;

    fun accepts(hz: Float) = when (this) {
        SYSTEM -> false
        SIXTY -> hz in 59.9f..60.1f
        MAXIMUM -> hz > 0f
    }

    companion object {
        fun choose(active: Boolean, maximum: Boolean, sixty: Boolean, severe: Boolean) = when {
            !active -> SYSTEM
            maximum && !severe -> MAXIMUM
            sixty -> SIXTY
            else -> SYSTEM
        }
    }
}
