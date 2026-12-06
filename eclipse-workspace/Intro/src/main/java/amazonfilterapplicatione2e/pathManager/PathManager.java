package main.java.amazonfilterapplicatione2e.pathManager;




import java.io.File;


// Knows where the files of this run go: run_<timestamp>/reports, logs/<test> and screenshots/<test>. BaseTest sets the run folder once per run.
public class PathManager {

    private static String runFolderPath;

    // RUN LEVEL
    public static void setRunFolderPath(String path) {
        runFolderPath = path;
    }

    public static String getRunFolder() {
        return runFolderPath;
    }

    public static String getReportPath() {
        return getRunFolder() + File.separator + "reports";
    }

    public static String getReportFilePath() {
        return getReportPath() + File.separator + "ExtentReport.html";
    }

    // The folder of one test: <run folder>/<kind>/<test name>. A line logged outside any test has no test name
    // (testName is null), and then the shared folder "Default" is used instead of failing.
    private static String testFolder(String kind, String testName) {
        String name = (testName != null) ? testName : "Default";
        return getRunFolder() + File.separator + kind + File.separator + name;
    }

    // Where the log file of one test is written (log4j2.xml routes each test's lines here).
    public static String getLogPath(String testName) {
        return testFolder("logs", testName);
    }

    // Where the screenshots of one test are saved.
    public static String getScreenshotPath(String testName) {
        return testFolder("screenshots", testName);
    }

}
