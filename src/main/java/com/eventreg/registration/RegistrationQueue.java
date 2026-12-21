package com.eventreg.registration;

import com.eventreg.model.RegistrationRequest;
import com.eventreg.model.RegistrationStatus;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

/**
 * Requirement (b): producer-consumer architecture.
 *
 * Producers (the website, a kiosk, an import script) drop requests into the
 * queue. Consumers (registration workers) take them out and process them. The
 * two sides never call each other directly, so a burst of sign-ups does not
 * force us to spin up a worker per request.
 *
 * The queue is bounded at 10. That gives backpressure: if the workers fall
 * behind, put() blocks the producer instead of letting memory grow without
 * limit. BlockingQueue handles all the waiting and waking internally, which is
 * the whole reason not to hand-write this with wait()/notify().
 */
public class RegistrationQueue {

    private static final Logger LOGGER = Logger.getLogger(RegistrationQueue.class.getName());

    /**
     * Poison pill. Putting one of these in the queue tells a consumer to stop.
     * This is how the workers shut down cleanly without the main thread having
     * to guess a duration with Thread.sleep().
     */
    private static final RegistrationRequest STOP_SIGNAL =
            new RegistrationRequest("__STOP__", "__STOP__", "__STOP__");

    private final BlockingQueue<RegistrationRequest> queue = new LinkedBlockingQueue<>(10);
    private final RegistrationService service;

    private final AtomicInteger processed = new AtomicInteger(0);
    private final AtomicInteger confirmed = new AtomicInteger(0);

    public RegistrationQueue(RegistrationService service) {
        this.service = service;
    }

    /** Producer side. Blocks if the queue is full. */
    public void submit(RegistrationRequest request) throws InterruptedException {
        queue.put(request);
    }

    /** Tell a given number of consumers to finish up. */
    public void shutdown(int consumerCount) throws InterruptedException {
        for (int i = 0; i < consumerCount; i++) {
            queue.put(STOP_SIGNAL);
        }
    }

    /**
     * Consumer side. Runs until it picks up a stop signal.
     *
     * take() blocks while the queue is empty, so an idle worker costs nothing
     * and we never busy-wait.
     */
    public void consume() {
        try {
            while (true) {
                RegistrationRequest request = queue.take();

                if (request == STOP_SIGNAL) {
                    break;
                }

                RegistrationStatus status = service.register(request);
                processed.incrementAndGet();
                if (status == RegistrationStatus.CONFIRMED) {
                    confirmed.incrementAndGet();
                }

                System.out.println("  " + Thread.currentThread().getName()
                        + " handled " + request.participantId() + " -> " + status);
            }
        } catch (InterruptedException e) {
            // Restore the flag so the thread's caller can still see it was interrupted.
            Thread.currentThread().interrupt();
            LOGGER.warning("Registration worker interrupted before finishing.");
        }
    }

    public int getProcessedCount() {
        return processed.get();
    }

    public int getConfirmedCount() {
        return confirmed.get();
    }
}
