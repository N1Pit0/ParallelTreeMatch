package com.bachelor.algorithm;

import com.bachelor.datastructure.MatchRegistry;
import com.bachelor.preprocess.EulerChain;
import java.util.Map;

public interface StringMatch{
    Map<Integer, MatchRegistry> matchString(EulerChain subject, EulerChain pattern, int patStart, int patEnd);

    /**
     * True if matchString itself runs in parallel on the executor. The tables must then be processed
     * one after another, otherwise blocking waits would be nested on the same pool (deadlock risk).
     */
    default boolean parallelInternally() {
        return false;
    }
}
