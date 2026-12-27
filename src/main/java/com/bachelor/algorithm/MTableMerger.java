package com.bachelor.algorithm;

import com.bachelor.datastructure.*;
import com.bachelor.preprocess.*;
import com.bachelor.utils.*;
import java.util.*;
import java.util.concurrent.ExecutorService;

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

    private List<Match> collectMatches() {
        List<Match> matches = new LinkedList<>();

        for (int start : mTablesContainer.entryPositions(0)) {
            MatchRegistry registry = mTablesContainer.readPermutationsFromTable(0, start);
            if (registry == null || registry.isEmpty()) {
                continue;
            }

            for (MatchInterval interval : registry.getMatchIntervals()) {
                String subtree = TreeProcessingUtils.getReplacementForVar(subject, registry.matchStart, interval.matchEnd + 1);
                matches.addLast(new Match(registry.matchStart, interval.matchEnd, subtree, interval.getFlattenedVariableReplacements()));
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

            // Each task writes only its own entry; entries of the absorbed tables are only read
            ExecutorBarrierUtils.forEachIndex(executor, tasks.size(), i -> tasks.get(i).run());

            // After the barrier: absorbed tables are never read again, so free them here (single-threaded)
            for (int tableIdx = 0; tableIdx + offset < tableCount; tableIdx += 2 * offset) {
                mTablesContainer.clearTable(tableIdx + offset);
            }
        }
    }
}