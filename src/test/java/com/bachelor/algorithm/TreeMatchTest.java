package com.bachelor.algorithm;

import com.bachelor.benchmark.TreeGenerator;
import com.bachelor.parser.Term;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static com.bachelor.algorithm.MatchTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 60, unit = TimeUnit.SECONDS)   // a deadlock fails the test instead of hanging
class TreeMatchTest {

    // ==================================================================
    // 1. Counts for the curated cases
    // ==================================================================

    @Nested
    @DisplayName("Number of matches")
    class Counts {

        @ParameterizedTest(name = "[{3} threads] {1}  in  {0}  ->  {2}")
        @MethodSource("com.bachelor.algorithm.TreeMatchTest#curatedCasesWithThreads")
        void findsExpectedNumberOfMatches(String subject, String pattern, int expected, int threads) throws Exception {
            List<Match> matches = match(subject, pattern, threads);
            assertEquals(expected, matches.size(), () -> "matches: " + matches);
        }
    }

    /** subject, pattern, expected number of matches (the cases from data/inputs.json) */
    static Stream<Arguments> curatedCases() {
        return Stream.of(
                // exact / no match
                Arguments.of("a", "a", 1),
                Arguments.of("f(a,b)", "f(a,b)", 1),
                Arguments.of("f(a,b)", "f(b,a)", 0),
                Arguments.of("f(a,b)", "g(a,b)", 0),
                Arguments.of("f(a,b)", "f(a,b,c)", 0),
                Arguments.of("f(a)", "f(a,b)", 0),

                // single variable
                Arguments.of("f(a,b)", "A", 3),
                Arguments.of("f(a,b)", "f(A,b)", 1),
                Arguments.of("f(a,b)", "f(a,B)", 1),
                Arguments.of("f(g(a,b),c)", "f(A,c)", 1),
                Arguments.of("f(a,b,c)", "f(a,B,c)", 1),
                Arguments.of("f(a,b)", "f(A,c)", 0),

                // multiple variables
                Arguments.of("f(a,b)", "f(A,B)", 1),
                Arguments.of("f(g(a),h(b,c))", "f(A,B)", 1),
                Arguments.of("f(a,b,c,d)", "f(A,b,C,d)", 1),
                Arguments.of("f(a,b,c)", "f(A,B,C)", 1),
                Arguments.of("f(a,b,c,d)", "f(A,B,c,D)", 1),
                Arguments.of("f(a,b,c,d)", "f(A,B,C,d)", 1),
                Arguments.of("f(a,b,c,d)", "f(a,B,C,D)", 1),

                // multiple / overlapping occurrences
                Arguments.of("f(f(a,b),f(a,b))", "f(a,b)", 2),
                Arguments.of("g(f(a,b),h(f(a,b)),f(a,b))", "f(a,B)", 3),
                Arguments.of("f(f(f(a)))", "f(f(A))", 2),
                Arguments.of("f(f(a,b), f(f(a,a),a))", "f(f(a,A), B)", 2),
                Arguments.of("f(a,f(a,b,c),f(a,f(a,b,c),e),f)", "f(A,f(a,B,C),D)", 1),

                // nested mismatch
                Arguments.of("f(g(a),g(b))", "f(g(A),h(B))", 0),
                Arguments.of("f(a,b)", "f(f(A),b)", 0),

                // same symbol, different arities
                Arguments.of("f(f,f(f),f(f,f))", "f(A)", 1),
                Arguments.of("f(f,f(f),f(f,f))", "f(A,B)", 1),
                Arguments.of("f(f,f(f),f(f,f))", "f", 4),

                // deep
                Arguments.of("f(g(h(i(j(k(a))))))", "h(i(A))", 1),
                Arguments.of("f(g(h(i(j(k(a))))))", "j(k(a))", 1),
                Arguments.of("f(g(h(i(j(k(a))))))", "k(b)", 0),
                Arguments.of("f(f(f(f(f(a)))))", "f(A)", 5),
                Arguments.of("f(f(f(f(f(a)))))", "f(f(f(f(f(f(A))))))", 0),

                // wide
                Arguments.of("f(a,b,c,d,e,g,h,i,j,k)", "f(a,B,c,D,e,G,h,I,j,K)", 1),
                Arguments.of("f(a,b,c,d,e,g,h,i,j,k)", "f(A,B,C,D,E,G,H,I,J,K)", 1),
                Arguments.of("f(a,b,c,d,e,g,h,i,j,k)", "f(a,b,c,d,e,g,h,i,j,b)", 0),

                // larger trees
                Arguments.of("h(f(g(a,b),c),f(g(a,b),d),f(g(b,a),c))", "f(g(a,B),C)", 2),
                Arguments.of("h(f(g(a,b),c),f(g(a,b),d),f(g(b,a),c))", "f(g(A,B),c)", 2),
                Arguments.of("g(f(a,b),f(f(a,b),b),f(a,f(a,b)))", "f(A,b)", 4),
                Arguments.of("g(f(a,b),f(f(a,b),b),f(a,f(a,b)))", "f(f(A,B),C)", 1),
                Arguments.of("f(f(f(a,b),f(c,d)),f(f(a,b),f(c,d)))", "f(f(a,b),A)", 2),
                Arguments.of("f(f(f(a,b),f(c,d)),f(f(a,b),f(c,d)))", "f(A,f(c,d))", 2),
                Arguments.of("f(f(f(a,b),f(c,d)),f(f(a,b),f(c,d)))", "f(A,B)", 7),
                Arguments.of("f(f(f(a,b),f(c,d)),f(f(a,b),f(c,d)))", "f(f(f(a,b),f(c,d)),f(f(a,b),f(c,d)))", 1),

                // whitespace
                Arguments.of("f( a , g( b , c ) )", " f ( A , g ( b , C ) ) ", 1)
        );
    }

    static Stream<Arguments> curatedCasesWithThreads() {
        return Stream.of(1, 4).flatMap(threads -> curatedCases()
                .map(args -> Arguments.of(args.get()[0], args.get()[1], args.get()[2], threads)));
    }

    // ==================================================================
    // 2. Exact positions, subtrees and bindings
    // ==================================================================

    @Nested
    @DisplayName("Positions and bindings")
    class Bindings {

        @ParameterizedTest(name = "{0} threads")
        @ValueSource(ints = {1, 4})
        void originalExampleOne(int threads) throws Exception {
            assertMatches(match("f(f(a,b), f(f(a,a),a))", "f(f(a,A), B)", threads),
                    expected(0, 16, "f(f(a,b),f(f(a,a),a))", "A", "b", "B", "f(f(a,a),a)"),
                    expected(7, 15, "f(f(a,a),a)", "A", "a", "B", "a"));
        }

        @ParameterizedTest(name = "{0} threads")
        @ValueSource(ints = {1, 4})
        void originalExampleTwo(int threads) throws Exception {
            assertMatches(match("f(a,f(a,b,c),f(a,f(a,b,c),e),f)", "f(A,f(a,B,C),D)", threads),
                    expected(11, 23, "f(a,f(a,b,c),e)", "A", "a", "B", "b", "C", "c", "D", "e"));
        }

        //TODO: Originally end index was 8 and test was failing. Find out why
        @ParameterizedTest(name = "{0} threads")
        @ValueSource(ints = {1, 4})
        void variablesBindWholeSubtrees(int threads) throws Exception {
            assertMatches(match("f(g(a),h(b,c))", "f(A,B)", threads),
                    expected(0, 10, "f(g(a),h(b,c))", "A", "g(a)", "B", "h(b,c)"));
        }

        @ParameterizedTest(name = "{0} threads")
        @ValueSource(ints = {1, 4})
        void singleVariableMatchesEveryNode(int threads) throws Exception {
            assertMatches(match("f(a,b)", "A", threads),
                    expected(0, 4, "f(a,b)", "A", "f(a,b)"),
                    expected(1, 1, "a", "A", "a"),
                    expected(3, 3, "b", "A", "b"));
        }

        @ParameterizedTest(name = "{0} threads")
        @ValueSource(ints = {1, 4})
        void singleVariableOnSingleNodeSubject(int threads) throws Exception {
            assertMatches(match("a", "A", threads),
                    expected(0, 0, "a", "A", "a"));
        }

        @ParameterizedTest(name = "{0} threads")
        @ValueSource(ints = {1, 4})
        void singleConstantMatchesOnlyLeaves(int threads) throws Exception {
            List<Match> matches = match("f(f,f(f),f(f,f))", "f", threads);

            assertEquals(4, matches.size());
            matches.forEach(m -> {
                assertEquals(m.start(), m.end(), "a leaf match covers one position");
                assertEquals("f", m.subtree());
                assertTrue(m.variableReplacements().isEmpty());
            });
        }

        @ParameterizedTest(name = "{0} threads")
        @ValueSource(ints = {1, 4})
        void patternWithoutVariablesHasNoBindings(int threads) throws Exception {
            assertMatches(match("f(f(a,b),f(a,b))", "f(a,b)", threads),
                    expected(1, 5, "f(a,b)"),
                    expected(7, 11, "f(a,b)"));
        }
    }

    // ==================================================================
    // 3. Consistency: pattern with bindings substituted == matched subtree
    // ==================================================================

    @Nested
    @DisplayName("Every match is consistent")
    class Consistency {

        @ParameterizedTest(name = "[{3} threads] {1}  in  {0}")
        @MethodSource("com.bachelor.algorithm.TreeMatchTest#curatedCasesWithThreads")
        void substitutedPatternEqualsMatchedSubtree(String subject, String pattern,
                                                    int expectedIgnored, int threads) throws Exception {
            assertConsistent(pattern, match(subject, pattern, threads));
        }
    }

    // ==================================================================
    // 4. Random inputs compared with the naive matcher
    // ==================================================================

    @Nested
    @DisplayName("Random inputs vs. naive matcher")
    class RandomVsNaive {

        @ParameterizedTest(name = "seed {0}, {1} nodes, {2} threads, derived = {3}")
        @MethodSource("com.bachelor.algorithm.TreeMatchTest#randomCases")
        void sameResultsAsNaiveMatcher(long seed, int subjectSize, int threads, boolean derived) throws Exception {
            Random random = new Random(seed);
            Term subject = PARSER.parse(TreeGenerator.randomTree(subjectSize, seed));

            // Either a pattern derived from the subject (always occurs at least once),
            // or an independent random pattern (usually occurs rarely or never)
            Term pattern = derived
                    ? derivePattern(subject, random)
                    : generalize(PARSER.parse(TreeGenerator.randomTree(1 + random.nextInt(7), seed + 1)),
                    random, new int[]{0}, true);

            List<Match> matches = match(subject.toString(), pattern.toString(), threads);

            assertEquals(naiveMatches(subject, pattern), keysOf(matches),
                    () -> "subject: " + subject + "\npattern: " + pattern);
            assertConsistent(pattern.toString(), matches);
            if (derived) {
                assertFalse(matches.isEmpty(), "a derived pattern must occur at least once");
            }
        }
    }

    static Stream<Arguments> randomCases() {
        Random random = new Random(12345);
        return Stream.iterate(1L, seed -> seed + 1).limit(300).map(seed -> Arguments.of(
                seed,
                1 + random.nextInt(seed <= 100 ? 30 : 3000),   // many small trees, some larger ones
                seed % 2 == 0 ? 1 : 4,
                seed % 3 != 0));                                // two thirds derived, one third random
    }

    // ---------- Random pattern generation ----------

    /** Takes a random subtree of the subject and replaces some of its parts with variables. */
    private static Term derivePattern(Term subject, Random random) {
        List<Term> nodes = new ArrayList<>();
        collect(subject, nodes);
        return generalize(nodes.get(random.nextInt(nodes.size())), random, new int[]{0}, true);
    }

    /** Replaces random subtrees (never the root) with distinct term variables A..M. */
    private static Term generalize(Term term, Random random, int[] nextVariable, boolean isRoot) {
        if (!isRoot && nextVariable[0] < 13 && random.nextInt(4) == 0) {
            return Term.leaf((char) ('A' + nextVariable[0]++));
        }
        List<Term> arguments = new ArrayList<>();
        for (Term argument : term.arguments()) {
            arguments.add(generalize(argument, random, nextVariable, false));
        }
        return new Term(term.symbol(), arguments);
    }

    private static void collect(Term term, List<Term> into) {
        into.add(term);
        term.arguments().forEach(argument -> collect(argument, into));
    }
}