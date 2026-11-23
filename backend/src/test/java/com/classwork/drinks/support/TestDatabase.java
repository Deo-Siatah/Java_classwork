package com.classwork.drinks.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * Applies the dbmate migrations to {@code DATABASE_URL_TEST} once per JVM, so tests exercise exactly the
 * same schema the application validates against. dbmate is the single source of schema truth.
 */
public final class TestDatabase {

    private static boolean migrated;

    private TestDatabase() {
    }

    public static synchronized void migrate() {
        if (migrated) {
            return;
        }

        Path repoRoot = DotEnv.repoRoot();
        ProcessBuilder builder = new ProcessBuilder(
                "dbmate",
                "--url", TestEnvironment.testDatabaseUrl(),
                "--migrations-dir", repoRoot.resolve("db").resolve("migrations").toString(),
                "--no-dump-schema",
                "up");
        builder.directory(repoRoot.toFile());
        builder.redirectErrorStream(true);

        try {
            Process process = builder.start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new IllegalStateException(
                        "dbmate up against DATABASE_URL_TEST failed (exit " + exitCode + "):\n" + output);
            }
            migrated = true;
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not run dbmate. Is it installed and on PATH?", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while applying test migrations", ex);
        }
    }
}
