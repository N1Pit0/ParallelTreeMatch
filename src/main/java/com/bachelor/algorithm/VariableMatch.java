package com.bachelor.algorithm;

import com.bachelor.datastructure.*;
import com.bachelor.preprocess.*;
import com.bachelor.utils.TreeProcessingUtils;
import java.util.*;

import static com.bachelor.preprocess.NodeType.*;

public abstract class VariableMatch implements Runnable {
    protected final MTablesContainer mTablesContainer;
    protected final int tableIdx;
    protected final int subjPos;
    protected final int nextTableIdx;
    protected final SubNode[] subjectChain;
    protected final EulerChain subject;
    protected final EulerChain pattern;
    protected final Variable variableToBeReplaced;

    VariableMatch(Builder<?> builder) {
        this.mTablesContainer = builder.mTablesContainer;
        this.tableIdx = builder.tableIdx;
        this.subjPos = builder.subjPos;
        this.nextTableIdx = builder.nextTableIdx;
        this.subject = builder.subject;
        this.subjectChain = subject.getChain();
        this.pattern = builder.pattern;
        this.variableToBeReplaced = pattern.getInputArray().getVariableWithIndex(nextTableIdx - 1);
    }

    abstract static class Builder<T extends Builder<T>> {
        protected MTablesContainer mTablesContainer;
        protected int tableIdx;
        protected int subjPos;
        protected int nextTableIdx;
        protected EulerChain subject;
        protected EulerChain pattern;

        T mTablesContainer(MTablesContainer mTablesContainer) { this.mTablesContainer = mTablesContainer; return self(); }
        T subject(EulerChain subject)                         { this.subject = subject; return self(); }
        T pattern(EulerChain pattern)                         { this.pattern = pattern; return self(); }
        T tableIdx(int tableIdx)                              { this.tableIdx = tableIdx; return self(); }
        T subjPos(int subjPos)                                { this.subjPos = subjPos; return self(); }
        T nextTableIndex(int nextTableIdx)                    { this.nextTableIdx = nextTableIdx; return self(); }

        abstract VariableMatch build();

        protected abstract T self();
    }

    @Override
    public void run() {
        if (!extendMatch()) {
            mTablesContainer.clearTableEntry(tableIdx, subjPos);
        }
    }

    /**
     * Extends every interval of this entry over the variable and into the next table.
     * Every combination (current interval, variable end, next interval) becomes one new interval.
     * <p>
     * Thread safety: this task is the only one that modifies entry (tableIdx, subjPos) in this round.
     * Entries of the next table may be read by several tasks; intervals and replacements are immutable,
     * so they are shared instead of copied.
     */
    public boolean extendMatch() {
        MatchRegistry registry = mTablesContainer.readPermutationsFromTable(tableIdx, subjPos);
        if (registry == null || registry.isEmpty()) {
            return false;
        }

        List<MatchInterval> extended = new ArrayList<>();
        for (MatchInterval current : registry) {
            for (int variableEnd : variableEndCandidates(current.matchEnd)) {
                MatchRegistry next = mTablesContainer.readPermutationsFromTable(nextTableIdx, variableEnd);
                if (next == null || next.isEmpty()) {
                    continue;
                }
                // Variable covers [matchEnd + 1, variableEnd), empty for a zero-length sequence
                String text = TreeProcessingUtils.getReplacementForVar(subject, current.matchEnd + 1, variableEnd);
                Replacements variable = Replacements.of(new VariableReplacement(variableToBeReplaced, text));
                for (MatchInterval nextInterval : next) {
                    extended.add(combine(current, variable, nextInterval));
                }
            }
        }

        registry.replaceIntervals(extended);
        return !extended.isEmpty();
    }

    /**
     * Subject positions where the next table must start, given that the current part ends at matchEnd.
     * The variable then covers [matchEnd + 1, candidate).
     */
    protected abstract List<Integer> variableEndCandidates(int matchEnd);

    protected boolean startsSubtree(int pos) {
        NodeType type = subjectChain[pos].getType();
        return type == FIRST || type == LEAF;
    }

    /** O(1): shares the replacements of both intervals (current + variable + next), nothing is copied. */
    private static MatchInterval combine(MatchInterval current, Replacements variable, MatchInterval next) {
        return new MatchInterval.Builder()
                .matchStart(current.matchStart)
                .matchEnd(next.matchEnd)
                .replacements(current.replacements().append(variable).append(next.replacements()))
                .build();
    }
}