# TDD evidence: duplicate registration feature

Red-Green-Refactor on one feature. Takes about four minutes. Run each `git`
block as you go so the history shows the cycle.

Branch for the feature:

```bash
git checkout -b feature/duplicate-registration
```

---

## STEP 1 - starting point (no duplicate check yet)

In `RegistrationService.java`, temporarily replace the body of `register(...)`
with this cut-down version. It handles valid registrations and capacity, but
knows nothing about duplicates.

```java
    public RegistrationStatus register(RegistrationRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Registration request cannot be null.");
        }

        Session session = sessionManager.find(request.sessionId());
        if (session == null) {
            return RegistrationStatus.UNKNOWN_SESSION;
        }

        if (!session.reserveSeat()) {
            return RegistrationStatus.SESSION_FULL;
        }

        repository.saveIfAbsent(buildRecord(request));
        return RegistrationStatus.CONFIRMED;
    }
```

Then comment out these three tests in `RegistrationServiceTest` so only the
duplicate test is the one that fails:

- `shouldNotStoreASecondRecordForADuplicate`
- `shouldNotConsumeASeatForADuplicate`
- `shouldRegisterDuplicateParticipantOnlyOnceUnderConcurrentLoad` (in `ConcurrentRegistrationTest`)

```bash
mvn test
git add .
git commit -m "feat: basic participant registration with capacity check"
```

---

## STEP 2 - RED

The test `shouldRejectDuplicateRegistration` now fails: the service returns
CONFIRMED where DUPLICATE is expected.

```bash
mvn test
```

**Screenshot this failure.** You will see something like
`expected: <DUPLICATE> but was: <CONFIRMED>`.

```bash
git add .
git commit -m "test: failing test for duplicate registration (RED)"
```

---

## STEP 3 - GREEN

Add the duplicate check to `register(...)`, before the seat is reserved:

```java
        if (repository.exists(request.participantId(), request.sessionId())) {
            return RegistrationStatus.DUPLICATE;
        }
```

```bash
mvn test
```

**Screenshot the pass.**

```bash
git add .
git commit -m "feat: reject duplicate registrations (GREEN)"
```

---

## STEP 4 - REFACTOR

Now restore the full `RegistrationService.java` from the zip. The behaviour is
identical; what changes is the shape:

- the duplicate check moved into its own `isDuplicate(...)` method
- record creation moved into `buildRecord(...)`
- logging added at each decision point
- the seat is released if the repository rejects the save, so a duplicate that
  wins the race does not leak a seat

Uncomment the three tests you commented out in step 1.

```bash
mvn test
```

All tests still pass, which is the point of the refactor step: the tests are the
safety net that lets you change the structure without changing the behaviour.

**Screenshot the full green run.**

```bash
git add .
git commit -m "refactor: extract duplicate check and record creation, add rollback"
git checkout main
git merge feature/duplicate-registration
git push
```
