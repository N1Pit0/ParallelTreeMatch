package com.bachelor.config;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class Config {

    private static final String BASE_FILE = "application.properties";
    private static final String PROFILE_KEY = "com.bachelor.application.profile";
    private static final String ENVIRONMENT_VARIABLE_PROFILE_KEY = "APP_PROFILE";
    private static final String ALLOWED_PROFILES_KEY = "com.bachelor.application.profiles";
    private static final String MATCHING_ALGORITHM_KEY = "com.bachelor.application.matchingalgorithm.type";
    private static final String ENVIRONMENT_VARIABLE_MATCHING_ALGORITHM_KEY = "APP_MATCHING_ALGORITHM";
    private static final String ALLOWED_MATCHING_ALGORITHMS = "com.bachelor.application.matchingalgorithm.types";
    private static final String STRING_MATCH_KEY = "com.bachelor.application.stringmatch.type";
    private static final String ENVIRONMENT_VARIABLE_STRING_MATCH_KEY = "APP_STRING_MATCH";
    private static final String KARP_RABIN_VERIFY_KEY = "com.bachelor.application.stringmatch.karprabin.verify";
    private static final String JSON_FILE_PATH_KEY = "com.bachelor.application.input.file";
    private static final String THREAD_TIMEOUT_KEY = "com.bachelor.coordinator.thread.timeout";
    private static final String LIST_RANKING_KEY = "com.bachelor.application.listranking.type";
    private static final String ENVIRONMENT_VARIABLE_LIST_RANKING_KEY = "APP_LIST_RANKING";

    private static final Properties PROPS = new Properties();
    private static final String LIST_RANKING;
    private static final String ACTIVE_PROFILE;
    private static final String MATCHING_ALGORITHM;
    private static final String STRING_MATCH;
    private static final boolean KARP_RABIN_VERIFY;
    private static final String JSON_FILE_PATH;
    private static final int THREAD_TIMEOUT;

    static {
        loadInto(BASE_FILE, true);

        // Only the base file is loaded at this point, which is what we want for the profile itself
        String profile = resolve(PROFILE_KEY, ENVIRONMENT_VARIABLE_PROFILE_KEY, "dev");

        List<String> allowedProfiles = split(get(ALLOWED_PROFILES_KEY, "dev,test,prod"));
        if (!allowedProfiles.contains(profile)) {
            throw new IllegalStateException(
                    "Unknown profile '" + profile + "'. Allowed: " + allowedProfiles);
        }

        loadInto("application-" + profile + ".properties", false);

        ACTIVE_PROFILE = profile;

        String algorithm = resolve(MATCHING_ALGORITHM_KEY, ENVIRONMENT_VARIABLE_MATCHING_ALGORITHM_KEY, "term");

        List<String> allowedMatchingAlgorithms = split(get(ALLOWED_MATCHING_ALGORITHMS, "term,sequence"));
        if (!allowedMatchingAlgorithms.contains(algorithm)) {
            throw new IllegalStateException(
                    "Unknown algorithm '" + algorithm + "'. Allowed: " + allowedMatchingAlgorithms);
        }

        MATCHING_ALGORITHM = algorithm;

        // Validated by StringMatchType.from(), so no separate "allowed" list here
        STRING_MATCH = resolve(STRING_MATCH_KEY, ENVIRONMENT_VARIABLE_STRING_MATCH_KEY, "kmp");
        KARP_RABIN_VERIFY = getBoolean(KARP_RABIN_VERIFY_KEY, true);
        LIST_RANKING = resolve(LIST_RANKING_KEY, ENVIRONMENT_VARIABLE_LIST_RANKING_KEY, "wyllie");

        JSON_FILE_PATH = get(JSON_FILE_PATH_KEY);
        THREAD_TIMEOUT = getInt(THREAD_TIMEOUT_KEY);
    }

    private Config() {}

    /** Check order: system property -> environment variable -> properties files -> default. */
    private static String resolve(String key, String environmentKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null) value = System.getenv(environmentKey);
        if (value == null) value = get(key, defaultValue);
        return value.trim();
    }

    private static void loadInto(String fileName, boolean required) {
        try (InputStream in = Config.class.getClassLoader().getResourceAsStream(fileName)) {
            if (in == null) {
                if (required) throw new IllegalStateException(fileName + " not found on classpath");
                return;
            }
            Config.PROPS.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load " + fileName, e);
        }
    }

    public static String getActiveProfile() { return ACTIVE_PROFILE; }
    public static boolean isDev()  { return "dev".equals(ACTIVE_PROFILE); }
    public static boolean isTest() { return "test".equals(ACTIVE_PROFILE); }
    public static boolean isProd() { return "prod".equals(ACTIVE_PROFILE); }

    public static String getMatchingAlgorithm() { return MATCHING_ALGORITHM; }

    public static String getStringMatch() { return STRING_MATCH; }

    public static boolean isKarpRabinVerify() { return KARP_RABIN_VERIFY; }

    public static String getJsonFilePath() {
        return JSON_FILE_PATH;
    }

    public static String getListRanking() { return LIST_RANKING; }

    public static int getThreadTimeout() {
        return THREAD_TIMEOUT;
    }

    private static String raw(String key) {
        String value = System.getProperty(key, PROPS.getProperty(key));
        return value == null ? null : value.trim();
    }

    public static String get(String key) {
        String value = raw(key);
        if (value == null || value.isEmpty()) {
            throw new IllegalStateException(
                    "Missing required property: " + key + " (profile: " + ACTIVE_PROFILE + ")");
        }
        return value;
    }

    public static String get(String key, String defaultValue) {
        String value = raw(key);
        return (value == null || value.isEmpty()) ? defaultValue : value;
    }

    public static int getInt(String key) {
        return Integer.parseInt(get(key));
    }

    public static int getInt(String key, int defaultValue) {
        String value = raw(key);
        return (value == null || value.isEmpty()) ? defaultValue : Integer.parseInt(value);
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        String value = raw(key);
        return (value == null || value.isEmpty()) ? defaultValue : Boolean.parseBoolean(value);
    }

    private static List<String> split(String value) {
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}