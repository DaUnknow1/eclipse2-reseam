package io.github.somilkhan.instaeclipse2.utils.hooks;

import static org.junit.Assert.*;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.Test;

public class StartupSchedulerTest {
    @Test public void partitionIsRoundRobinAndCoversEveryStepOnce() {
        List<Set<String>> p = StartupScheduler.partition(List.of("a", "b", "c", "d", "e"), 2);
        assertEquals(List.of("a", "c", "e"), List.copyOf(p.get(0)));
        assertEquals(List.of("b", "d"), List.copyOf(p.get(1)));
        assertEquals(1, StartupScheduler.partition(List.of("a"), 4).size()); // never empty chunks
    }

    @Test public void runParallelRunsEveryChunkAndIsolatesFailures() {
        Set<String> seen = ConcurrentHashMap.newKeySet();
        boolean done = StartupScheduler.runParallel(StartupScheduler.partition(List.of("a", "b", "c"), 3), chunk -> {
            seen.addAll(chunk);
            if (chunk.contains("b")) throw new IllegalStateException("boom");
        }, 5_000);
        assertTrue(done);
        assertEquals(Set.of("a", "b", "c"), seen);
    }

    @Test public void runParallelReturnsAtTheDeadlineWithoutWaitingForALateWorker() {
        AtomicBoolean release = new AtomicBoolean();
        long t0 = System.nanoTime();
        boolean done = StartupScheduler.runParallel(StartupScheduler.partition(List.of("slow", "fast"), 2), chunk -> {
            if (chunk.contains("slow")) while (!release.get()) Thread.yield();
        }, 100);
        release.set(true);
        assertFalse(done);
        assertTrue((System.nanoTime() - t0) / 1_000_000L < 3_000);
    }

    @Test public void resolveOnlyScopesTheStepsToTheWorkerThread() {
        assertFalse(StartupScheduler.resolveOnly());
        assertTrue(StartupScheduler.wants("anything")); // normal thread owns everything
        StartupScheduler.asResolveOnly(Set.of("Hook.part"), () -> {
            assertTrue(StartupScheduler.resolveOnly());
            assertTrue(StartupScheduler.wants("Hook.part"));
            assertTrue(StartupScheduler.wants("Hook"));      // base name of an owned part
            assertFalse(StartupScheduler.wants("Hook.other"));
            assertFalse(StartupScheduler.wants("Other"));
        });
        assertFalse(StartupScheduler.resolveOnly()); // cleared even though body ran
    }
}
