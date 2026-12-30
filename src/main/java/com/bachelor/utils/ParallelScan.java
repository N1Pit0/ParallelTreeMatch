package com.bachelor.utils;

import java.util.concurrent.ExecutorService;
import java.util.function.LongBinaryOperator;

/**
 * Parallel inclusive prefix scan on the given executor (blocked three-phase scheme).
 * <p>
 * 1. Each block scans its own elements sequentially and records its total (parallel over blocks).
 * 2. The block totals are scanned sequentially (only about 4 · threads values).
 * 3. Each block except the first combines the total of all previous blocks into its elements (parallel).
 * <p>
 * Work O(n), time O(n/p + p). The operator must be associative; it does NOT have to be commutative,
 * the order of operands is always preserved (earlier elements on the left).
 */
public final class ParallelScan {

    private ParallelScan() {
    }

    /** In place: a[i] = a[0] ∘ a[1] ∘ ... ∘ a[i]. */
    public static void inclusiveScan(ExecutorService executor, long[] a, LongBinaryOperator op) {
        int n = a.length;
        if (n == 0) {
            return;
        }

        int maxBlocks = Math.min(n, 4 * Parallelism.of(executor));
        int blockSize = (n + maxBlocks - 1) / maxBlocks;
        int blockCount = (n + blockSize - 1) / blockSize;
        long[] blockTotals = new long[blockCount];

        // Phase 1: local scan per block (one task per block, so minimum block size 1)
        ExecutorBarrierUtils.forEachIndex(executor, blockCount, 1, b -> {
            int lo = b * blockSize;
            int hi = Math.min(n, lo + blockSize);
            for (int i = lo + 1; i < hi; i++) {
                a[i] = op.applyAsLong(a[i - 1], a[i]);
            }
            blockTotals[b] = a[hi - 1];
        });

        // Phase 2: blockTotals[b] becomes the combination of blocks 0..b (sequential, few values)
        for (int b = 1; b < blockCount; b++) {
            blockTotals[b] = op.applyAsLong(blockTotals[b - 1], blockTotals[b]);
        }

        // Phase 3: add everything before the block to its elements (block 0 is already final)
        ExecutorBarrierUtils.forEachIndex(executor, blockCount - 1, 1, j -> {
            int b = j + 1;
            long offset = blockTotals[b - 1];
            int lo = b * blockSize;
            int hi = Math.min(n, lo + blockSize);
            for (int i = lo; i < hi; i++) {
                a[i] = op.applyAsLong(offset, a[i]);
            }
        });
    }
}