package com.wanderwildwood.mizumori.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TapCountTest {
    private fun taps(counter: TapCount, times: List<Long>) = times.map { counter.tap(it) }

    @Test fun `the seventh quick tap counts`() {
        val r = taps(TapCount(), (0L until 7L).map { it * 300 })
        assertEquals(List(6) { false } + true, r)
    }

    @Test fun `six taps do nothing`() {
        assertFalse(taps(TapCount(), (0L until 6L).map { it * 300 }).any { it })
    }

    @Test fun `a long pause starts the count again`() {
        val c = TapCount()
        taps(c, (0L until 6L).map { it * 300 })
        assertFalse(c.tap(1_500 + 1_000))
        assertFalse(taps(c, (1L until 6L).map { 2_500 + it * 300 }).any { it })
        assertTrue(c.tap(2_500 + 6 * 300))
    }

    @Test fun `after it counts, the next run starts from one`() {
        val c = TapCount()
        taps(c, (0L until 7L).map { it * 300 })
        val next = taps(c, (7L until 14L).map { it * 300 })
        assertEquals(List(6) { false } + true, next)
    }

    @Test fun `a gap of exactly the limit still counts as in a row`() {
        assertTrue(taps(TapCount(needed = 2, gapMillis = 700), listOf(0L, 700L)).last())
        assertFalse(taps(TapCount(needed = 2, gapMillis = 700), listOf(0L, 701L)).last())
    }
}
