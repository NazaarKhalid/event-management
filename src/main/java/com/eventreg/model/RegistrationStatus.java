package com.eventreg.model;

/**
 * The possible outcomes of a registration attempt.
 *
 * Using an enum instead of returning strings or booleans means the caller
 * cannot misspell an outcome, and the compiler helps us handle every case.
 */
public enum RegistrationStatus {
    CONFIRMED,
    DUPLICATE,
    SESSION_FULL,
    UNKNOWN_SESSION
}
