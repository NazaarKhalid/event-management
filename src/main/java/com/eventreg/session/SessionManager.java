package com.eventreg.session;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Requirement (a): the session management module, kept separate from
 * registration logic. High cohesion: everything in here is about sessions and
 * nothing else.
 *
 * ConcurrentHashMap is used because registration threads look sessions up
 * constantly while the organiser may still be adding sessions. A plain HashMap
 * would be unsafe under that kind of concurrent access.
 */
public class SessionManager {

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public void addSession(Session session) {
        if (session == null) {
            throw new IllegalArgumentException("Session cannot be null.");
        }
        sessions.put(session.getSessionId(), session);
    }

    public void addSession(String sessionId, String title, int capacity) {
        addSession(new Session(sessionId, title, capacity));
    }

    /** Returns null when the id is unknown, which the service turns into UNKNOWN_SESSION. */
    public Session find(String sessionId) {
        if (sessionId == null) {
            return null;
        }
        return sessions.get(sessionId);
    }

    public boolean exists(String sessionId) {
        return find(sessionId) != null;
    }

    public Collection<Session> allSessions() {
        return Collections.unmodifiableCollection(sessions.values());
    }
}
