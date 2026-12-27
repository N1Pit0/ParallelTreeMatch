package com.bachelor.datastructure;

import java.util.*;

/**
 * All partial matches that start at subject position matchStart (one table entry).
 * <p>
 * Thread safety: during a merge round only the task that owns this entry modifies it
 * (addMatchIntervalToCurrentNode / replaceIntervals). Entries of the next table are only read.
 * Visibility between rounds is guaranteed by the barrier in ExecutorBarrierUtils.
 */
public class MatchRegistry implements Iterable<MatchInterval> {
    public final int matchStart;
    private List<MatchInterval> intervals = new ArrayList<>();

    public MatchRegistry(int matchStart) {
        this.matchStart = matchStart;
    }

    public void addMatchIntervalToCurrentNode(MatchInterval interval) {
        intervals.add(interval);
    }

    /** Replaces all intervals at once (used by the owning task after extending its matches). */
    public void replaceIntervals(List<MatchInterval> newIntervals) {
        this.intervals = newIntervals;
    }

    public List<MatchInterval> getMatchIntervals() {
        return Collections.unmodifiableList(intervals);
    }

    public boolean isEmpty() {
        return intervals.isEmpty();
    }

    public int size() {
        return intervals.size();
    }

    @Override
    public Iterator<MatchInterval> iterator() {
        return getMatchIntervals().iterator();
    }

    @Override public int hashCode() { return System.identityHashCode(this); }

    @Override
    public String toString() {
        return "matchStart=" + matchStart + " matchIntervals=" + intervals;
    }
}