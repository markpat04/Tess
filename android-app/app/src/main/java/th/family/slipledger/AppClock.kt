package th.family.slipledger

import java.time.Clock

/** Clock read by the UI for "today". Tests replace it to render deterministic dates. */
object AppClock {
    @Volatile var clock: Clock = Clock.systemDefaultZone()
}
