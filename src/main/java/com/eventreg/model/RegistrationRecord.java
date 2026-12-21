package com.eventreg.model;

import java.time.LocalDateTime;

/**
 * Requirement (a): the "registration records" part of the system.
 *
 * A confirmed registration, kept as a permanent record. Immutable again, so a
 * record can never be edited after it has been issued. That matters for an
 * audit trail: a record you can quietly change is not really a record.
 */
public record RegistrationRecord(
        String registrationId,
        String participantId,
        String participantName,
        String sessionId,
        LocalDateTime registeredAt) {

    @Override
    public String toString() {
        return "[" + registrationId + "] " + participantName
                + " (" + participantId + ") -> session " + sessionId
                + " at " + registeredAt;
    }
}
