package com.eventreg.records;

import com.eventreg.model.RegistrationRecord;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Requirement (a): the "registration records" module. It stores records and
 * answers questions about them. It does not know how registrations arrive or
 * how seats are counted, which is what keeps coupling low.
 *
 * Requirement (c): duplicate registrations are blocked here, and the check is
 * safe under concurrency.
 */
public class RegistrationRepository {

    /** Key is participantId + session, so one participant can join several sessions. */
    private final Map<String, RegistrationRecord> records = new ConcurrentHashMap<>();

    /**
     * Save only if this participant is not already registered for this session.
     *
     * putIfAbsent does the "check then insert" as one atomic operation. Writing
     * it as a separate containsKey() followed by put() would leave a gap between
     * the two calls where a second thread could slip in, and the same participant
     * would get registered twice.
     *
     * @return true if this call stored the record, false if it was a duplicate
     */
    public boolean saveIfAbsent(RegistrationRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("Record cannot be null.");
        }
        return records.putIfAbsent(key(record.participantId(), record.sessionId()), record) == null;
    }

    public boolean exists(String participantId, String sessionId) {
        return records.containsKey(key(participantId, sessionId));
    }

    public int count() {
        return records.size();
    }

    public List<RegistrationRecord> findAll() {
        return Collections.unmodifiableList(new ArrayList<>(records.values()));
    }

    private static String key(String participantId, String sessionId) {
        return participantId + "::" + sessionId;
    }
}
