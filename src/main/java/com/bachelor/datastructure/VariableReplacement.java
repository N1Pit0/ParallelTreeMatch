package com.bachelor.datastructure;

import com.bachelor.preprocess.SequenceVariable;
import com.bachelor.preprocess.Variable;

public record VariableReplacement(Variable variable, String variableReplacement) {

    /**
     * Sequence variables are printed in parentheses, as in the draft notation: () for the empty sequence,
     * (a,b) otherwise. The parentheses are only for display; the stored replacement has none.
     */
    @Override
    public String toString() {
        String value = (variable instanceof SequenceVariable)
                ? "(" + variableReplacement + ")"
                : variableReplacement;
        return variable.getName() + " -> " + value;
    }
}