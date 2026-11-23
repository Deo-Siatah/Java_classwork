package com.classwork.drinks.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/** Minimal reader for {@code backend/.env}; no dependency, no dotenv library. */
public final class DotEnv {

    private static final Map<String, String> VALUES = load();

    private DotEnv() {
    }

    public static Optional<String> get(String key) {
        return Optional.ofNullable(VALUES.get(key)).filter(value -> !value.isBlank());
    }

    public static String require(String key) {
        return get(key).orElseThrow(
                () -> new IllegalStateException("Missing required entry '" + key + "' in backend/.env"));
    }

    /** Walks up from the working directory until the repository root (the directory holding db/migrations). */
    public static Path repoRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("db").resolve("migrations"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException(
                "Could not locate the repository root (db/migrations) from " + Path.of("").toAbsolutePath());
    }

    private static Map<String, String> load() {
        Path envFile = repoRoot().resolve("backend").resolve(".env");
        if (!Files.isRegularFile(envFile)) {
            return Map.of();
        }

        Map<String, String> values = new HashMap<>();
        try (Stream<String> lines = Files.lines(envFile)) {
            lines.map(String::trim)
                    .filter(line -> !line.isEmpty() && !line.startsWith("#") && line.contains("="))
                    .forEach(line -> {
                        int separator = line.indexOf('=');
                        String key = line.substring(0, separator).trim();
                        String value = line.substring(separator + 1).trim();
                        if (value.length() >= 2 && isQuoted(value)) {
                            value = value.substring(1, value.length() - 1);
                        }
                        values.put(key, value);
                    });
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not read " + envFile, ex);
        }
        return Map.copyOf(values);
    }

    private static boolean isQuoted(String value) {
        char first = value.charAt(0);
        return (first == '"' || first == '\'') && value.charAt(value.length() - 1) == first;
    }
}
