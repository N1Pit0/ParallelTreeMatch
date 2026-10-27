package com.bachelor.algorithm;

import com.bachelor.preprocess.*;
import java.util.List;
import java.util.concurrent.ExecutorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.bachelor.preprocess.GenTour.buildAndPreprocess;

/**
 * Everything that happens after the input strings have been parsed:
 * preprocessing of pattern and subject, followed by the matching.
 */
public final class MatchPipeline {
    private static final Logger log = LoggerFactory.getLogger(MatchPipeline.class);

    private MatchPipeline() {}

    public static List<Match> run(ExecutorService executor,
                                  InputArray subjectInput,
                                  InputArray patternInput) throws Exception {
        EulerChain pattern = buildAndPreprocess(executor, patternInput);
        EulerChain subject = buildAndPreprocess(executor, subjectInput);

        return TreeMatch.performTreeMatch(executor, subject, pattern);
    }
}