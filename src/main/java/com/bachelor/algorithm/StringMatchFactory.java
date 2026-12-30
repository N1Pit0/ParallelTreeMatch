package com.bachelor.algorithm;

import com.bachelor.algorithm.stringmatch.StringMatchType;
import com.bachelor.config.Config;
import java.util.concurrent.ExecutorService;

public final class StringMatchFactory {
    private static final StringMatchType TYPE = StringMatchType.from(Config.getStringMatch());

    private StringMatchFactory() {}

    public static StringMatchType getType() {
        return TYPE;
    }

    public static StringMatch create(ExecutorService executor) {
        return TYPE.create(executor);
    }
}