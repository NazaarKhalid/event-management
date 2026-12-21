package com.eventreg;

import com.eventreg.model.RegistrationRequest;
import com.eventreg.model.RegistrationStatus;
import com.eventreg.records.RegistrationRepository;
import com.eventreg.registration.RegistrationService;
import com.eventreg.session.SessionManager;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Disabled;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Requirement (b) and (c): proves the capacity limit actually holds when many
 * threads register at the same time, not just when calls happen one by one.
 *
 * This is the test that would fail if the Semaphore were replaced with a plain
 * "if (booked < capacity) booked++" check.
 */
class ConcurrentRegistrationTest {

    @Test
    void shouldNeverExceedCapacityUnderConcurrentLoad() throws Exception {
        int capacity = 10;
        int attempts = 100;

        SessionManager sessionManager = new SessionManager();
        sessionManager.addSession("S1", "Popular Session", capacity);

        RegistrationRepository repository = new RegistrationRepository();
        RegistrationService service = new RegistrationService(sessionManager, repository);

        ExecutorService executor = Executors.newFixedThreadPool(16);

        List<Callable<RegistrationStatus>> tasks = new ArrayList<>();
        for (int i = 1; i <= attempts; i++) {
            String id = "P" + i;
            tasks.add(() -> service.register(new RegistrationRequest(id, "Participant " + id, "S1")));
        }

        // invokeAll submits everything and waits for all of it to finish.
        List<Future<RegistrationStatus>> futures = executor.invokeAll(tasks);
        executor.shutdown();
        assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));

        long confirmed = 0;
        for (Future<RegistrationStatus> future : futures) {
            if (future.get() == RegistrationStatus.CONFIRMED) {
                confirmed++;
            }
        }

        assertEquals(capacity, confirmed, "exactly the capacity should be confirmed");
        assertEquals(capacity, repository.count(), "stored records must match confirmations");
        assertEquals(0, sessionManager.find("S1").availableSeats());
    }
    @Test
    void shouldRegisterDuplicateParticipantOnlyOnceUnderConcurrentLoad() throws Exception {
        SessionManager sessionManager = new SessionManager();
        sessionManager.addSession("S1", "Popular Session", 50);

        RegistrationRepository repository = new RegistrationRepository();
        RegistrationService service = new RegistrationService(sessionManager, repository);

        ExecutorService executor = Executors.newFixedThreadPool(8);

        // The same participant sends the same request 40 times at once, which is
        // what a user hammering a slow "Register" button actually looks like.
        List<Callable<RegistrationStatus>> tasks = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            tasks.add(() -> service.register(new RegistrationRequest("P1", "Ali", "S1")));
        }

        List<Future<RegistrationStatus>> futures = executor.invokeAll(tasks);
        executor.shutdown();
        assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));

        long confirmed = 0;
        for (Future<RegistrationStatus> future : futures) {
            if (future.get() == RegistrationStatus.CONFIRMED) {
                confirmed++;
            }
        }

        assertEquals(1, confirmed, "only one of the identical requests may succeed");
        assertEquals(1, repository.count());

        // The seat taken by the losing threads must have been handed back.
        assertEquals(1, sessionManager.find("S1").bookedSeats());
    }
}
