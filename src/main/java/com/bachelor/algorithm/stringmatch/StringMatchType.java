package com.bachelor.algorithm.stringmatch;

import com.bachelor.algorithm.StringMatch;
import com.bachelor.config.Config;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.function.Function;

/** Available string matching algorithms for building the M-tables. */
public enum StringMatchType {

    KMP(_ -> new Kmp()),
    KARP_RABIN(executor -> new KarpRabin(executor, Config.isKarpRabinVerify()));

    private final Function<ExecutorService, StringMatch> constructor;

    StringMatchType(Function<ExecutorService, StringMatch> constructor) {
        this.constructor = constructor;
    }

    /** New instance per call: KarpRabin caches the subject hashes, so it must not be shared between pairs. */
    public StringMatch create(ExecutorService executor) {
        return constructor.apply(executor);
    }

    /** Accepts e.g. "kmp", "karp_rabin", "karp-rabin" (case-insensitive). */
    public static StringMatchType from(String value) {
        String normalized = value.trim().toUpperCase().replace('-', '_');
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Unknown com.bachelor.application.stringmatch.type '" + value
                    + "'. Valid values: " + Arrays.stream(values()).map(t -> t.name().toLowerCase()).toList());
        }
    }
}