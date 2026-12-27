package com.bachelor.datastructure;

import java.util.ArrayList;
import java.util.List;

/**
 * Immutable sequence of variable replacements.
 * <p>
 * append() is O(1): it creates one Concat node that points to both parts, so nothing is copied.
 * Because no node is ever modified, the same parts can be shared by many intervals and read by
 * many threads at the same time. This is what makes copying unnecessary in VariableMatch.combine.
 * <p>
 * Depth stays small: each merge round adds at most two levels, and there are ⌈log₂(k+1)⌉ rounds.
 */
public sealed interface Replacements {

    Replacements EMPTY = new Empty();

    record Empty() implements Replacements {}

    record One(VariableReplacement value) implements Replacements {}

    record Concat(Replacements left, Replacements right) implements Replacements {}

    static Replacements of(VariableReplacement replacement) {
        return new One(replacement);
    }

    /** O(1). Neither part is changed. */
    default Replacements append(Replacements other) {
        if (this instanceof Empty) return other;
        if (other instanceof Empty) return this;
        return new Concat(this, other);
    }

    /** Flattens into a new list in order. O(size). Only needed once per final match. */
    default List<VariableReplacement> toList() {
        List<VariableReplacement> result = new ArrayList<>();
        collect(this, result);
        return result;
    }

    private static void collect(Replacements node, List<VariableReplacement> out) {
        switch (node) {
            case Empty _ -> { }
            case One one -> out.add(one.value());
            case Concat concat -> {
                collect(concat.left(), out);
                collect(concat.right(), out);
            }
        }
    }
}