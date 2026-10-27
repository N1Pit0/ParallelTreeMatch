package com.bachelor.algorithm;

import java.util.*;

/**
 * One occurrence of the pattern in the subject.
 *
 * @param start    first position of the match in the subject's Euler chain
 * @param end      last position (inclusive), i.e. where the matched subtree ends
 * @param subtree  the matched subtree in term notation, e.g. "f(f(a,a),a)"
 * @param bindings variable name -> replacement in term notation, e.g. {A=a, B=f(a,b)}
 */
public record Match(int start, int end, String subtree, Map<String, String> bindings) {

    public Match {
        bindings = Collections.unmodifiableMap(new LinkedHashMap<>(bindings));
    }

    @Override
    public String toString() {
        return "[" + start + ".." + end + "] " + subtree + "  " + (bindings.isEmpty() ? "" : bindings);
    }
}