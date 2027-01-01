package com.bachelor.preprocess.initializer;

import com.bachelor.config.Config;

public final class ListRankingFactory {
    private static final ListRankingType TYPE = ListRankingType.from(Config.getListRanking());

    private ListRankingFactory() {}

    public static ListRankingType getType() {
        return TYPE;
    }
}