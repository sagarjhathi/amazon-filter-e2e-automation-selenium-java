package test.java.retry;

import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

import main.java.amazonfilterapplicatione2e.logger.LoggerUtility;
import org.apache.logging.log4j.Logger;

// Decides whether a failed test runs once more: yes after a technical error (browser, timeout, ...), no after an assertion failure,
// because a failed check is a real result and must not be hidden by a second run.
// TestNG creates one RetryFailedTest per test method (see RetryListener) and calls retry() after every failure of that test.
public class RetryFailedTest implements IRetryAnalyzer {

    private static final Logger log = LoggerUtility.getLogger(RetryFailedTest.class);

    private static final int MAX_RETRIES = 1;   // retry only once
    private int retryCount = 0;                 // how many retries this test has used so far

    @Override
    public boolean retry(ITestResult result) {
        Throwable cause = result.getThrowable();

        // An assertion failure is the test's real answer ("the page does not match the filter"), so it is never retried.
        // No error at all (cause == null) or any other error (browser crash, timeout, ...) is technical, so one retry is allowed.
        boolean technicalError = !(cause instanceof AssertionError);

        // Retry only while the single allowed retry is unused.
        if (technicalError && retryCount < MAX_RETRIES) {
            retryCount++;
            log.info("Retrying test: {} due to {}", result.getName(), cause);
            return true;
        }
        return false;
    }
}
