package com.eventreg;

import com.eventreg.session.Session;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Requirement (c): tests for session capacity limits.
 * Boundary-value analysis: the interesting values are the last seat, the first
 * refused seat, and an invalid capacity.
 */
class SessionTest {

    @Test
    void shouldAllowReservationsUpToCapacity() {
        Session session = new Session("S1", "Workshop", 3);

        assertTrue(session.reserveSeat());
        assertTrue(session.reserveSeat());
        assertTrue(session.reserveSeat());   // the last seat, at the boundary

        assertEquals(0, session.availableSeats());
        assertEquals(3, session.bookedSeats());
    }

    @Test
    void shouldRefuseReservationBeyondCapacity() {
        Session session = new Session("S1", "Workshop", 2);
        session.reserveSeat();
        session.reserveSeat();

        // One past the boundary. This is the case that proves the limit works.
        assertFalse(session.reserveSeat());
        assertEquals(2, session.bookedSeats());
    }

    @Test
    void shouldReturnSeatWhenReleased() {
        Session session = new Session("S1", "Workshop", 1);
        session.reserveSeat();
        assertEquals(0, session.availableSeats());

        session.releaseSeat();
        assertEquals(1, session.availableSeats());
    }

    @Test
    void shouldRejectZeroCapacity() {
        assertThrows(IllegalArgumentException.class,
                () -> new Session("S1", "Workshop", 0));
    }

    @Test
    void shouldRejectNegativeCapacity() {
        assertThrows(IllegalArgumentException.class,
                () -> new Session("S1", "Workshop", -5));
    }

    @Test
    void shouldRejectEmptySessionId() {
        assertThrows(IllegalArgumentException.class,
                () -> new Session("  ", "Workshop", 10));
    }
}
