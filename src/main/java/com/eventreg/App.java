package com.eventreg;

import com.eventreg.model.RegistrationRequest;
import com.eventreg.model.RegistrationStatus;
import com.eventreg.records.RegistrationRepository;
import com.eventreg.registration.AsyncRegistrationProcessor;
import com.eventreg.registration.RegistrationQueue;
import com.eventreg.registration.RegistrationService;
import com.eventreg.session.Session;
import com.eventreg.session.SessionManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Demonstration of concurrent registration processing.
 * This is the class to run for the "brief demonstration" deliverable.
 */
public class App {

    public static void main(String[] args) throws Exception {

        // ---------- DEMO 1: thread pool, capacity enforcement ----------
        // 20 people race for 5 seats. Exactly 5 should get in.
        System.out.println("=== DEMO 1: concurrent registration with a thread pool ===");

        SessionManager sessionManager = new SessionManager();
        sessionManager.addSession("S1", "Java Concurrency Workshop", 5);

        RegistrationRepository repository = new RegistrationRepository();
        RegistrationService service = new RegistrationService(sessionManager, repository);

        // Requirement (b): a fixed thread pool instead of one thread per request.
        // 20 requests are handled by 4 reusable workers.
        ExecutorService executor = Executors.newFixedThreadPool(4);

        List<CompletableFuture<RegistrationStatus>> results = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            RegistrationRequest request =
                    new RegistrationRequest("P" + i, "Participant " + i, "S1");
            results.add(CompletableFuture.supplyAsync(() -> service.register(request), executor));
        }

        // allOf waits for every task without blocking on them one at a time.
        CompletableFuture.allOf(results.toArray(new CompletableFuture[0])).join();

        long confirmed = results.stream().map(CompletableFuture::join)
                .filter(s -> s == RegistrationStatus.CONFIRMED).count();
        long full = results.stream().map(CompletableFuture::join)
                .filter(s -> s == RegistrationStatus.SESSION_FULL).count();

        Session s1 = sessionManager.find("S1");
        System.out.println("Requests sent        : 20");
        System.out.println("Confirmed            : " + confirmed);
        System.out.println("Rejected (full)      : " + full);
        System.out.println("Seats booked         : " + s1.bookedSeats() + " / " + s1.getCapacity());
        System.out.println("Records stored       : " + repository.count());
        System.out.println("Capacity respected   : " + (confirmed == s1.getCapacity()));

        // ---------- DEMO 2: duplicate rejection ----------
        System.out.println();
        System.out.println("=== DEMO 2: duplicate registration ===");

        sessionManager.addSession("S2", "Testing and TDD", 50);
        RegistrationRequest first = new RegistrationRequest("P100", "Repeat Participant", "S2");

        System.out.println("First attempt  : " + service.register(first));
        System.out.println("Second attempt : " + service.register(first));

        // ---------- DEMO 3: producer-consumer ----------
        System.out.println();
        System.out.println("=== DEMO 3: producer-consumer queue ===");

        sessionManager.addSession("S3", "CI/CD Pipelines", 6);
        RegistrationQueue queue = new RegistrationQueue(service);

        int consumerCount = 2;
        ExecutorService consumers = Executors.newFixedThreadPool(consumerCount);
        for (int i = 0; i < consumerCount; i++) {
            consumers.execute(queue::consume);
        }

        // Producer side: 10 requests into a 6-seat session.
        for (int i = 1; i <= 10; i++) {
            queue.submit(new RegistrationRequest("Q" + i, "Queued Participant " + i, "S3"));
        }

        // Poison pills instead of Thread.sleep(), so shutdown is deterministic.
        queue.shutdown(consumerCount);
        consumers.shutdown();
        consumers.awaitTermination(10, TimeUnit.SECONDS);

        Session s3 = sessionManager.find("S3");
        System.out.println("Queued requests      : 10");
        System.out.println("Processed by workers : " + queue.getProcessedCount());
        System.out.println("Confirmed            : " + queue.getConfirmedCount());
        System.out.println("Seats booked         : " + s3.bookedSeats() + " / " + s3.getCapacity());

        // ---------- DEMO 4: asynchronous confirmations ----------
        System.out.println();
        System.out.println("=== DEMO 4: asynchronous confirmations (CompletableFuture) ===");

        sessionManager.addSession("S4", "Async Programming", 10);
        AsyncRegistrationProcessor async = new AsyncRegistrationProcessor(service, executor);

        List<CompletableFuture<String>> confirmations = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            confirmations.add(async.processAsync(
                    new RegistrationRequest("A" + i, "Async Participant " + i, "S4")));
        }

        System.out.println("Tasks submitted, main thread is free to continue...");
        confirmations.forEach(future -> System.out.println(future.join()));

        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        System.out.println();
        System.out.println("Total registration records: " + repository.count());
    }
}
