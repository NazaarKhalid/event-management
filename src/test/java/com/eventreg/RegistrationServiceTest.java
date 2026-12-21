package com.eventreg;

import com.eventreg.model.RegistrationRequest;
import com.eventreg.model.RegistrationStatus;
import com.eventreg.records.RegistrationRepository;
import com.eventreg.registration.RegistrationService;
import com.eventreg.session.SessionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Requirement (c): the three required test groups live here -
 * valid registrations, duplicate registrations, and session capacity limits.
 */
class RegistrationServiceTest {

    private SessionManager sessionManager;
    private RegistrationRepository repository;
    private RegistrationService service;

    /**
     * A fresh service before every test. Shared state between tests is the
     * quickest way to get results that depend on the order tests happen to run in.
     */
    @BeforeEach
    void setUp() {
        sessionManager = new SessionManager();
        repository = new RegistrationRepository();
        service = new RegistrationService(sessionManager, repository);
        sessionManager.addSession("S1", "Java Concurrency Workshop", 2);
    }

    // ----- valid registration -----

    @Test
    void shouldConfirmValidRegistration() {
        RegistrationRequest request = new RegistrationRequest("P1", "Ali", "S1");

        assertEquals(RegistrationStatus.CONFIRMED, service.register(request));
        assertEquals(1, repository.count());
    }

    @Test
    void shouldStoreRecordForConfirmedRegistration() {
        service.register(new RegistrationRequest("P1", "Ali", "S1"));

        assertTrue(repository.exists("P1", "S1"));
    }

    @Test
    void shouldAllowSameParticipantInDifferentSessions() {
        sessionManager.addSession("S2", "Testing and TDD", 10);

        assertEquals(RegistrationStatus.CONFIRMED,
                service.register(new RegistrationRequest("P1", "Ali", "S1")));
        assertEquals(RegistrationStatus.CONFIRMED,
                service.register(new RegistrationRequest("P1", "Ali", "S2")));
    }

    // ----- duplicate registration (the feature built with TDD) -----
    @Test
    void shouldRejectDuplicateRegistration() {
        RegistrationRequest request = new RegistrationRequest("P1", "Ali", "S1");
        service.register(request);

        assertEquals(RegistrationStatus.DUPLICATE, service.register(request));
    }
    @Test
    void shouldNotStoreASecondRecordForADuplicate() {
        RegistrationRequest request = new RegistrationRequest("P1", "Ali", "S1");
        service.register(request);
        service.register(request);

        assertEquals(1, repository.count());
    }
    @Test
    void shouldNotConsumeASeatForADuplicate() {
        RegistrationRequest request = new RegistrationRequest("P1", "Ali", "S1");
        service.register(request);
        service.register(request);

        // Two attempts, but only one seat should be gone out of the two available.
        assertEquals(1, sessionManager.find("S1").bookedSeats());
    }

    // ----- session capacity limit -----

    @Test
    void shouldRejectRegistrationWhenSessionIsFull() {
        service.register(new RegistrationRequest("P1", "Ali", "S1"));
        service.register(new RegistrationRequest("P2", "Sara", "S1"));

        // Session capacity is 2, so the third participant must be turned away.
        assertEquals(RegistrationStatus.SESSION_FULL,
                service.register(new RegistrationRequest("P3", "Bilal", "S1")));
    }

    @Test
    void shouldNotStoreRecordWhenSessionIsFull() {
        service.register(new RegistrationRequest("P1", "Ali", "S1"));
        service.register(new RegistrationRequest("P2", "Sara", "S1"));
        service.register(new RegistrationRequest("P3", "Bilal", "S1"));

        assertEquals(2, repository.count());
        assertFalse(repository.exists("P3", "S1"));
    }

    // ----- invalid input -----

    @Test
    void shouldRejectUnknownSession() {
        assertEquals(RegistrationStatus.UNKNOWN_SESSION,
                service.register(new RegistrationRequest("P1", "Ali", "DOES-NOT-EXIST")));
    }

    @Test
    void shouldRejectNullRequest() {
        assertThrows(IllegalArgumentException.class, () -> service.register(null));
    }

    @Test
    void shouldRejectRequestWithEmptyParticipantId() {
        assertThrows(IllegalArgumentException.class,
                () -> new RegistrationRequest("", "Ali", "S1"));
    }
}
