package com.bachelor.algorithm.stringmatch;

import com.bachelor.algorithm.StringMatch;
import com.bachelor.datastructure.*;
import com.bachelor.preprocess.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static com.bachelor.algorithm.stringmatch.StringMatchUtil.*;
import static com.bachelor.utils.TreeProcessingUtils.isSequenceVariableAt;

/**
 * Knuth-Morris-Pratt search for one pattern part (based on the implementation by William Fiset).
 * <p>
 * Node comparison: same label, and the node types must agree on two sides:
 * "is there a child before this occurrence" and "is there a child after it".
 * A side that touches a sequence variable in the pattern is not checked, because the variable may cover
 * zero or more children. Without sequence variables this is exactly the old type equality.
 * A LEAF may match a relaxed non-LEAF occurrence on purpose: f() is identified with the constant f.
 * <p>
 * Relaxed occurrences can only be the first or last position of a part (the father occurrences around a
 * variable). KMP needs an exact equality, so it runs strictly on the inner part and the relaxed
 * boundaries are checked afterwards.
 */
public class Kmp implements StringMatch {

    public Map<Integer, MatchRegistry> matchString(EulerChain subject, EulerChain pattern, int patStart, int patEnd) {
        int subjectChainSize = subject.getChainSize();
        ConcurrentHashMap<Integer, MatchRegistry> matches = new ConcurrentHashMap<>();

        // Empty part (only for the single-variable pattern): matches everywhere as [p, p-1], including p = n
        if (patEnd < patStart) {
            for (int p = 0; p <= subjectChainSize; p++) {
                matches.put(p, createMatch(p, p - 1));
            }
            return matches;
        }

        if (patStart < 0 || patEnd >= pattern.getChainSize()) {
            return matches;
        }

        boolean relaxFirst = isSequenceVariableAt(pattern, patStart - 1);
        boolean relaxLast = isSequenceVariableAt(pattern, patEnd + 1);
        int innerStart = relaxFirst ? patStart + 1 : patStart;
        int innerEnd = relaxLast ? patEnd - 1 : patEnd;

        // Part of length 1 or 2 without a strict inner part: check every position directly, O(n)
        if (innerStart > innerEnd) {
            int length = patEnd - patStart + 1;
            for (int s = 0; s + length <= subjectChainSize; s++) {
                boolean ok = true;
                for (int k = 0; k < length && ok; k++) {
                    ok = isRelaxedMatch(subject, s + k, pattern, patStart + k);
                }
                if (ok) {
                    matches.put(s, createMatch(s, s + length - 1));
                }
            }
            return matches;
        }

        // Strict KMP on the inner part
        int innerLength = innerEnd - innerStart + 1;
        int[] failure = failureFunction(pattern, innerStart, innerEnd);
        int matched = 0;

        for (int i = 0; i < subjectChainSize; i++) {
            while (matched > 0 && !isStrictMatch(subject, i, pattern, innerStart + matched)) {
                matched = failure[matched - 1];
            }
            if (isStrictMatch(subject, i, pattern, innerStart + matched)) {
                matched++;
            }
            if (matched == innerLength) {
                int start = (i - innerLength + 1) - (relaxFirst ? 1 : 0);
                int end = i + (relaxLast ? 1 : 0);
                if (start >= 0 && end < subjectChainSize
                        && (!relaxFirst || isRelaxedMatch(subject, start, pattern, patStart))
                        && (!relaxLast || isRelaxedMatch(subject, end, pattern, patEnd))) {
                    matches.put(start, createMatch(start, end));
                }
                matched = failure[matched - 1];   // continue for overlapping matches
            }
        }
        return matches;
    }

    /** failure[i] = length of the longest proper prefix of [from, from + i] that is also a suffix of it. */
    private static int[] failureFunction(EulerChain pattern, int from, int to) {
        int length = to - from + 1;
        int[] failure = new int[length];
        int k = 0;
        for (int i = 1; i < length; i++) {
            while (k > 0 && !isStrictMatch(pattern, from + i, pattern, from + k)) {
                k = failure[k - 1];
            }
            if (isStrictMatch(pattern, from + i, pattern, from + k)) {
                k++;
            }
            failure[i] = k;
        }
        return failure;
    }
}