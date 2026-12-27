package com.bachelor.utils;

import com.bachelor.algorithm.MatchingAlgorithmFactory;
import com.bachelor.algorithm.MatchingAlgorithmType;
import com.bachelor.exceptions.InvalidInputException;
import com.bachelor.preprocess.*;

import java.util.Objects;

import static com.bachelor.preprocess.NodeType.*;
import static com.bachelor.preprocess.NodeType.DUMMY;

public class TreeProcessingUtils {

    public static String getReplacementForVar(EulerChain eulerChain, int start, int end){
        SubNode[] E = eulerChain.getChain();
        TreeNode[] T = eulerChain.getT();
        StringBuilder sb = new StringBuilder();

        for (int i = start; i < end; i++) {
            switch (E[i].getType()) {
                case FIRST -> sb.append(T[E[i].getNodeInfo()].getLabel()).append('(');
                case LEAF  -> sb.append(T[E[i].getNodeInfo()].getLabel());
                case DUMMY -> sb.append(',');
                case LAST  -> sb.append(')');
            }
        }
        return sb.toString();
    }

    public static Variable createVariable(String variable) throws InvalidInputException {
        if (variable.length() != 1) throw new InvalidInputException("Variable name length should only be 1");
        return switch (MatchingAlgorithmFactory.getType()) {
            case MatchingAlgorithmType.TERM -> new TermVariable(variable);
            case MatchingAlgorithmType.SEQUENCE ->
                    (variable.charAt(0) <= 'M') ? new TermVariable(variable) : new SequenceVariable(variable);
        };
    }


    public static boolean hasChildBefore(NodeType type) { return type == DUMMY || type == LAST; }
    public static boolean hasChildAfter(NodeType type)  { return type == FIRST || type == DUMMY; }

    public static boolean labelsEqual(EulerChain a, SubNode aNode, EulerChain b, SubNode bNode) {
        return Objects.equals(a.getT()[aNode.getNodeInfo()].getLabel(), b.getT()[bNode.getNodeInfo()].getLabel());
    }

    /** True if position pos of the chain is a sequence variable (variables are always leaves). */
    public static boolean isSequenceVariableAt(EulerChain chain, int pos) {
        if (pos < 0 || pos >= chain.getChainSize()) {
            return false;
        }
        TreeNode node = chain.getT()[chain.getChain()[pos].getNodeInfo()];
        return node.getVariable() instanceof SequenceVariable;
    }
}
