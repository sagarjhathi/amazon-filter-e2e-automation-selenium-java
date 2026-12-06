package test.java.retry;

import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;
import java.util.Arrays;
import java.util.List;

// Decides whether a failed test runs once more: yes after a technical error (browser, timeout, ...), no after an assertion failure,
// because a failed check is a real result and must not be hidden by a second run.
public class RetryFailedTest implements IRetryAnalyzer {

    private int retryCount = 0;
    private static final int maxRetryCount = 1; // Retry only once

    // List of exceptions to retry on (excluding assertion errors)
    private static final List<Class<? extends Throwable>> nonRetryableExceptions =
            Arrays.asList(AssertionError.class);

    @Override
    public boolean retry(ITestResult result) {
        Throwable cause = result.getThrowable();

        if (retryCount < maxRetryCount && (cause == null || isRetryable(cause))) {
            retryCount++;
            System.out.println("Retrying test: " + result.getName() + " due to " + cause);
            return true;
        }
        return false;
    }

    private boolean isRetryable(Throwable cause) {
        for (Class<? extends Throwable> nonRetryable : nonRetryableExceptions) {
            if (nonRetryable.isInstance(cause)) {
                return false;
            }
        }
        return true;
    }
}

