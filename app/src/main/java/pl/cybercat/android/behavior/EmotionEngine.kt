package pl.cybercat.android.behavior

import android.os.SystemClock

/**
 * Priority-aware emotion state.
 *
 * Ambient mood can be replaced by a pet interaction, assistant response,
 * or a direct user action. Expired reactions return to CALM.
 */
enum class EmotionSource(val priority: Int) {
    AMBIENT(0),
    AUTONOMOUS(10),
    PET_INTERACTION(20),
    ASSISTANT(30),
    DIRECT_USER(40)
}

data class ActiveEmotion(
    val emotion: CatEmotion,
    val source: EmotionSource,
    val expiresAtElapsedMs: Long
)

class EmotionEngine(
    private val nowMs: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private var active: ActiveEmotion? = null

    @Synchronized
    fun request(
        emotion: CatEmotion,
        source: EmotionSource,
        durationMs: Long = emotion.defaultDurationMs
    ): Boolean {
        require(durationMs >= 0) { "durationMs must not be negative" }

        val now = nowMs()
        val current = active?.takeIf { it.expiresAtElapsedMs > now }

        if (current != null && current.source.priority > source.priority) {
            return false
        }

        // A zero duration means a persistent state until replaced or cleared.
        val expiry = if (durationMs == 0L) Long.MAX_VALUE else now + durationMs
        active = ActiveEmotion(
            emotion = emotion,
            source = source,
            expiresAtElapsedMs = expiry
        )
        return true
    }

    @Synchronized
    fun current(): CatEmotion {
        val state = active ?: return CatEmotion.CALM
        if (state.expiresAtElapsedMs <= nowMs()) {
            active = null
            return CatEmotion.CALM
        }
        return state.emotion
    }

    @Synchronized
    fun clear() {
        active = null
    }
}
