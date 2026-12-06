package main.java.amazonfilterapplicatione2e.base;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.openqa.selenium.WebDriver;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;
import main.java.amazonfilterapplicatione2e.driverManager.DriverManager;
import main.java.amazonfilterapplicatione2e.logger.LoggerUtility;
import main.java.amazonfilterapplicatione2e.pathManager.PathManager;
import main.java.amazonfilterapplicatione2e.reporting.ReportManager;

// Parent of the test classes. It prepares and cleans up around every test:
//   @BeforeSuite : creates the run_<timestamp> folder (reports, logs, screenshots) and starts the Extent report.
//   @BeforeMethod: names the test (method + search term + time), sets the logging context and opens a browser for that test only.
//   @AfterMethod : clears the logging context and closes that test's browser.
public class BaseTest {

	// Used only for the run-level line in @BeforeSuite (no test is running yet, so it goes to the console, not to a test log file).
	private static final Logger log = LoggerUtility.getLogger(BaseTest.class);
	
	
	public WebDriver driver;
	  
	  @BeforeSuite(alwaysRun = true)
	  public void createRunFolder() {
		  
	      String timestamp = LocalDateTime.now()
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
	      
	      String runPath= System.getProperty("user.dir")
	              + File.separator + "run_" + timestamp;
	      
	      log.info("Run folder: {}", runPath);
	      
	      
		  PathManager.setRunFolderPath(runPath);
	      ReportManager.initReport(runPath);
	 
	      File runFolder = new File(runPath);
	      runFolder.mkdirs();
	  }

	    	    	  
	  
	  @BeforeMethod(alwaysRun = true)
	  public void beforeTest(ITestResult result) {

	      String baseName = result.getMethod().getMethodName();
	      
	      String params = Arrays.toString(result.getParameters())
	              .replaceAll("[\\[\\] ]", "")
	              .replace(",", "_");

	      String timestamp = LocalDateTime.now()
	              .format(DateTimeFormatter.ofPattern("HH-mm-ss"));

	      String testName = baseName 
	              + (params.isEmpty() ? "" : "_" + params)
	              + "_" + timestamp;

	      
	      String logPathName = PathManager.getLogPath(testName);

	      // ✅ SET CONTEXT FIRST (VERY IMPORTANT)
	      ThreadContext.put("testNameShort", params);
	      ThreadContext.put("logFileName", testName);
	      ThreadContext.put("logPath", logPathName);
	      ThreadContext.put("testName", testName);
	      ThreadContext.put("baseTestName",baseName);

	      // ✅ Ensure folder exists BEFORE logging
	      new File(logPathName).mkdirs();

	      // Now safe to do anything else
	      DriverManager.initDriver();
	      driver = DriverManager.getDriver();
	  }
	    
	  
	  
	  
	  
	  
	  
	  @AfterMethod(alwaysRun = true)
	  public void afterTest(ITestResult result) {
		  
	      String testName = ThreadContext.get("testName");
	      	      
	     
	      
	      ThreadContext.clearAll();
	      DriverManager.quitDriver();
	      
	      
	  }
}
