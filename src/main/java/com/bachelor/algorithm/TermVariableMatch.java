package com.bachelor.algorithm;

import java.util.List;

class TermVariableMatch extends VariableMatch {

    private TermVariableMatch(Builder builder) {
        super(builder);
    }

    static class Builder extends VariableMatch.Builder<Builder> {
        @Override VariableMatch build() { return new TermVariableMatch(this); }
        @Override protected Builder self() { return this; }
    }

    /** A term variable covers exactly one subtree: the one starting right after matchEnd. */
    @Override
    protected List<Integer> variableEndCandidates(int matchEnd) {
        int start = matchEnd + 1;
        if (start >= subject.getChainSize() || !startsSubtree(start)) {
            return List.of();
        }
        // May equal chainSize for the single-variable pattern; the lookup then finds Kmp's empty match at n
        return List.of(subjectChain[start].getSubtree() + 1);
    }
}