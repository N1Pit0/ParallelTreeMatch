package com.bachelor.algorithm;

import com.bachelor.datastructure.*;
import com.bachelor.preprocess.EulerChain;
import com.bachelor.utils.ExecutorBarrierUtils;
import java.util.concurrent.*;
import java.util.*;

public class MTablesContainer {
    private final Map<Integer, Map<Integer, MatchRegistry>> mTables;
    private final EulerChain subject;
    private final EulerChain pattern;
    private final Splice splice;
    private final ExecutorService executor;

    private MTablesContainer(ExecutorService executor, Splice splice, EulerChain subject, EulerChain pattern) {
        this.executor = executor;
        this.splice = splice;
        this.subject = subject;
        this.pattern = pattern;
        this.mTables = new ConcurrentHashMap<>();
    }

    static MTablesContainer createMTables(ExecutorService executor, Splice splice, EulerChain subject, EulerChain pattern) {
        MTablesContainer container = new MTablesContainer(executor, splice, subject, pattern);
        container.populateMTables();
        return container;
    }

    private void populateMTables() {
        int[][] splicesArray = splice.getSplices();
        StringMatch stringMatch = StringMatchFactory.create(executor);

        if (stringMatch.parallelInternally()) {
            // The matcher already uses all threads per table; tables one after another (no nested waiting)
            for (int i = 0; i < splicesArray.length; i++) {
                mTables.put(i, stringMatch.matchString(subject, pattern, splicesArray[i][0], splicesArray[i][1]));
            }
        } else {
            // Sequential matcher: one task per table
            ExecutorBarrierUtils.forEachIndex(executor, splicesArray.length, 1, i ->
                    mTables.put(i, stringMatch.matchString(subject, pattern, splicesArray[i][0], splicesArray[i][1])));
        }
    }

    EulerChain getSubject() {
        return this.subject;
    }

    EulerChain getPattern(){return this.pattern;}

    int getLength() {
        return mTables.size();
    }

    boolean isTableEntryEmpty(int tableIdx, int subjPos) {
        return mTables.get(tableIdx) == null || mTables.get(tableIdx).get(subjPos) == null
                || mTables.get(tableIdx).get(subjPos).isEmpty();
    }

    MatchRegistry readPermutationsFromTable(int tableIndex, int subjectPos) {
        return mTables.get(tableIndex).get(subjectPos);
    }

    void clearTableEntry(int tableIdx, int subjPos) {
        mTables.get(tableIdx).remove(subjPos);
    }

    Collection<Integer> entryPositions(int tableIdx) {
        Map<Integer, MatchRegistry> table = mTables.get(tableIdx);
        return table == null ? List.of() : new ConcurrentLinkedDeque<>(table.keySet());
    }

    void clearTable(int tableIdx){
        mTables.remove(tableIdx);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();

        int firstTable = 0;

        Map<Integer, MatchRegistry> table = mTables.get(firstTable);

        // Print matches in a compact format
        boolean hasMatches = false;
        for (Integer i : table.keySet()) {
            if (!isTableEntryEmpty(firstTable, i)) {
                if (!hasMatches) {
                    hasMatches = true;
                }
                sb.append(readPermutationsFromTable(firstTable, i)).append("\n");
            }
        }

        if (!hasMatches) {
            sb.append("  No matches found\n");
        }

        return sb.toString();
    }

}
