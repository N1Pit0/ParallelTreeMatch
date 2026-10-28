package com.bachelor.algorithm;

import com.bachelor.preprocess.*;
import java.util.concurrent.ExecutorService;
import java.util.Collection;

import static com.bachelor.preprocess.GenTour.buildAndPreprocess;

/**
 * Everything that happens after the input strings have been parsed:
 * preprocessing of pattern and subject, followed by the matching.
 */
public final class MatchPipeline {

    private MatchPipeline() {}

    public static Collection<Match> run(ExecutorService executor,
                                        InputArray subjectInput,
                                        InputArray patternInput) throws Exception {
        EulerChain pattern = buildAndPreprocess(executor, patternInput);
        EulerChain subject = buildAndPreprocess(executor, subjectInput);

        return TreeMatch.performTreeMatch(executor, subject, pattern);
    }
}