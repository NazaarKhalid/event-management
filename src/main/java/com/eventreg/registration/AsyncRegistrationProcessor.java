package com.eventreg.registration;

import com.eventreg.model.RegistrationRequest;
import com.eventreg.model.RegistrationStatus;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Requirement (b): asynchronous processing with CompletableFuture.
 *
 * A confirmation needs two things: the outcome of the registration, and the
 * title of the session to print on it. Those two pieces of work do not depend
 * on each other, so there is no reason to do them one after the other. Both are
 * started at once and combined when they are both ready.
 *
 * The caller gets a CompletableFuture back immediately and can carry on with
 * other work instead of sitting and waiting.
 */
public class AsyncRegistrationProcessor {

    private final RegistrationService service;
    private final Executor executor;

    public AsyncRegistrationProcessor(RegistrationService service, Executor executor) {
        this.service = service;
        this.executor = executor;
    }

    /**
     * supplyAsync  - start a task on the thread pool and hand back a future
     * thenCombine  - wait for both futures and merge their two results into one
     * thenApply    - transform a result without blocking
     * exceptionally- recover if anything in the chain threw
     */
    public CompletableFuture<String> processAsync(RegistrationRequest request) {

        CompletableFuture<RegistrationStatus> statusTask =
                CompletableFuture.supplyAsync(() -> service.register(request), executor);

        CompletableFuture<String> titleTask =
                CompletableFuture.supplyAsync(() -> service.sessionTitle(request.sessionId()), executor);

        return statusTask
                .thenCombine(titleTask, (status, title) ->
                        request.participantName() + " | " + title + " | " + status)
                .thenApply(line -> "CONFIRMATION: " + line)
                .exceptionally(error -> "CONFIRMATION FAILED: " + error.getMessage());
    }
}
