package com.bachelor.algorithm;

import com.bachelor.algorithm.stringmatch.Kmp;
import com.bachelor.datastructure.*;
import com.bachelor.preprocess.EulerChain;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.*;

public class MTablesContainer {
    private final Map<Integer, Map<Integer, MatchRegistry>> mTables;
    private final EulerChain subject;
    private final EulerChain pattern;
    private final Splice splice;

    private MTablesContainer(Splice splice, EulerChain subject, EulerChain pattern) {
        this.splice = splice;
        this.subject = subject;
        this.pattern = pattern;
        this.mTables = new HashMap<>();
    }

    static MTablesContainer createMTables(Splice splice, EulerChain subject, EulerChain pattern) {
        MTablesContainer container = new MTablesContainer(splice, subject, pattern);
        container.populateMTables();
        return container;
    }

    private void populateMTables(){
        int[][] splicesArray = splice.getSplices();
        StringMatch stringMatch = new Kmp();
        for (int i = 0; i < splicesArray.length; i++) {
            Map<Integer, MatchRegistry> matches = stringMatch.matchString(subject, pattern, splicesArray[i][0], splicesArray[i][1]);
            mTables.put(i, matches);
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

    void writePermutationsIntoTable(MatchInterval matchInterval, int tableIndex, int subjectPos) {
        mTables.get(tableIndex).get(subjectPos).addMatchIntervalToCurrentNode(matchInterval);
    }

    void writePermutationNodeIntoTable(MatchRegistry matchRegistry, int tableIndex, int subjectPos){
        MatchRegistry oldValue = mTables.get(tableIndex).get(subjectPos);
        mTables.get(tableIndex).replace(subjectPos, oldValue, matchRegistry);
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

    Map<Integer, MatchRegistry> getFirstTable() {
        return this.mTables.get(0);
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
