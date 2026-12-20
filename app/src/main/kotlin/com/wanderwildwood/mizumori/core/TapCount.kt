package com.wanderwildwood.mizumori.core

/**
 * Counts quick taps in a row and says when the [needed]th lands.
 *
 * A tap more than [gapMillis] after the one before starts the count again, so a few
 * stray touches spread over a minute never add up to anything. The count starts over
 * after it is reached, so the next run of taps counts from one.
 */
class TapCount(private val needed: Int = 7, private val gapMillis: Long = 700L) {
    private var count = 0
    private var last = Long.MIN_VALUE

    /** One tap at [now] (milliseconds, any monotonic clock); true when it is the [needed]th in a row. */
    fun tap(now: Long): Boolean {
        count = if (last != Long.MIN_VALUE && now - last <= gapMillis) count + 1 else 1
        last = now
        if (count < needed) return false
        count = 0
        last = Long.MIN_VALUE
        return true
    }
}
