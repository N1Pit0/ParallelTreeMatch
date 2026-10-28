package com.bachelor.algorithm;

import com.bachelor.datastructure.*;
import com.bachelor.preprocess.*;
import com.bachelor.utils.*;

import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ExecutorService;
import java.util.*;

class MTableMerger {
    private final MTablesContainer mTablesContainer;
    private final ExecutorService executor;
    private final EulerChain subject;
    private final EulerChain pattern;

    private MTableMerger(MTablesContainer mTablesContainer, ExecutorService executor) {
        this.mTablesContainer = mTablesContainer;
        this.executor = executor;
        this.subject = mTablesContainer.getSubject();
        this.pattern = mTablesContainer.getPattern();
    }

    static Collection<Match> computeAndMergeMTables(MTablesContainer mTablesContainer, ExecutorService executor) {
        MTableMerger merger = new MTableMerger(mTablesContainer, executor);
        merger.mergeTables();
        return merger.collectMatches();
    }

    //TODO: incorporate the logic into validateFinalResults to improve the performance
    private Collection<Match> collectMatches() {
        Collection<Match> matches = new LinkedList<>();

        for (int start : mTablesContainer.entryPositions(0)) {
            MatchRegistry registry = mTablesContainer.readPermutationsFromTable(0, start);
            if (registry == null || registry.isEmpty()) {
                continue;
            }

            for (MatchInterval interval : registry.getMatchIntervals()) {
                String subtree = TreeProcessingUtils.getReplacementForVar(subject, registry.matchStart, interval.matchEnd + 1);
                matches.add(new Match(registry.matchStart, interval.matchEnd, subtree, interval.getVariableReplacements()));
            }
        }
        return matches;
    }

    private void mergeTables() {
        int tableCount = mTablesContainer.getLength();

        // Round with offset 2^(l-1): table i absorbs table i + offset, for i = 0, 2·offset, 4·offset, ...
        for (int offset = 1; offset < tableCount; offset *= 2) {
            List<VariableMatch> tasks = new ArrayList<>();

            for (int tableIdx = 0; tableIdx + offset < tableCount; tableIdx += 2 * offset) {
                int nextTableIdx = tableIdx + offset;
                for (int subjPos : mTablesContainer.entryPositions(tableIdx)) {
                    tasks.add(MatchingAlgorithmFactory.create(mTablesContainer, subject, pattern, tableIdx, nextTableIdx, subjPos));
                }
            }

            // All tasks of a round are independent (different tables, or different entries of the same table)
            ExecutorBarrierUtils.forEachIndex(executor, tasks.size(), i -> tasks.get(i).run());
        }
    }
}