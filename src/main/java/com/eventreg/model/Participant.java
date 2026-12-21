package com.eventreg.model;

/**
 * A participant in the event.
 *
 * Requirement (a): this lives in the model package and knows nothing about
 * threads, sessions or storage. It is just data, which keeps the module
 * boundaries clean.
 *
 * This is a Java record, so every field is final and there are no setters.
 * That makes it immutable, which means many threads can share the same
 * Participant object without any locking at all.
 */
public record Participant(String participantId, String name, String email) {

    public Participant {
        // Input validation, done once in the constructor so nothing invalid
        // can ever exist in the system.
        if (participantId == null || participantId.isBlank()) {
            throw new IllegalArgumentException("Participant id cannot be empty.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Participant name cannot be empty.");
        }
    }
}
