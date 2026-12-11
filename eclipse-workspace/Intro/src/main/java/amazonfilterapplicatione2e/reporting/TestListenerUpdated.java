package main.java.amazonfilterapplicatione2e.reporting;

import org.apache.logging.log4j.ThreadContext;  
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;


// TestNG listener (named in every runner XML). It creates the Extent entry when a test starts and records the result when it ends: pass, fail,
// or skip (a skip shows its reason and stays Skipped, never Failed). It attaches the test's logs and screenshots and writes the report.
public class TestListenerUpdated implements ITestListener{

	
	@Override
    public void onTestStart(ITestResult result) {

        ReportManager.createTest(ThreadContext.get("testName"));
    }
    

	
    @Override
    public void onTestSuccess(ITestResult result) {

        ReportManager.getTest().pass("Test Passed");
        Attachers.attachAllLogFolders(ThreadContext.get("testName"));
        Attachers.attachAllImageFolders(ThreadContext.get("testName"));
        flushNow();
    }

    @Override
    public void onTestFailure(ITestResult result) {

        Object isRetry = result.getAttribute("retry");

        if (isRetry != null) {
            ReportManager.getTest().warning("Test Failed → Retrying...");
            Attachers.attachAllLogFolders(ThreadContext.get("testName"));
            Attachers.attachAllImageFolders(ThreadContext.get("testName"));
        } else {
            ReportManager.getTest().fail(result.getThrowable());
            Attachers.attachAllLogFolders(ThreadContext.get("testName"));
            Attachers.attachAllImageFolders(ThreadContext.get("testName"));
        }
        flushNow();
    }

    @Override
    public void onTestSkipped(ITestResult result) {

        Object isRetry = result.getAttribute("retry");

        if (isRetry != null) {
            ReportManager.getTest().warning("Test did not finish (technical error), running it again: retry " + isRetry + ". The result below comes from the run that failed.");
            ReportManager.getTest().warning(result.getThrowable());
        } else {
            ReportManager.getTest().skip("Test Skipped");
            // Show the skip reason (the SkipException message) as info, so the test stays Skipped.
            if (result.getThrowable() != null) {
                ReportManager.getTest().info("Skip reason: " + result.getThrowable().getMessage());
            }
        }
        Attachers.attachAllLogFolders(ThreadContext.get("testName"));
        Attachers.attachAllImageFolders(ThreadContext.get("testName"));
        flushNow();
    }

    // The report file is written after EVERY test, not only at the end of the run: when the run is stopped (a time limit, a killed job),
    // the report still holds every test that finished (B-1, D56). A failed write must never fail a test.
    private void flushNow() {
        try {
            ReportManager.flush();
        } catch (RuntimeException e) {
            // the final flush in onFinish tries again
        }
    }

    @Override
    public void onFinish(ITestContext context) {
        ReportManager.flush();
    }
}
