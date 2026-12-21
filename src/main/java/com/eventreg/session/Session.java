package com.eventreg.session;

import java.util.concurrent.Semaphore;

/**
 * Requirement (a): the "session management" module.
 * Requirement (b): a Semaphore stops the capacity from ever being exceeded.
 *
 * Each session has a fixed number of seats. A Semaphore is the natural fit
 * here because the problem is "how many threads may hold a seat at once",
 * not "only one thread at a time". A plain lock would let one thread in at a
 * time but would not count how many seats are left.
 */
public class Session {

    private final String sessionId;
    private final String title;
    private final int capacity;

    /** One permit per seat. Taking a permit = taking a seat. */
    private final Semaphore seats;

    public Session(String sessionId, String title, int capacity) {
        // Boundary checking: a session with zero or negative capacity is nonsense,
        // so we refuse to build one rather than discovering the problem later.
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("Session id cannot be empty.");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Session title cannot be empty.");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Session capacity must be greater than zero.");
        }
        this.sessionId = sessionId;
        this.title = title;
        this.capacity = capacity;
        this.seats = new Semaphore(capacity);
    }

    /**
     * Try to take one seat.
     *
     * tryAcquire() is deliberate: it returns false straight away when the
     * session is full instead of parking the thread. A registration system
     * should tell the participant "sorry, full" rather than make them wait
     * forever for a seat that is never coming back.
     *
     * This is the single point that enforces capacity, and it is atomic, so
     * 50 threads calling it on a 10-seat session will see exactly 10 successes.
     */
    public boolean reserveSeat() {
        return seats.tryAcquire();
    }

    /**
     * Give a seat back. Only ever called to undo a reservation that we decided
     * not to keep, so a permit is never created out of thin air.
     */
    public void releaseSeat() {
        seats.release();
    }

    public int availableSeats() {
        return seats.availablePermits();
    }

    public int bookedSeats() {
        return capacity - seats.availablePermits();
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getTitle() {
        return title;
    }

    public int getCapacity() {
        return capacity;
    }
}
