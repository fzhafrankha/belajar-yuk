package app.belajaryuk.core

import java.time.Duration
import java.time.Instant

data class ClockReading(val wall: Instant, val elapsedMillis: Long, val bootCount: Int)

data class SessionTiming(val startedAt: ClockReading, val length: Duration)

fun remaining(t: SessionTiming, now: ClockReading): Duration {
    // elapsedMillis ignores clock changes but restarts at boot, so a reboot leaves only the wall clock.
    val used = if (now.bootCount == t.startedAt.bootCount) {
        Duration.ofMillis(now.elapsedMillis - t.startedAt.elapsedMillis)
    } else {
        Duration.between(t.startedAt.wall, now.wall)
    }
    return (t.length - used).coerceIn(Duration.ZERO, t.length)
}
