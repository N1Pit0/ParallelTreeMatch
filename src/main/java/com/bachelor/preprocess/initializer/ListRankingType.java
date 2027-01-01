package com.bachelor.preprocess.initializer;

import com.bachelor.preprocess.EulerChain;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.function.BiConsumer;

/**
 * Available list ranking algorithms for the preprocessing (computing every chain entry's cost).
 * Both produce identical costs; they differ only in work and number of barriers.
 */
public enum ListRankingType {

    /** Pointer jumping as in the paper: O(n log n) work, ceil(log2 n) rounds. */
    WYLLIE(WyllieListRanking::createAndRunNewInstance),

    /** Sparse ruling set: O(n) work, 2 parallel phases. */
    RULING_SET(RulingSetListRanking::createAndRunNewInstance);

    private final BiConsumer<ExecutorService, EulerChain> algorithm;

    ListRankingType(BiConsumer<ExecutorService, EulerChain> algorithm) {
        this.algorithm = algorithm;
    }

    public void run(ExecutorService executor, EulerChain eulerChain) {
        algorithm.accept(executor, eulerChain);
    }

    /** Accepts e.g. "wyllie", "ruling_set"(case-insensitive). */
    public static ListRankingType from(String value) {
        String normalized = value.trim().toUpperCase().replace('-', '_');
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Unknown com.bachelor.application.listranking.type '" + value
                    + "'. Valid values: " + Arrays.stream(values()).map(t -> t.name().toLowerCase()).toList());
        }
    }
}