package com.bachelor.preprocess.initializer;

import com.bachelor.preprocess.*;
import com.bachelor.utils.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * List ranking with a sparse ruling set (in the style of Helman and JáJá).
 * <p>
 * Before: every SubNode has cost 1 (the last one 0) and next = its successor in the chain.
 * After:  every SubNode's cost is the number of entries that follow it in the chain,
 *         so its position is (chainSize - 1 - cost). Same result as Wyllie's pointer jumping.
 * <p>
 * More generally, cost becomes the sum of the initial costs from this entry to the end of the list.
 * <p>
 * Phases:
 * <ol>
 *   <li>Choose rulers (sequential, O(s)): the list head plus about s random entries.</li>
 *   <li>Walk sublists (parallel over rulers): each ruler follows next until the next ruler and stores,
 *       for every entry it visits, its ruler and its local distance from the ruler.</li>
 *   <li>Rank rulers (sequential, O(s)): walk the short ruler list once from the head and compute each
 *       ruler's distance to the end of the list.</li>
 *   <li>Final costs (parallel over entries): cost = ruler's distance to the end - local distance.</li>
 * </ol>
 * Work O(n) instead of O(n log n), and 2 parallel phases instead of ceil(log2 n) rounds.
 * <p>
 * Temporary fields:
 * <ul>
 *   <li>Ruler: nextTmp = itself (marker). costTmp = ruler id, after phase 3 its distance to the end.</li>
 *   <li>Other entry: nextTmp = its ruler. costTmp = sum of costs from the ruler up to (excluding) this entry.</li>
 * </ul>
 * Precondition: nextTmp is null on all entries (fresh SubNodes). next is only read, not modified.
 */
public final class RulingSetListRanking {

    /** Rulers per thread and per log2(n). More rulers: better load balance, longer phase 3. Tune by benchmark. */
    private static final int RULER_FACTOR = 8;

    private final ExecutorService executor;
    private final SubNode[] entries;   // all SubNodes of the chain, in arbitrary order
    private final SubNode head;        // first entry of the list: the root's first occurrence

    private SubNode[] rulers;
    private int[] sublistSum;          // per ruler: sum of the costs in its sublist (ruler included)
    private int[] nextRuler;           // per ruler: id of the next ruler in list order, -1 for the last one

    public static void createAndRunNewInstance(ExecutorService executor,
                                               EulerChain eulerChain) {
        new RulingSetListRanking(executor, eulerChain).initializeCosts();
    }

    private RulingSetListRanking(ExecutorService executor, EulerChain eulerChain) {
        this.executor = executor;
        this.entries = collectEntries(eulerChain.getT(), eulerChain.getChainSize());
        this.head = eulerChain.getT()[0].tour[0];
    }

    /** Every SubNode belongs to exactly one T[i].tour, so no list traversal is needed. */
    private static SubNode[] collectEntries(TreeNode[] T, int chainSize) {
        SubNode[] result = new SubNode[chainSize];
        int count = 0;
        for (TreeNode node : T) {
            for (SubNode entry : node.tour) {
                result[count++] = entry;
            }
        }
        if (count != chainSize) {
            throw new IllegalStateException("Expected " + chainSize + " chain entries but found " + count);
        }
        return result;
    }

    private void initializeCosts() {
        // Phase 1 (sequential)
        rulers = selectRulers();
        sublistSum = new int[rulers.length];
        nextRuler = new int[rulers.length];

        // Phase 2 (parallel over rulers, one task can take several rulers): every sublist is walked by exactly
        // one task, and every non-ruler entry belongs to exactly one sublist, so no two tasks write the same entry
        ExecutorBarrierUtils.forEachIndex(executor, rulers.length, 1, this::walkSublist);

        // Phase 3 (sequential, O(number of rulers))
        rankRulers();

        // Phase 4 (parallel over entries): each entry writes only its own cost and reads only temporary fields,
        // which nobody writes in this phase
        ExecutorBarrierUtils.forEachIndex(executor, entries.length, i -> finishEntry(entries[i]));
    }

    /** The head is always ruler 0; the others are random. Duplicates are skipped, so there may be slightly fewer. */
    private SubNode[] selectRulers() {
        int target = rulerTarget(entries.length);
        List<SubNode> selected = new ArrayList<>(target);

        markAsRuler(head, 0);
        selected.add(head);

        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int attempt = 1; attempt < target; attempt++) {
            SubNode candidate = entries[random.nextInt(entries.length)];
            if (!isRuler(candidate)) {
                markAsRuler(candidate, selected.size());
                selected.add(candidate);
            }
        }
        return selected.toArray(SubNode[]::new);
    }

    /** About RULER_FACTOR · threads · log2(n), at least 1 and at most n. */
    private int rulerTarget(int n) {
        int log2 = 32 - Integer.numberOfLeadingZeros(n);
        long target = (long) RULER_FACTOR * Parallelism.of(executor) * log2;
        return (int) Math.max(1, Math.min(n, target));
    }

    private static void markAsRuler(SubNode entry, int rulerId) {
        entry.setNextTmp(entry);
        entry.setCostTmp(rulerId);
    }

    private static boolean isRuler(SubNode entry) {
        return entry.getNextTmp() == entry;
    }

    /** Follows next from ruler id until the next ruler (or the end of the list). */
    private void walkSublist(int id) {
        SubNode ruler = rulers[id];
        int distance = ruler.getCost();   // sum of costs from the ruler up to (excluding) current
        SubNode current = ruler.getNext();

        while (current != null && !isRuler(current)) {
            current.setNextTmp(ruler);
            current.setCostTmp(distance);
            distance += current.getCost();
            current = current.getNext();
        }

        sublistSum[id] = distance;
        // A ruler's costTmp still holds its id here; it is only overwritten in phase 3
        nextRuler[id] = (current == null) ? -1 : current.getCostTmp();
    }

    /** Walks the ruler list from the head and stores in each ruler's costTmp its distance to the end. */
    private void rankRulers() {
        int total = 0;
        for (int sum : sublistSum) {
            total += sum;
        }

        int before = 0;     // sum of all sublists before the current ruler
        int visited = 0;
        for (int id = 0; id != -1; id = nextRuler[id]) {
            if (++visited > rulers.length) {
                throw new IllegalStateException("Cycle in the chain: ruler list does not end");
            }
            rulers[id].setCostTmp(total - before);
            before += sublistSum[id];
        }
        if (visited != rulers.length) {
            throw new IllegalStateException("Chain is not one connected list: reached " + visited
                    + " of " + rulers.length + " rulers from the head");
        }
    }

    private static void finishEntry(SubNode entry) {
        SubNode ruler = entry.getNextTmp();
        if (ruler == null) {
            throw new IllegalStateException("Entry not reachable from the head of the chain");
        }
        if (ruler == entry) {
            entry.setCost(entry.getCostTmp());                       // ruler: its distance to the end
        } else {
            entry.setCost(ruler.getCostTmp() - entry.getCostTmp());  // ruler's distance minus local distance
        }
    }
}