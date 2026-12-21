package com.locationjoystick.feature.widget.impl

import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.model.ReconnectRunResult
import com.locationjoystick.core.model.ReconnectRunResult.FAILED
import com.locationjoystick.core.model.ReconnectRunResult.GATE_CLOSED
import com.locationjoystick.core.model.ReconnectRunResult.NOT_FOUND
import com.locationjoystick.core.model.ReconnectRunResult.NOT_OFF
import com.locationjoystick.core.model.ReconnectRunResult.PAUSED
import com.locationjoystick.core.model.ReconnectRunResult.RECONNECTED
import org.junit.Assert.assertEquals
import org.junit.Test

class ReconnectFailureStreakTest {
    private fun run(vararg results: ReconnectRunResult): List<Boolean> {
        val streak = ReconnectFailureStreak()
        return results.map(streak::record)
    }

    @Test
    fun `notifies on third failure only`() {
        assertEquals(listOf(false, false, true, false), run(FAILED, FAILED, FAILED, FAILED))
    }

    @Test
    fun `not off re-arms`() {
        assertEquals(
            listOf(false, false, true, false, false, false, true),
            run(FAILED, FAILED, FAILED, NOT_OFF, FAILED, FAILED, FAILED),
        )
    }

    @Test
    fun `reset re-arms both streaks`() {
        val failures = ReconnectFailureStreak()
        repeat(4) { failures.record(FAILED) }
        failures.reset()
        assertEquals(listOf(false, false, true, false), List(4) { failures.record(FAILED) })
        var clock = 0L
        val misses = ReconnectNotFoundStreak { clock }
        val threshold = AppConstants.ReconnectTapConstants.NOT_FOUND_NOTIFY_MS
        misses.record(NOT_FOUND)
        clock = threshold
        assertEquals(true, misses.record(NOT_FOUND))
        misses.reset()
        clock = threshold * 2 - 1
        assertEquals(false, misses.record(NOT_FOUND))
        clock = threshold * 3 - 1
        assertEquals(true, misses.record(NOT_FOUND))
    }

    @Test
    fun `gate closed and paused neither count nor reset`() {
        assertEquals(listOf(false, false, false, true), run(FAILED, GATE_CLOSED, FAILED, FAILED))
        assertEquals(listOf(false, false, true, false), run(FAILED, FAILED, FAILED, PAUSED))
    }

    @Test
    fun `reconnect re-arms`() {
        assertEquals(
            listOf(false, false, true, false, false, false, true),
            run(FAILED, FAILED, FAILED, RECONNECTED, FAILED, FAILED, FAILED),
        )
    }

    @Test
    fun `reconnect before threshold resets count`() {
        assertEquals(listOf(false, false, false, false), run(FAILED, RECONNECTED, FAILED, RECONNECTED))
    }

    @Test
    fun `exhausted flips on the third failure and clears on not off, reconnect and reset`() {
        val streak = ReconnectFailureStreak()
        repeat(2) { streak.record(FAILED) }
        assertEquals(false, streak.exhausted)
        streak.record(FAILED)
        assertEquals(true, streak.exhausted)
        streak.record(PAUSED)
        streak.record(NOT_FOUND)
        streak.record(GATE_CLOSED)
        assertEquals(true, streak.exhausted)
        streak.record(NOT_OFF)
        assertEquals(false, streak.exhausted)
        repeat(3) { streak.record(FAILED) }
        streak.record(RECONNECTED)
        assertEquals(false, streak.exhausted)
        repeat(3) { streak.record(FAILED) }
        streak.reset()
        assertEquals(false, streak.exhausted)
    }

    @Test
    fun `not found never counts toward failures`() {
        assertEquals(List(4) { false }, run(FAILED, NOT_FOUND, NOT_FOUND, NOT_FOUND))
    }

    @Test
    fun `not found notifies once per streak and any other result re-arms`() {
        var clock = 0L
        val streak = ReconnectNotFoundStreak { clock }
        val threshold = AppConstants.ReconnectTapConstants.NOT_FOUND_NOTIFY_MS
        assertEquals(false, streak.record(NOT_FOUND))
        clock = threshold - 1
        assertEquals(false, streak.record(NOT_FOUND))
        clock = threshold
        assertEquals(true, streak.record(NOT_FOUND))
        clock = threshold + 1
        assertEquals(false, streak.record(NOT_FOUND))
        assertEquals(false, streak.record(GATE_CLOSED))
        assertEquals(false, streak.record(NOT_FOUND))
        clock = threshold * 2 + 1
        assertEquals(true, streak.record(NOT_FOUND))
    }

    @Test
    fun `gate closed in another app stays quiet unless the game was in front before it`() {
        val threshold = AppConstants.ReconnectTapConstants.GATE_CLOSED_NOTIFY_MS
        // First result: none, a closed gate with the screen off, or a run that passed the gate (the game was in front).
        for ((before, want) in listOf(null to false, GATE_CLOSED to false, NOT_OFF to true)) {
            var clock = 0L
            val streak = ReconnectGateClosedStreak { clock }
            before?.let { streak.record(it, false, true) }
            streak.record(GATE_CLOSED, true, true)
            clock = threshold
            assertEquals("$before", want, streak.record(GATE_CLOSED, true, true))
        }
    }

    @Test
    fun `gate closed notifies once after the threshold with the screen on`() {
        var clock = 0L
        val streak = ReconnectGateClosedStreak { clock }
        val threshold = AppConstants.ReconnectTapConstants.GATE_CLOSED_NOTIFY_MS
        streak.record(NOT_OFF, true, true)
        assertEquals(false, streak.record(GATE_CLOSED, true, true))
        clock = threshold - 1
        assertEquals(false, streak.record(GATE_CLOSED, true, true))
        clock = threshold
        assertEquals(true, streak.record(GATE_CLOSED, true, true))
        clock = threshold + 1
        assertEquals(false, streak.record(GATE_CLOSED, true, true))
    }

    @Test
    fun `any other result re-arms the gate closed streak`() {
        var clock = 0L
        val streak = ReconnectGateClosedStreak { clock }
        val threshold = AppConstants.ReconnectTapConstants.GATE_CLOSED_NOTIFY_MS
        streak.record(NOT_OFF, true, true)
        streak.record(GATE_CLOSED, true, true)
        clock = threshold
        assertEquals(true, streak.record(GATE_CLOSED, true, true))
        assertEquals(false, streak.record(FAILED, true, true))
        clock = threshold + 1
        assertEquals(false, streak.record(GATE_CLOSED, true, true))
        clock = threshold * 2 + 1
        assertEquals(true, streak.record(GATE_CLOSED, true, true))
    }

    @Test
    fun `screen off gate closed resets the gate closed streak`() {
        var clock = 0L
        val streak = ReconnectGateClosedStreak { clock }
        val threshold = AppConstants.ReconnectTapConstants.GATE_CLOSED_NOTIFY_MS
        streak.record(NOT_OFF, true, true)
        streak.record(GATE_CLOSED, true, true)
        clock = threshold - 1
        assertEquals(false, streak.record(GATE_CLOSED, false, true))
        streak.record(NOT_OFF, true, true)
        clock = threshold
        assertEquals(false, streak.record(GATE_CLOSED, true, true))
        clock = threshold * 2
        assertEquals(true, streak.record(GATE_CLOSED, true, true))
    }

    @Test
    fun `reset re-arms the gate closed streak`() {
        var clock = 0L
        val streak = ReconnectGateClosedStreak { clock }
        val threshold = AppConstants.ReconnectTapConstants.GATE_CLOSED_NOTIFY_MS
        streak.record(NOT_OFF, true, true)
        streak.record(GATE_CLOSED, true, true)
        clock = threshold
        assertEquals(true, streak.record(GATE_CLOSED, true, true))
        streak.reset()
        streak.record(NOT_OFF, true, true)
        assertEquals(false, streak.record(GATE_CLOSED, true, true))
        clock = threshold * 2
        assertEquals(true, streak.record(GATE_CLOSED, true, true))
    }

    @Test
    fun `unknown foreground notifies after the short wait, known other app keeps the long wait`() {
        val short = AppConstants.ReconnectTapConstants.GATE_UNKNOWN_NOTIFY_MS
        val long = AppConstants.ReconnectTapConstants.GATE_CLOSED_NOTIFY_MS
        var clock = 0L
        val unknown = ReconnectGateClosedStreak { clock }
        unknown.record(GATE_CLOSED, true, false)
        clock = short - 1
        assertEquals(false, unknown.record(GATE_CLOSED, true, false))
        clock = short
        assertEquals(true, unknown.record(GATE_CLOSED, true, false))
        clock = 0L
        val known = ReconnectGateClosedStreak { clock }
        known.record(NOT_OFF, true, true)
        known.record(GATE_CLOSED, true, true)
        clock = short
        assertEquals(false, known.record(GATE_CLOSED, true, true))
        clock = long
        assertEquals(true, known.record(GATE_CLOSED, true, true))
    }
}
