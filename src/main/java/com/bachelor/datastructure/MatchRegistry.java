package com.bachelor.datastructure;

import java.util.*;

public class MatchRegistry extends SpliceableList<MatchInterval> {
    public int matchStart;

    public MatchRegistry() { }

    public MatchRegistry(int matchStart) {
        this.matchStart = matchStart;
    }

    public void addMatchIntervalToCurrentNode(MatchInterval interval) {
        add(interval);
    }

    /** O(1): appends all intervals of {@code other} (no copying). {@code other} becomes empty. */
    public void concat(MatchRegistry other) {
        splice(other);
    }

    /** Kept for compatibility. The registry itself is the list now. */
    public SpliceableList<MatchInterval> getMatchIntervals() {
        return this;
    }

    /** Total number of replacements over all intervals: O(#intervals). */
    public int variableReplacementCount() {
        int total = 0;
        for (MatchInterval mi : this) total += mi.size();
        return total;
    }

    /**
     * Flattened view: iterates every VariableReplacement of every interval in order,
     * including intervals that were spliced in from other registries.
     */
    public Iterable<VariableReplacement> variableReplacements() {
        return this::variableReplacementIterator;
    }

    public Iterator<VariableReplacement> variableReplacementIterator() {
        return new Iterator<>() {
            private final Iterator<MatchInterval> outer = MatchRegistry.this.iterator();
            private Iterator<VariableReplacement> inner = Collections.emptyIterator();
            private Iterator<VariableReplacement> lastInner;

            @Override
            public boolean hasNext() {
                while (!inner.hasNext()) {
                    if (!outer.hasNext()) return false;
                    inner = outer.next().iterator();
                }
                return true;
            }

            @Override
            public VariableReplacement next() {
                if (!hasNext()) throw new NoSuchElementException();
                lastInner = inner;
                return inner.next();
            }

            @Override
            public void remove() {
                if (lastInner == null) throw new IllegalStateException();
                lastInner.remove();
                lastInner = null;
            }
        };
    }

    @Override public boolean equals(Object o) { return this == o; }
    @Override public int hashCode() { return System.identityHashCode(this); }

    @Override
    public String toString() {
        return "matchStart=" + matchStart + " matchIntervals=" + super.toString();
    }
}