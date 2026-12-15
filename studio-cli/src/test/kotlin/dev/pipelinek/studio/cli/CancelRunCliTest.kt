package dev.pipelinek.studio.cli

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * `cancel-run` exit-code mapping against the HTTP cancel route:
 * an acknowledged cancellation exits 0, the typed conflict on an
 * already-terminal run (409 RUN_TERMINAL) exits with a distinct
 * code, and any other refusal status is a plain failure. The
 * mapping is a pure function so it is testable without a server.
 */
class CancelRunCliTest {

    @Test
    fun `acknowledged cancellation exits 0`() {
        assertEquals(0, cancelRunExitCode(200))
    }

    @Test
    fun `terminal-run conflict exits with a distinct code`() {
        val conflict = cancelRunExitCode(409)
        assertNotEquals(0, conflict)
        assertNotEquals(1, conflict)
        assertEquals(3, conflict)
    }

    @Test
    fun `other refusal statuses exit 1`() {
        assertEquals(1, cancelRunExitCode(202))
        assertEquals(1, cancelRunExitCode(503))
        assertEquals(1, cancelRunExitCode(404))
    }
}
