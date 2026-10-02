package com.fadedmods.fadeddepths.world;

import com.fadedmods.fadeddepths.FadedDepths;
import com.fadedmods.fadeddepths.plan.TileOp;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Bounded main-thread work queue. Planning stays off this queue. */
public final class SquareBudgetQueue {
    public record ChunkKey(int x, int y) {}
    public static final class Job {
        public final String floorId;
        public final List<TileOp> tiles;
        public int cursor;
        public final List<ChunkKey> chunks;
        public int chunkCursor;
        public boolean metadataPending = true;
        public boolean failed;
        public String error = "";
        public long startedAt = System.nanoTime();
        public int applied;

        Job(String floorId, List<TileOp> tiles) {
            this.floorId = floorId;
            this.tiles = tiles;
            this.chunks = tiles.stream().map(t -> new ChunkKey(Math.floorDiv(t.x, 8), Math.floorDiv(t.y, 8))).distinct().toList();
        }

        public boolean done() {
            return failed || cursor >= tiles.size() && chunkCursor >= chunks.size() && !metadataPending;
        }
    }

    private final ArrayDeque<Job> jobs = new ArrayDeque<>();
    private int budget = FadedDepths.DEFAULT_OPS_PER_TICK;
    private long lastDrainNanos;
    private int lastOps;

    public void setBudget(int budget) {
        this.budget = Math.max(1, budget);
    }

    public void enqueue(String floorId, List<TileOp> tiles) {
        for (Job job : jobs) {
            if (job.floorId.equals(floorId)) {
                return;
            }
        }
        jobs.addLast(new Job(floorId, new ArrayList<>(tiles)));
    }

    public int depth() {
        return jobs.size();
    }

    public Job current() {
        return jobs.peekFirst();
    }

    public int drain(Consumer<TileOp> applyTile, Consumer<Job> onMetadata, Consumer<Job> onComplete) {
        return drain(job -> true, applyTile, onMetadata, onComplete);
    }

    public int drain(Predicate<Job> prepare, Consumer<TileOp> applyTile, Consumer<Job> onMetadata, Consumer<Job> onComplete) {
        return drain(prepare, applyTile, chunk -> {}, onMetadata, onComplete);
    }

    public int drain(Predicate<Job> prepare, Consumer<TileOp> applyTile, Consumer<ChunkKey> onChunk,
            Consumer<Job> onMetadata, Consumer<Job> onComplete) {
        long start = System.nanoTime();
        int ops = 0;
        Job prepared = null;
        while (ops < budget && !jobs.isEmpty()) {
            Job job = jobs.peekFirst();
            if (job.failed) {
                jobs.removeFirst();
                onComplete.accept(job);
                continue;
            }
            try {
                if (prepared != job && !prepare.test(job)) break; // Never block the main thread on loading.
                prepared = job;
            } catch (RuntimeException failure) {
                job.failed = true;
                job.error = String.valueOf(failure.getMessage());
                continue;
            }
            if (job.cursor < job.tiles.size()) {
                try {
                    applyTile.accept(job.tiles.get(job.cursor));
                    job.applied++;
                } catch (RuntimeException failure) {
                    job.failed = true;
                    job.error = String.valueOf(failure.getMessage());
                    jobs.removeFirst();
                    onComplete.accept(job);
                    break;
                }
                job.cursor++;
                ops++;
                continue;
            }
            if (job.metadataPending) {
                onMetadata.accept(job);
                job.metadataPending = false;
                ops++;
                if (job.failed) continue;
                if (ops >= budget) break;
            }
            if (job.chunkCursor < job.chunks.size()) {
                try { onChunk.accept(job.chunks.get(job.chunkCursor++)); }
                catch (RuntimeException failure) { job.failed = true; job.error = String.valueOf(failure.getMessage()); }
                ops++;
                break; // One native navigation/lighting finalization per tick.
            }
            if (job.done()) {
                jobs.removeFirst();
                onComplete.accept(job);
            }
        }
        lastOps = ops;
        lastDrainNanos = System.nanoTime() - start;
        return ops;
    }

    public long lastDrainNanos() {
        return lastDrainNanos;
    }

    public int lastOps() {
        return lastOps;
    }
}
