package com.bachelor.datastructure;

import java.util.List;

/**
 * One partial match [matchStart, matchEnd] with its variable replacements. Immutable.
 * Extending a match creates a new interval; the old one stays unchanged and can still be shared.
 */
public final class MatchInterval {
    public final int matchStart;
    public final int matchEnd;
    private final Replacements replacements;

    private MatchInterval(Builder builder) {
        this.matchStart = builder.matchStart;
        this.matchEnd = builder.matchEnd;
        this.replacements = builder.replacements;
    }

    /** The shared, unflattened replacements. Use this when building new intervals (O(1)). */
    public Replacements replacements() {
        return replacements;
    }

    /** Flattened copy in order. O(number of replacements). Use only for output. */
    public List<VariableReplacement> getFlattenedVariableReplacements() {
        return replacements.toList();
    }

    @Override public int hashCode() { return System.identityHashCode(this); }

    @Override
    public String toString() {
        return "matchStart=" + matchStart + " matchEnd=" + matchEnd
                + ", variableReplacements=" + getFlattenedVariableReplacements();
    }

    public static class Builder {
        private int matchStart;
        private int matchEnd;
        private Replacements replacements = Replacements.EMPTY;

        public Builder matchStart(int matchStart)               { this.matchStart = matchStart; return this; }
        public Builder matchEnd(int matchEnd)                   { this.matchEnd = matchEnd; return this; }
        public Builder replacements(Replacements replacements)  { this.replacements = replacements; return this; }
        public MatchInterval build()                            { return new MatchInterval(this); }
    }
}