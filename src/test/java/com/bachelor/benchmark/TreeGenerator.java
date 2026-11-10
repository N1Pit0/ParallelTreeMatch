package com.bachelor.benchmark;

import java.util.Arrays;
import java.util.Random;

/** Generates random trees with an exact number of nodes. Same seed, same tree. */
public final class TreeGenerator {

    private static final char[] FUNCTIONS = {'f', 'g', 'h'};
    private static final char[] CONSTANTS = {'a', 'b', 'c'};

    private TreeGenerator() {}

    public static String randomTree(int nodes, long seed) {
        if (nodes < 1) throw new IllegalArgumentException("nodes must be >= 1");
        StringBuilder out = new StringBuilder(nodes * 3);
        build(nodes, new Random(seed), out);
        return out.toString();
    }

    private static void build(int nodes, Random random, StringBuilder out) {
        if (nodes == 1) {
            out.append(pick(CONSTANTS, random));
            return;
        }
        int remaining = nodes - 1;                                  // nodes left for the children
        int arity = 1 + random.nextInt(Math.min(3, remaining));    // 1..3 children
        int[] sizes = split(remaining, arity, random);

        out.append(pick(FUNCTIONS, random)).append('(');
        for (int i = 0; i < arity; i++) {
            if (i > 0) out.append(',');
            build(sizes[i], random, out);
        }
        out.append(')');
    }

    /** Distributes 'total' nodes over 'parts' children, each getting at least one. */
    private static int[] split(int total, int parts, Random random) {
        int[] sizes = new int[parts];
        Arrays.fill(sizes, 1);
        for (int i = 0; i < total - parts; i++) {
            sizes[random.nextInt(parts)]++;
        }
        return sizes;
    }

    private static char pick(char[] options, Random random) {
        return options[random.nextInt(options.length)];
    }
}