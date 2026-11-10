package com.bachelor.algorithm;

import com.bachelor.InputParser;
import com.bachelor.datastructure.VariableReplacement;
import com.bachelor.parser.InputParserImpl;
import com.bachelor.parser.Term;
import com.bachelor.preprocess.InputArray;
import com.bachelor.preprocess.InputArrayFactory;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Helpers shared by the matching tests. */
final class MatchTestSupport {

    static final InputParser PARSER = new InputParserImpl();

    private MatchTestSupport() {}

    /** Runs the full pipeline (everything after parsing) with a fixed pool of the given size. */
    static List<Match> match(String subject, String pattern, int threads) throws Exception {
        InputArray subjectInput = InputArrayFactory.create(PARSER.parse(subject));
        InputArray patternInput = InputArrayFactory.create(PARSER.parse(pattern));

        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            return MatchPipeline.run(executor, subjectInput, patternInput)
                    .stream().sorted(Comparator.comparingInt(Match::start))
                    .collect(Collectors.toCollection(LinkedList::new));
        }
    }

    // ---------- Bindings ----------

    /**
     * Converts a match's variable replacements into a map (variable name -> replacement),
     * failing if a variable is bound more than once.
     * This is the only place that depends on VariableReplacement's accessors.
     */
    static Map<String, String> bindingsOf(Match match) {
        Map<String, String> bindings = new LinkedHashMap<>();
        for (VariableReplacement replacement : match.variableReplacements()) {
            // Adjust these two accessor names to your VariableReplacement / Variable classes
            String name = replacement.variable().toString();
            String previous = bindings.put(name, replacement.variableReplacement());
            assertNull(previous, () -> "variable " + name + " bound twice in " + shorten(match));
        }
        return bindings;
    }

    // ---------- Expected results ----------

    /** The comparable content of a match. Unlike Match, this has a working equals. */
    record Expected(int start, int end, String subtree, Map<String, String> bindings) {}

    /** expected(0, 16, "f(...)", "A", "b", "B", "f(f(a,a),a)") -> bindings {A=b, B=f(f(a,a),a)} */
    static Expected expected(int start, int end, String subtree, String... nameValuePairs) {
        Map<String, String> bindings = new LinkedHashMap<>();
        for (int i = 0; i < nameValuePairs.length; i += 2) {
            bindings.put(nameValuePairs[i], nameValuePairs[i + 1]);
        }
        return new Expected(start, end, subtree, bindings);
    }

    static void assertMatches(List<Match> actual, Expected... expected) {
        List<Expected> actualContent = actual.stream()
                .map(m -> new Expected(m.start(), m.end(), m.subtree(), bindingsOf(m)))
                .toList();
        assertEquals(List.of(expected), actualContent);
    }

    // ---------- Consistency ----------

    /**
     * For every match: every variable is bound exactly once, and the pattern with all variables
     * replaced is exactly the matched subtree. This checks both conditions of the algorithm.
     */
    static void assertConsistent(String patternText, List<Match> matches) throws Exception {
        Term pattern = PARSER.parse(patternText);
        int variableCount = countVariables(pattern);

        for (Match m : matches) {
            Map<String, String> bindings = bindingsOf(m);
            assertEquals(variableCount, bindings.size(), () -> "every variable bound once: " + shorten(m));
            assertEquals(m.subtree(), instantiate(pattern, bindings), () -> "inconsistent: " + shorten(m));
            assertTrue(m.end() >= m.start(), () -> "empty match: " + shorten(m));
        }
    }

    // ---------- Comparison with the naive matcher ----------

    /** Start position + bindings, the comparable part of a match. */
    record Key(int start, Map<String, String> bindings) {}

    static List<Key> keysOf(List<Match> matches) {
        return matches.stream().map(m -> new Key(m.start(), bindingsOf(m))).toList();
    }

    /**
     * Tries the pattern at every node of the subject. Positions are computed like Euler-chain positions:
     * a node's first occurrence, then each child followed by one more occurrence of the node.
     * The walk over the subject is iterative, so it also works for very deep trees.
     */
    static List<Key> naiveMatches(Term subject, Term pattern) {
        List<Key> result = new ArrayList<>();
        Deque<Object[]> stack = new ArrayDeque<>();   // {term, nextChildIndex}
        int position = 0;
        stack.push(new Object[]{subject, 0});

        while (!stack.isEmpty()) {
            Object[] frame = stack.peek();
            Term node = (Term) frame[0];
            int nextChild = (int) frame[1];

            if (nextChild == 0) {                       // first visit of this node
                Map<String, String> bindings = new LinkedHashMap<>();
                if (matchesAt(pattern, node, bindings)) {
                    result.add(new Key(position, bindings));
                }
            }
            position++;                                  // this occurrence of the node

            if (nextChild < node.arity()) {
                frame[1] = nextChild + 1;
                stack.push(new Object[]{node.arguments().get(nextChild), 0});
            } else {
                stack.pop();
            }
        }
        return result;   // sorted by start position
    }

    private static boolean matchesAt(Term pattern, Term node, Map<String, String> bindings) {
        if (pattern.isVariable()) {
            bindings.put(String.valueOf(pattern.symbol()), node.toString());
            return true;
        }
        if (pattern.symbol() != node.symbol() || pattern.arity() != node.arity()) {
            return false;
        }
        for (int i = 0; i < pattern.arity(); i++) {
            if (!matchesAt(pattern.arguments().get(i), node.arguments().get(i), bindings)) {
                return false;
            }
        }
        return true;
    }

    // ---------- Helpers ----------

    static String instantiate(Term pattern, Map<String, String> bindings) {
        if (pattern.isVariable()) {
            String value = bindings.get(String.valueOf(pattern.symbol()));
            assertNotNull(value, "no binding for variable " + pattern.symbol());
            return value;
        }
        if (pattern.arguments().isEmpty()) {
            return String.valueOf(pattern.symbol());
        }
        StringJoiner joiner = new StringJoiner(",", pattern.symbol() + "(", ")");
        pattern.arguments().forEach(argument -> joiner.add(instantiate(argument, bindings)));
        return joiner.toString();
    }

    static int countVariables(Term term) {
        int own = term.isVariable() ? 1 : 0;
        return own + term.arguments().stream().mapToInt(MatchTestSupport::countVariables).sum();
    }

    /** Keeps failure messages readable when subtrees are thousands of characters long. */
    static String shorten(Match m) {
        String text = m.toString();
        return text.length() <= 300 ? text : text.substring(0, 300) + "... (" + text.length() + " chars)";
    }
}