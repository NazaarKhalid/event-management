package com.eventreg.model;

/**
 * One incoming "please register me for this session" request.
 *
 * Immutable on purpose: these objects get passed between the producer threads
 * and the consumer threads through a queue, so nobody should be able to change
 * one halfway through.
 */
public record RegistrationRequest(String participantId, String participantName, String sessionId) {

    public RegistrationRequest {
        if (participantId == null || participantId.isBlank()) {
            throw new IllegalArgumentException("Participant id cannot be empty.");
        }
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("Session id cannot be empty.");
        }
    }
}
