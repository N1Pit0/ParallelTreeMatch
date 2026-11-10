package com.bachelor;

import com.bachelor.algorithm.*;
import com.bachelor.config.Config;
import com.bachelor.data.*;
import com.bachelor.data.json.*;
import com.bachelor.exceptions.DataLoadException;
import com.bachelor.parser.InputParserImpl;
import org.slf4j.*;
import java.util.*;
import java.util.concurrent.*;

public class Coordinator {

    private static final Logger log = LoggerFactory.getLogger(Coordinator.class);
    private static final int cores = Runtime.getRuntime().availableProcessors();
    private static final int workThreads = Config.getInt("com.bachelor.coordinator.work.threads", cores);
    private static final int parallelPairs = Config.getInt("com.bachelor.coordinator.parallel.pairs", cores);

    /** The outcome of one pair: either matches or the error that occurred. */
    private record PairResult(InputPair pair, Collection<Match> matches, Exception error) {
        boolean succeeded() {
            return error == null;
        }
    }

    public static void main(@SuppressWarnings("unused") String[] args) {
        InputParser parser = new InputParserImpl();
        DataLoader dataLoader = DataLoaderFactory.create(parser);

        LoadResult result;
        try {
            result = dataLoader.load();
        } catch (DataLoadException e) {
            log.error("Cannot load input data: {}", e.getMessage());
            return;
        }

        result.errors().forEach(error -> log.warn("{}", error));
        log.info("Loaded {} pairs, skipped {} entries",
                result.pairs().size(), result.skippedEntryCount());

        if (result.pairs().isEmpty()) {
            log.warn("No valid input pairs, nothing to match");
            return;
        }


        log.info("Processing with {} work threads, up to {} pairs at a time", workThreads, parallelPairs);

        List<PairResult> results;
        try (ExecutorService workExecutor = Executors.newFixedThreadPool(workThreads);
             ExecutorService pairExecutor = Executors.newVirtualThreadPerTaskExecutor()) {
            results = processAllPairs(result.pairs(), pairExecutor, workExecutor);
        }

        printResults(results);
    }

    private static List<PairResult> processAllPairs(List<InputPair> pairs,
                                                    ExecutorService pairExecutor,
                                                    ExecutorService workExecutor) {
        Semaphore permits = new Semaphore(parallelPairs, false);

        List<Future<PairResult>> futures = new ArrayList<>();
        for (InputPair pair : pairs) {
            futures.add(pairExecutor.submit(() -> processPairLimited(permits, workExecutor, pair)));
        }

        List<PairResult> results = new ArrayList<>();
        try {
            for (Future<PairResult> future : futures) {
                results.add(future.get());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            futures.forEach(future -> future.cancel(true));
            log.warn("Interrupted, remaining pairs were cancelled");
        } catch (ExecutionException e) {
            throw new IllegalStateException("Unexpected failure while processing pairs", e.getCause());
        }
        return results;
    }

    private static PairResult processPairLimited(Semaphore permits, ExecutorService workExecutor,
                                                 InputPair pair) {
        try {
            permits.acquire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new PairResult(pair, List.of(), e);
        }

        try {
            return processPair(workExecutor, pair);
        } finally {
            permits.release();
        }
    }

    /** Runs the algorithm for one pair. Never throws: failures are returned as part of the result. */
    private static PairResult processPair(ExecutorService workExecutor, InputPair pair) {
        try {
            Collection<Match> matches = MatchPipeline.run(workExecutor, pair.subject(), pair.pattern());
            return new PairResult(pair, matches, null);
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return new PairResult(pair, List.of(), e);
        }
    }

    private static void printResults(List<PairResult> results) {
        for (PairResult result : results) {
            InputPair pair = result.pair();
            if (result.succeeded()) {
                log.info("Entry {}: pattern '{}' in subject '{}': {} match(es)",
                        pair.entryNumber(), pair.patternText(), pair.subjectText(), result.matches().size());
                result.matches().forEach(match -> log.info("    {}", match));
            } else {
                log.error("Entry {} failed: {}", pair.entryNumber(), result.error().getMessage(), result.error());
            }
        }

        long succeeded = results.stream().filter(PairResult::succeeded).count();
        log.info("Finished: {} succeeded, {} failed", succeeded, results.size() - succeeded);
    }
}