package com.bachelor.datastructure;

import java.util.Collection;

public class MatchInterval extends SpliceableList<VariableReplacement> {
    public int matchStart;
    public int matchEnd;

    private MatchInterval(Builder builder) {
        this.matchStart = builder.matchStart;
        this.matchEnd = builder.matchEnd;
    }

    public void addToVariableReplacements(VariableReplacement vr) {
        add(vr);
    }

    /** Copies elements: O(n). Use {@link #spliceVariableReplacements} when possible. */
    public void addAllToVariableReplacements(Collection<? extends VariableReplacement> c) {
        addAll(c);
    }

    /** O(1): moves other's replacements behind this one's. {@code other} becomes empty. */
    public void spliceVariableReplacements(MatchInterval other) {
        splice(other);
    }

    /** Kept for compatibility. The interval itself is the list now. */
    public SpliceableList<VariableReplacement> getVariableReplacements() {
        return this;
    }

    @Override public boolean equals(Object o) { return this == o; }
    @Override public int hashCode() { return System.identityHashCode(this); }

    @Override
    public String toString() {
        return "matchStart=" + matchStart + " matchEnd=" + matchEnd
                + ", variableReplacements=" + super.toString();
    }

    public static class Builder {
        private int matchStart;
        private int matchEnd;

        public Builder matchStart(int matchStart) { this.matchStart = matchStart; return this; }
        public Builder matchEnd(int matchEnd)     { this.matchEnd = matchEnd;     return this; }
        public MatchInterval build()              { return new MatchInterval(this); }
    }
}