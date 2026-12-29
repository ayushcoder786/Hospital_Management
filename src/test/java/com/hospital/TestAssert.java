package com.hospital;

import java.util.Objects;

/**
 * Lightweight zero-dependency test assertion helper.
 */
public final class TestAssert {

    private int passed = 0;
    private int failed = 0;

    public void run(String testName, Runnable testBody) {
        try {
            testBody.run();
            passed++;
            System.out.println("[PASS] " + testName);
        } catch (Throwable t) {
            failed++;
            System.out.println("[FAIL] " + testName + " -> " + t.getMessage());
            t.printStackTrace(System.out);
        }
    }

    public static void assertEquals(Object expected, Object actual, String message) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + " | expected=" + expected + ", actual=" + actual);
        }
    }

    public static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void assertThrows(Class<? extends Throwable> expectedType, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expectedType.isInstance(t)) {
                return;
            }
            throw new AssertionError(message + " | expected " + expectedType.getSimpleName()
                    + " but got " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
        throw new AssertionError(message + " | expected " + expectedType.getSimpleName() + " to be thrown");
    }

    public int getPassed() {
        return passed;
    }

    public int getFailed() {
        return failed;
    }
}
