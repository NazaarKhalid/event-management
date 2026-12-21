package com.eventreg;

import com.eventreg.model.RegistrationRecord;
import com.eventreg.records.RegistrationRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** Requirement (c): the records module keeps exactly one record per participant per session. */
class RegistrationRepositoryTest {

    private RegistrationRecord newRecord(String participantId, String sessionId) {
        return new RegistrationRecord("REG-1", participantId, "Name", sessionId, LocalDateTime.now());
    }

    @Test
    void shouldSaveNewRecord() {
        RegistrationRepository repository = new RegistrationRepository();

        assertTrue(repository.saveIfAbsent(newRecord("P1", "S1")));
        assertEquals(1, repository.count());
    }

    @Test
    void shouldRefuseSecondRecordForSameParticipantAndSession() {
        RegistrationRepository repository = new RegistrationRepository();
        repository.saveIfAbsent(newRecord("P1", "S1"));

        assertFalse(repository.saveIfAbsent(newRecord("P1", "S1")));
        assertEquals(1, repository.count());
    }

    @Test
    void shouldKeepRecordsForDifferentSessionsSeparate() {
        RegistrationRepository repository = new RegistrationRepository();

        assertTrue(repository.saveIfAbsent(newRecord("P1", "S1")));
        assertTrue(repository.saveIfAbsent(newRecord("P1", "S2")));
        assertEquals(2, repository.count());
    }
}
