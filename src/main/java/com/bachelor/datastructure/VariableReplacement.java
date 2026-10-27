package com.bachelor.datastructure;

import com.bachelor.preprocess.Variable;

public record VariableReplacement(Variable variable, String variableReplacement) {

    @Override
    public String toString() {
        return variable.getName() + " -> " + variableReplacement;
    }
}
