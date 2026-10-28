package com.bachelor.algorithm;

import com.bachelor.datastructure.MatchRegistry;
import com.bachelor.preprocess.EulerChain;
import java.util.Map;

public interface StringMatch{
    Map<Integer, MatchRegistry> matchString(EulerChain subject, EulerChain pattern, int patStart, int patEnd);
}
