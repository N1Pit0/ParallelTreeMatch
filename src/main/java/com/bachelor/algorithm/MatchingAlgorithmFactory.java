package com.bachelor.algorithm;

import com.bachelor.config.Config;
import com.bachelor.preprocess.EulerChain;
import com.bachelor.preprocess.SequenceVariable;
import com.bachelor.preprocess.Variable;

public final class MatchingAlgorithmFactory {
    /** Global mode. Only decides how variable letters are read (see TreeProcessingUtils.createVariable). */
    private static final MatchingAlgorithmType TYPE = MatchingAlgorithmType.from(Config.getMatchingAlgorithm());

    private MatchingAlgorithmFactory() {}

    public static MatchingAlgorithmType getType() {
        return TYPE;
    }

    public static VariableMatch create(MTablesContainer mTablesContainer, EulerChain subject, EulerChain pattern,
                                       int tableIdx, int nextTableIdx, int subjPos) {
        Variable variable = pattern.getInputArray().getVariableWithIndex(nextTableIdx - 1);
        MatchingAlgorithmType type = (variable instanceof SequenceVariable)
                ? MatchingAlgorithmType.SEQUENCE
                : MatchingAlgorithmType.TERM;
        return type.create(mTablesContainer, subject, pattern, tableIdx, nextTableIdx, subjPos);
    }
}