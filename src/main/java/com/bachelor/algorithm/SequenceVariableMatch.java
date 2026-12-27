package com.bachelor.algorithm;

import java.util.ArrayList;
import java.util.List;

import static com.bachelor.preprocess.NodeType.DUMMY;

/**
 * A sequence variable covers zero or more consecutive siblings (a flat sequence).
 * <p>
 * In the pattern chain the variable is surrounded by two occurrences of its father: p.tour[k] (end of the
 * current part) and p.tour[k+1] (start of the next part).
 * - Zero siblings: both occurrences fall on the same subject position, so the next part starts at matchEnd.
 *   This includes f(N) against the constant f, because f() is identified with f.
 * - One or more: jump over a sibling with subtree + 1, which lands on the father's next occurrence.
 *   If that is a DUMMY, another sibling follows and the walk continues. LAST means no siblings are left.
 */
class SequenceVariableMatch extends VariableMatch {

    private SequenceVariableMatch(Builder builder) {
        super(builder);
    }

    static class Builder extends VariableMatch.Builder<Builder> {
        @Override VariableMatch build() { return new SequenceVariableMatch(this); }
        @Override protected Builder self() { return this; }
    }

    @Override
    protected List<Integer> variableEndCandidates(int matchEnd) {
        int chainSize = subject.getChainSize();
        // Pattern is just the variable, so it has no father and no siblings. Sequences are flat, so (t) = t,
        // and only a one-element sequence can equal a subtree: it behaves exactly like a term variable.
        // PROVISIONAL: depends on whether the draft allows a sequence variable as a whole pattern.
        boolean wholePattern = pattern.getChainSize() == 1;

        List<Integer> ends = new ArrayList<>();
        if (!wholePattern) {
            ends.add(matchEnd);   // zero siblings
        }

        int childStart = matchEnd + 1;
        while (childStart < chainSize && startsSubtree(childStart)) {
            int afterChild = subjectChain[childStart].getSubtree() + 1;
            ends.add(afterChild);
            if (wholePattern || afterChild >= chainSize || subjectChain[afterChild].getType() != DUMMY) {
                break;
            }
            childStart = afterChild + 1;   // next sibling
        }
        return ends;
    }
}