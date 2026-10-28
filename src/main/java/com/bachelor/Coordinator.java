package com.bachelor;

import com.bachelor.algorithm.*;
import com.bachelor.data.*;
import com.bachelor.data.json.*;
import com.bachelor.exceptions.DataLoadException;
import com.bachelor.parser.InputParserImpl;
import org.slf4j.*;
import java.util.*;
import java.util.concurrent.*;

public class Coordinator {

    private static final Logger log = LoggerFactory.getLogger(Coordinator.class);

    public static void main(@SuppressWarnings("unused") String[] args) {
        InputParser parser = new InputParserImpl();
        DataLoader dataLoader = DataLoaderFactory.create(parser);

        LoadResult parseResult;
        try {
            parseResult = dataLoader.load();
        } catch (DataLoadException e) {
            log.error("Cannot load input data: {}", e.getMessage());
            return;
        }

        parseResult.errors().forEach(error -> log.warn("{}", error));
        log.info("Loaded {} pairs, skipped {} entries",
                parseResult.pairs().size(), parseResult.skippedEntryCount());

        if (parseResult.pairs().isEmpty()) {
            log.warn("No valid input pairs, nothing to match");
            return;
        }

        int succeeded = 0;
        int failed = 0;

        try (ExecutorService executor = Executors.newCachedThreadPool()) {
            for (InputPair pair : parseResult.pairs()) {
                if (Thread.currentThread().isInterrupted()) {
                    log.warn("Interrupted, stopping before entry {}", pair.entryNumber());
                    break;
                }
                if (processPair(executor, pair)) {
                    succeeded++;
                } else {
                    failed++;
                }
            }
        }

        log.info("Finished: {} succeeded, {} failed", succeeded, failed + parseResult.skippedEntryCount());
    }

    private static boolean processPair(ExecutorService executor, InputPair pair) {
        log.info("Entry {}: matching pattern '{}' against subject '{}'",
                pair.entryNumber(), pair.patternText(), pair.subjectText());
        try {
            Collection<Match> matches = MatchPipeline.run(executor, pair.subject(), pair.pattern());

            log.info("Entry {}: {} match(es)", pair.entryNumber(), matches.size());
            matches.forEach(match -> log.info("    {}", match));
            log.info("Match Performed Successfully\n");
            return true;
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.error("Entry {} failed: {}\n", pair.entryNumber(), e.getMessage(), e);
            return false;
        }
    }
}