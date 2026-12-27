package com.bachelor.algorithm.stringmatch;

import com.bachelor.datastructure.MatchInterval;
import com.bachelor.datastructure.MatchRegistry;
import com.bachelor.preprocess.EulerChain;
import com.bachelor.preprocess.NodeType;
import com.bachelor.preprocess.SubNode;

import static com.bachelor.utils.TreeProcessingUtils.*;

public class StringMatchUtil {

    static MatchRegistry createMatch(int matchStart, int matchEnd) {
        MatchInterval matchInterval = new MatchInterval.Builder()
                .matchStart(matchStart)
                .matchEnd(matchEnd)
                .build();
        MatchRegistry matchRegistry = new MatchRegistry(matchStart);
        matchRegistry.addMatchIntervalToCurrentNode(matchInterval);
        return matchRegistry;
    }

    static boolean isStrictMatch(EulerChain a, int aPos, EulerChain b, int bPos) {
        SubNode aNode = a.getChain()[aPos];
        SubNode bNode = b.getChain()[bPos];
        return labelsEqual(a, aNode, b, bNode) && aNode.getType() == bNode.getType();
    }

    /** Same label; each side must agree unless it touches a sequence variable in the pattern. */
    static boolean isRelaxedMatch(EulerChain subject, int subjPos, EulerChain pattern, int patPos) {
        SubNode subjNode = subject.getChain()[subjPos];
        SubNode patNode = pattern.getChain()[patPos];
        if (!labelsEqual(subject, subjNode, pattern, patNode)) {
            return false;
        }
        NodeType s = subjNode.getType();
        NodeType p = patNode.getType();
        boolean beforeFree = isSequenceVariableAt(pattern, patPos - 1);
        boolean afterFree = isSequenceVariableAt(pattern, patPos + 1);
        return (beforeFree || hasChildBefore(s) == hasChildBefore(p))
                && (afterFree || hasChildAfter(s) == hasChildAfter(p));
    }
}
