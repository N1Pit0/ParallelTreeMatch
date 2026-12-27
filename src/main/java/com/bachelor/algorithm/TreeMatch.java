package com.bachelor.algorithm;

import com.bachelor.preprocess.EulerChain;
import java.util.concurrent.ExecutorService;
import java.util.Collection;

class TreeMatch {

    private TreeMatch() {
    }

    public static Collection<Match> performTreeMatch(ExecutorService executor, EulerChain subject, EulerChain pattern) {
        Splice splice = createAndComputeSplices(pattern, executor);
        MTablesContainer mTablesContainer = MTablesContainer.createMTables(executor, splice, subject, pattern);

        return MTableMerger.computeAndMergeMTables(mTablesContainer, executor);
    }

    private static Splice createAndComputeSplices(EulerChain pattern, ExecutorService executor) {
        Splice splice = new Splice(pattern);
        PopulateSpliceStep populateSpliceStep = new PopulateSpliceStep(pattern, splice, executor);
        populateSpliceStep.createSplices();
        return splice;
    }
}
