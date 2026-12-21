package com.eventreg.registration;

import com.eventreg.model.RegistrationRecord;
import com.eventreg.model.RegistrationRequest;
import com.eventreg.model.RegistrationStatus;
import com.eventreg.records.RegistrationRepository;
import com.eventreg.session.Session;
import com.eventreg.session.SessionManager;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

/**
 * Requirement (a): the participant registration module. It coordinates the
 * other two modules but owns neither of them.
 *
 * Low coupling: the session manager and the repository are handed in through
 * the constructor instead of being created in here. That is what lets the unit
 * tests build a service with a tiny two-seat session and no real storage.
 */
public class RegistrationService {

    private static final Logger LOGGER = Logger.getLogger(RegistrationService.class.getName());

    private final SessionManager sessionManager;
    private final RegistrationRepository repository;

    /** Thread-safe counter for registration ids, so two threads never get the same id. */
    private final AtomicInteger idSequence = new AtomicInteger(0);

    public RegistrationService(SessionManager sessionManager, RegistrationRepository repository) {
        this.sessionManager = sessionManager;
        this.repository = repository;
    }

    /**
     * Register one participant for one session.
     *
     * The order of the checks matters, and it is worth knowing why:
     *   1. validate the request first, so bad data never reaches the logic
     *   2. reject an unknown session before touching any seats
     *   3. reject an obvious duplicate before taking a seat, so a repeat
     *      request does not burn a seat that then has to be handed back
     *   4. take a seat, which is the step that enforces capacity
     *   5. store the record, and if that turns out to be a duplicate after all
     *      (two identical requests racing each other), give the seat back
     *
     * Step 5 is the important one under concurrency. The check in step 3 can be
     * stale by the time we get to step 4, so the repository has the final say
     * and we roll back the seat rather than leaking it.
     */
    public RegistrationStatus register(RegistrationRequest request) {
        // Fail fast: a null request is a programming error, not a business outcome.
        if (request == null) {
            throw new IllegalArgumentException("Registration request cannot be null.");
        }

        Session session = sessionManager.find(request.sessionId());
        if (session == null) {
            LOGGER.warning(() -> "Unknown session: " + request.sessionId());
            return RegistrationStatus.UNKNOWN_SESSION;
        }

        if (isDuplicate(request)) {
            LOGGER.info(() -> "Duplicate registration rejected: " + request.participantId());
            return RegistrationStatus.DUPLICATE;
        }

        if (!session.reserveSeat()) {
            LOGGER.info(() -> "Session full, rejected: " + request.participantId());
            return RegistrationStatus.SESSION_FULL;
        }

        RegistrationRecord record = buildRecord(request);

        if (!repository.saveIfAbsent(record)) {
            // Lost a race against an identical request. Hand the seat back so it
            // can be used by somebody else.
            session.releaseSeat();
            return RegistrationStatus.DUPLICATE;
        }

        LOGGER.info(() -> "Registration confirmed: " + record.registrationId());
        return RegistrationStatus.CONFIRMED;
    }

    /** Extracted during the refactor step so register() reads as a list of decisions. */
    private boolean isDuplicate(RegistrationRequest request) {
        return repository.exists(request.participantId(), request.sessionId());
    }

    /** Extracted during the refactor step; keeps id formatting in one place. */
    private RegistrationRecord buildRecord(RegistrationRequest request) {
        String registrationId = "REG-" + idSequence.incrementAndGet();
        return new RegistrationRecord(
                registrationId,
                request.participantId(),
                request.participantName(),
                request.sessionId(),
                LocalDateTime.now());
    }

    /** Used by the asynchronous pipeline to build a readable confirmation line. */
    public String sessionTitle(String sessionId) {
        Session session = sessionManager.find(sessionId);
        return session == null ? "Unknown session" : session.getTitle();
    }

    public RegistrationRepository getRepository() {
        return repository;
    }
}
