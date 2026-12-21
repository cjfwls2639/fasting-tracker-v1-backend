package com.github.cjfwls2639.fastingtracker.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GoogleDeletionFailureTest {
    @Test
    void enforcesTimeWindowAndNonce() {
        GoogleDeletionFailure.checkClaims(1000, 700, 2000, "fresh", "fresh");
        GoogleDeletionFailure.checkClaims(1000, 1000, 2000, null, null);
        assertEquals(GoogleDeletionFailure.Code.TOKEN_STALE,
                assertThrows(GoogleDeletionFailure.class, () ->
                        GoogleDeletionFailure.checkClaims(1000, 699, 2000, "a", "a")).code());
        assertThrows(GoogleDeletionFailure.class, () ->
                GoogleDeletionFailure.checkClaims(1000, 1031, 2000, "a", "a"));
        assertThrows(GoogleDeletionFailure.class, () ->
                GoogleDeletionFailure.checkClaims(1000, 999, 1000, "a", "a"));
        assertEquals(GoogleDeletionFailure.Code.REQUEST_MISMATCH,
                assertThrows(GoogleDeletionFailure.class, () ->
                        GoogleDeletionFailure.checkClaims(1000, 999, 2000, "a", "b")).code());
        assertThrows(GoogleDeletionFailure.class, () ->
                GoogleDeletionFailure.checkClaims(1000, 999, 2000, "a", null));
    }
}
