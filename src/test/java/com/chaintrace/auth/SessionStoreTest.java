package com.chaintrace.auth;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the 30-minute session expiry without waiting 30 minutes: the store is built
 * with the package-private constructor and a clock the test moves forward by hand.
 */
class SessionStoreTest {

    private static final Duration TTL = Duration.ofMinutes(30);

    /** A clock that stays still until the test advances it. */
    private static final class ManualClock extends Clock {
        private Instant now = Instant.parse("2026-11-24T10:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        void rewind(Duration duration) {
            now = now.minus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private final ManualClock clock = new ManualClock();
    private final SessionStore store = new SessionStore(TTL, clock);

    @Test
    void sessionIsValidBeforeTheTtl() {
        CustomerSession session = store.create("bmw-india", "BI1001", "Karan Singh");

        clock.advance(TTL.minusSeconds(1));

        assertTrue(store.find(session.token()).isPresent());
        assertEquals("BI1001", store.find(session.token()).orElseThrow().customerId());
    }

    @Test
    void sessionIsRejectedAfterTheTtl() {
        CustomerSession session = store.create("bmw-india", "BI1001", "Karan Singh");

        clock.advance(TTL.plusSeconds(1));

        assertTrue(store.find(session.token()).isEmpty());
    }

    @Test
    void expiredSessionIsRemovedNotJustHidden() {
        CustomerSession session = store.create("bmw-india", "BI1001", "Karan Singh");
        clock.advance(TTL.plusSeconds(1));
        assertTrue(store.find(session.token()).isEmpty()); // this lookup removes it

        // Even if time went back, the session must be gone from the map.
        clock.rewind(TTL);
        assertTrue(store.find(session.token()).isEmpty());
    }

    @Test
    void creatingASessionClearsOtherExpiredSessions() {
        CustomerSession old = store.create("bmw-india", "BI1001", "Karan Singh");
        clock.advance(TTL.plusSeconds(1));

        store.create("bmw-india", "BI1002", "Meera Joshi"); // triggers the clean-up

        clock.rewind(TTL);
        assertTrue(store.find(old.token()).isEmpty());
    }

    @Test
    void removeEndsTheSession() {
        CustomerSession session = store.create("bmw-india", "BI1001", "Karan Singh");

        store.remove(session.token());

        assertTrue(store.find(session.token()).isEmpty());
    }

    @Test
    void removeWithNullOrUnknownTokenDoesNothing() {
        CustomerSession session = store.create("bmw-india", "BI1001", "Karan Singh");

        assertDoesNotThrow(() -> store.remove(null));
        assertDoesNotThrow(() -> store.remove("no-such-token"));
        assertTrue(store.find(session.token()).isPresent());
    }

    @Test
    void nullOrBlankTokenFindsNothing() {
        store.create("bmw-india", "BI1001", "Karan Singh");

        assertTrue(store.find(null).isEmpty());
        assertTrue(store.find("").isEmpty());
        assertTrue(store.find("   ").isEmpty());
    }

    @Test
    void tokensAreUniqueAndExpiryIsCreationTimePlusTtl() {
        Instant createdAt = clock.instant();
        CustomerSession first = store.create("bmw-india", "BI1001", "Karan Singh");
        CustomerSession second = store.create("bmw-india", "BI1001", "Karan Singh");

        assertNotEquals(first.token(), second.token());
        assertEquals(createdAt.plus(TTL), first.expiresAt());
    }
}
