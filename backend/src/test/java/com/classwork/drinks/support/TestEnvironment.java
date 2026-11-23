package com.classwork.drinks.support;

/** Guards against ever pointing the test suite at the real database. */
public final class TestEnvironment {

    private TestEnvironment() {
    }

    public static String testDatabaseUrl() {
        String testUrl = DotEnv.require("DATABASE_URL_TEST");
        DotEnv.get("DATABASE_URL").ifPresent(devUrl -> {
            if (devUrl.equals(testUrl)) {
                throw new IllegalStateException(
                        "DATABASE_URL_TEST must not be the same database as DATABASE_URL");
            }
        });
        return testUrl;
    }
}
