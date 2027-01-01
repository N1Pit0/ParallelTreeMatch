package com.bachelor.utils;

import com.bachelor.config.Config;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;

public class ExecutorBarrierUtils {

    /** Blocks smaller than this are not worth splitting further. */
    // this needs benchmarking for tuning the number well
    private static final int MIN_BLOCK_SIZE = 8;

    /** More blocks than threads, so a delayed thread doesn't hold everyone up. */
    private static final int BLOCKS_PER_THREAD = 4;

    /**
     * Runs every action for every i in [0, count), split into a few large blocks.
     * Uses the default minimum block size, which suits cheap per-index work.
     */
    public static void forEachIndex(ExecutorService executor, int count, IntConsumer... actions) {
        forEachIndex(executor, count, MIN_BLOCK_SIZE, actions);
    }

    /**
     * Same as above with an explicit minimum block size.
     * Use 1 when a single index is already expensive (e.g. one KMP run per table, one scan block per index),
     * so that every index can become its own task.
     * Returns only after all indices have been processed, so it also acts as a barrier.
     * If everything fits into one block, it runs directly on the calling thread.
     */
    public static void forEachIndex(ExecutorService executor, int count, int minBlockSize, IntConsumer... actions) {
        if (count <= 0) {
            return;
        }
        if (minBlockSize < 1) {
            throw new IllegalArgumentException("minBlockSize must be at least 1, was " + minBlockSize);
        }

        int maxBlocks = Parallelism.of(executor) * BLOCKS_PER_THREAD;
        int blockCount = Math.max(1, Math.min(maxBlocks, count / minBlockSize));
        List<Runnable> tasks = getRunnables(count, blockCount, actions);

        //TODO: When a task size is 1 Timeout is not used. If it hangs no timeout exception is thrown
        if (tasks.size() == 1) {
            tasks.getFirst().run();
            return;
        }
        invokeAll(executor, tasks);
    }

    private static List<Runnable> getRunnables(int count, int blockCount, IntConsumer[] actions) {
        int blockSize = Math.ceilDiv(count, blockCount);

        List<Runnable> tasks = new ArrayList<>(blockCount);
        for (int from = 0; from < count; from += blockSize) {
            int start = from;
            int end = Math.min(count, from + blockSize);
            tasks.add(() -> {
                for (int i = start; i < end; i++) {
                    for (IntConsumer action : actions) {
                        action.accept(i);
                    }
                }
            });
        }
        return tasks;
    }

    public static void invokeAll(ExecutorService executor, List<Runnable> tasks, int timeout) {
        List<Future<?>> futures = tasks.stream()
                .<Future<?>>map(executor::submit)
                .collect(Collectors.toCollection(LinkedList::new));

        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeout);
        try {
            for (Future<?> future : futures) {
                long remaining = deadline - System.nanoTime();
                future.get(Math.max(remaining, 0), TimeUnit.NANOSECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            cancelAll(futures);
            throw new RuntimeException("Interrupted while waiting for tasks", e);
        } catch (ExecutionException e) {
            cancelAll(futures);
            throw new RuntimeException("Task failed: " + e.getCause().getMessage(), e.getCause());
        } catch (TimeoutException e) {
            cancelAll(futures);
            throw new RuntimeException("Tasks did not finish within " + timeout + " milliseconds", e);
        }
    }

    private static void cancelAll(List<Future<?>> futures) {
        futures.forEach(f -> f.cancel(true));
    }

    public static void invokeAll(ExecutorService executor, List<Runnable> tasks) {
        invokeAll(executor, tasks, Config.getThreadTimeout());
    }
}