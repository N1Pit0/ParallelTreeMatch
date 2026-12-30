package com.bachelor.algorithm.stringmatch;

import com.bachelor.algorithm.StringMatch;
import com.bachelor.datastructure.MatchRegistry;
import com.bachelor.preprocess.*;
import com.bachelor.utils.*;
import java.util.concurrent.*;
import java.util.*;

import static com.bachelor.algorithm.stringmatch.StringMatchUtil.*;
import static com.bachelor.utils.TreeProcessingUtils.isSequenceVariableAt;

/**
 * Parallel Karp-Rabin search for one pattern part on Euler chains. Builds the same tables as Kmp.
 * <p>
 * Each chain entry becomes a number (label + type, exactly what isStrictMatch compares). The prefix
 * hashes of the subject are computed with a parallel scan over the operator
 * (a1, h1) ∘ (a2, h2) = (a1·a2, h1·a2 + h2) mod Q, where a = B^length and h = hash.
 * Afterwards every window is checked independently in O(1).
 * <p>
 * Relaxed boundaries (sequence variables) are handled as in Kmp: hashing finds the strict inner part,
 * then the boundaries are checked with isRelaxedMatch.
 * <p>
 * Not thread-safe: the subject hashes are cached, and matchString itself runs in parallel on the executor.
 * Use one instance per MTablesContainer and process the tables one after another.
 */
public class KarpRabin implements StringMatch {

    // Mersenne prime 2^31 - 1: values fit in 31 bits, so (multiplier, hash) can be packed into one long
    private static final long Q = (1L << 31) - 1;
    private static final long LOW_32 = 0xFFFFFFFFL;

    // Random base, chosen once per run. Must be the same for subject and pattern.
    private static final long BASE = ThreadLocalRandom.current().nextLong(256, Q);

    private final ExecutorService executor;
    private final boolean verifyHits;

    // Cache: the subject is the same for all tables, so its prefix hashes are computed only once
    private EulerChain hashedSubject;
    private long[] subjectPrefix;

    /**
     * @param verifyHits true: every hash hit is checked entry by entry (always exact, same results as Kmp).
     *                   false: hash only (faster, but a collision can produce a wrong match).
     */
    public KarpRabin(ExecutorService executor, boolean verifyHits) {
        this.executor = executor;
        this.verifyHits = verifyHits;
    }

    @Override
    public boolean parallelInternally() {
        return true;
    }

    @Override
    public Map<Integer, MatchRegistry> matchString(EulerChain subject, EulerChain pattern, int patStart, int patEnd) {
        int n = subject.getChainSize();
        ConcurrentHashMap<Integer, MatchRegistry> matches = new ConcurrentHashMap<>();

        // Empty part (only for the single-variable pattern): matches everywhere as [p, p-1], including p = n
        if (patEnd < patStart) {
            ExecutorBarrierUtils.forEachIndex(executor, n + 1, p -> matches.put(p, createMatch(p, p - 1)));
            return matches;
        }

        if (patStart < 0 || patEnd >= pattern.getChainSize()) {
            return matches;
        }

        boolean relaxFirst = isSequenceVariableAt(pattern, patStart - 1);
        boolean relaxLast = isSequenceVariableAt(pattern, patEnd + 1);
        int innerStart = relaxFirst ? patStart + 1 : patStart;
        int innerEnd = relaxLast ? patEnd - 1 : patEnd;

        // Part of length 1 or 2 without a strict inner part: check every position directly
        if (innerStart > innerEnd) {
            int length = patEnd - patStart + 1;
            int windows = n - length + 1;
            if (windows > 0) {
                ExecutorBarrierUtils.forEachIndex(executor, windows, s -> {
                    for (int k = 0; k < length; k++) {
                        if (!isRelaxedMatch(subject, s + k, pattern, patStart + k)) {
                            return;
                        }
                    }
                    matches.put(s, createMatch(s, s + length - 1));
                });
            }
            return matches;
        }

        int innerLength = innerEnd - innerStart + 1;
        if (innerLength > n) {
            return matches;
        }

        long[] prefix = subjectPrefix(subject);

        // Hash of the inner part and B^innerLength, sequential: the pattern part is short
        long hash = 0;
        long power = 1;
        for (int k = 0; k < innerLength; k++) {
            hash = modQ(hash * BASE + symbol(pattern, innerStart + k));
            power = modQ(power * BASE);
        }
        long patternHash = hash;
        long powLength = power;

        // Every window independently: hash(i .. i+len-1) = H(0..i+len-1) - H(0..i-1) · B^len
        int windows = n - innerLength + 1;
        ExecutorBarrierUtils.forEachIndex(executor, windows, i -> {
            long upToEnd = hashOf(prefix[i + innerLength - 1]);
            long beforeStart = (i == 0) ? 0 : hashOf(prefix[i - 1]);
            long windowHash = modQ(upToEnd + Q - modQ(beforeStart * powLength));
            if (windowHash != patternHash) {
                return;
            }
            if (verifyHits && !innerMatches(subject, i, pattern, innerStart, innerLength)) {
                return;
            }

            int start = i - (relaxFirst ? 1 : 0);
            int end = i + innerLength - 1 + (relaxLast ? 1 : 0);
            if (start < 0 || end >= n) {
                return;
            }
            if (relaxFirst && !isRelaxedMatch(subject, start, pattern, patStart)) {
                return;
            }
            if (relaxLast && !isRelaxedMatch(subject, end, pattern, patEnd)) {
                return;
            }
            matches.put(start, createMatch(start, end));
        });
        return matches;
    }

    /** prefix[i] = packed (B^(i+1), hash of entries 0..i). Computed once per subject. */
    private long[] subjectPrefix(EulerChain subject) {
        if (subject != hashedSubject) {
            int n = subject.getChainSize();
            long[] states = new long[n];
            ExecutorBarrierUtils.forEachIndex(executor, n, i -> states[i] = pack(BASE, symbol(subject, i)));
            ParallelScan.inclusiveScan(executor, states, KarpRabin::combine);
            subjectPrefix = states;
            hashedSubject = subject;
        }
        return subjectPrefix;
    }

    /** Exact check of the strict inner part (removes hash collisions). */
    private static boolean innerMatches(EulerChain subject, int subjStart, EulerChain pattern, int patStart, int length) {
        for (int k = 0; k < length; k++) {
            if (!isStrictMatch(subject, subjStart + k, pattern, patStart + k)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Number for a chain entry: label and type, like isStrictMatch. Always in [1, 2^27), so below Q.
     * Different labels could get the same number only through a hashCode collision; with verifyHits
     * this can never produce a wrong match.
     */
    private static long symbol(EulerChain chain, int pos) {
        SubNode node = chain.getChain()[pos];
        Object label = chain.getT()[node.getNodeInfo()].getLabel();
        long labelCode = Math.floorMod(Objects.hashCode(label), 1 << 24);
        return (labelCode << 3) + node.getType().ordinal() + 1;
    }

    /** (a1, h1) ∘ (a2, h2) = (a1·a2 mod Q, (h1·a2 + h2) mod Q). Associative, not commutative. */
    private static long combine(long left, long right) {
        long a1 = left >>> 32;
        long h1 = left & LOW_32;
        long a2 = right >>> 32;
        long h2 = right & LOW_32;
        return pack(modQ(a1 * a2), modQ(h1 * a2 + h2));
    }

    private static long pack(long multiplier, long hash) {
        return (multiplier << 32) | hash;
    }

    private static long hashOf(long packed) {
        return packed & LOW_32;
    }

    /**
     * x mod (2^31 - 1) for 0 <= x < 2^63, without '%'.
     * Two folds are needed: after the first one the value can still be about 2Q.
     */
    private static long modQ(long x) {
        x = (x & Q) + (x >>> 31);
        x = (x & Q) + (x >>> 31);
        return x >= Q ? x - Q : x;
    }
}