package io.github.somilkhan.instaeclipse2.utils.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class HookInstallCoordinatorTest {
    @Test
    public void allowsOnlyOneSweepPerProcess() {
        HookInstallCoordinator coordinator = new HookInstallCoordinator();

        assertEquals(HookInstallCoordinator.State.NOT_STARTED, coordinator.getState());
        assertTrue(coordinator.tryStart());
        assertFalse(coordinator.tryStart());
        assertEquals(HookInstallCoordinator.State.RUNNING, coordinator.getState());
        assertTrue(coordinator.markComplete());
        assertFalse(coordinator.tryStart());
        assertEquals(HookInstallCoordinator.State.COMPLETE, coordinator.getState());
    }

    @Test
    public void failedSweepCannotBeReportedAsCompleteOrRestartedInSameProcess() {
        HookInstallCoordinator coordinator = new HookInstallCoordinator();

        assertTrue(coordinator.tryStart());
        assertTrue(coordinator.markFailed());
        assertFalse(coordinator.markComplete());
        assertFalse(coordinator.tryStart());
        assertEquals(HookInstallCoordinator.State.FAILED, coordinator.getState());
    }

    @Test
    public void completionAndFailureRequireRunningState() {
        HookInstallCoordinator coordinator = new HookInstallCoordinator();

        assertFalse(coordinator.markComplete());
        assertFalse(coordinator.markFailed());
        assertEquals(HookInstallCoordinator.State.NOT_STARTED, coordinator.getState());
    }

    @Test
    public void entryIsClaimedOncePerProcessEvenUnderRace() throws Exception {
        HookInstallCoordinator coordinator = new HookInstallCoordinator();
        java.util.concurrent.atomic.AtomicInteger wins = new java.util.concurrent.atomic.AtomicInteger();
        java.util.concurrent.CountDownLatch go = new java.util.concurrent.CountDownLatch(1);
        Thread[] ts = new Thread[8];
        for (int i = 0; i < ts.length; i++) {
            ts[i] = new Thread(() -> {
                try { go.await(); } catch (InterruptedException ignored) { }
                if (coordinator.tryClaimEntry()) wins.incrementAndGet();
            });
            ts[i].start();
        }
        go.countDown();
        for (Thread t : ts) t.join();
        assertEquals(1, wins.get());
        assertFalse(coordinator.tryClaimEntry());
        // Entry claim is independent of the sweep state machine.
        assertTrue(coordinator.tryStart());
    }
}
