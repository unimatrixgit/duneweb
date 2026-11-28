package com.dunerealms.fullscreen;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SceneTeardownTest {
    private final SceneTeardown.Position saved = new SceneTeardown.Position(UUID.randomUUID(), 10.5, 64, 7.5);

    @Test void cancelledReturnDoesNotRunSelection() {
        assertRejected(() -> SceneTeardown.restore(saved, () -> false, () -> saved));
    }

    @Test void redirectedReturnDoesNotRunSelection() {
        assertRejected(() -> SceneTeardown.restore(saved, () -> true, () -> new SceneTeardown.Position(saved.world(), 10.5, 70, 7.5)));
    }

    @Test void returnToSameCoordinatesInAnotherWorldDoesNotRunSelection() {
        assertRejected(() -> SceneTeardown.restore(saved, () -> true,
            () -> new SceneTeardown.Position(UUID.randomUUID(), saved.x(), saved.y(), saved.z())));
    }

    @Test void exactReturnRunsSelectionOnceAfterCleanup() {
        var calls = new ArrayList<String>();
        SceneTeardown.run(() -> SceneTeardown.restore(saved, () -> true, () -> saved),
            () -> calls.add("selected"), () -> fail("Unexpected dismissal"), () -> fail("Unexpected rejection"),
            failure -> fail(failure), () -> calls.add("cleanup"));
        assertEquals(List.of("cleanup", "selected"), calls);
    }

    @Test void cleanupFailureStillRestoresAndReleasesSession() {
        var calls = new ArrayList<String>();
        SceneTeardown.run(() -> { calls.add("restored"); return true; }, () -> fail("Unsafe selection"),
            () -> calls.add("dismissed"), () -> calls.add("rejected"), failure -> calls.add("reported"),
            () -> { throw new IllegalStateException("failed to restore camera"); },
            () -> calls.add("removed entities"));
        assertEquals(List.of("reported", "removed entities", "restored", "dismissed", "rejected"), calls);
    }

    @Test void restorationExceptionStillReleasesSession() {
        var calls = new ArrayList<String>();
        SceneTeardown.run(() -> { throw new IllegalStateException("teleport failed"); }, null,
            () -> calls.add("dismissed"), () -> calls.add("rejected"), failure -> calls.add("reported"));
        assertEquals(List.of("reported", "dismissed", "rejected"), calls);
    }

    @Test void incomingTeleportReleaseLeavesDestinationAlone() {
        var calls = new ArrayList<String>();
        SceneTeardown.run(() -> true, null, () -> calls.add("dismissed"),
            () -> fail("Unexpected rejection"), failure -> fail(failure), () -> calls.add("cleanup"));
        assertEquals(List.of("cleanup", "dismissed"), calls);
    }

    private void assertRejected(java.util.function.BooleanSupplier restoration) {
        var calls = new ArrayList<String>();
        SceneTeardown.run(restoration, () -> fail("Unsafe selection"), () -> calls.add("dismissed"),
            () -> calls.add("rejected"), failure -> fail(failure));
        assertEquals(List.of("dismissed", "rejected"), calls);
    }
}
