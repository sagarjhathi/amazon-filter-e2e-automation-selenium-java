package main.java.amazonfilterapplicatione2e.utilities;

import java.io.File;  

import org.apache.commons.io.FileUtils;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import main.java.amazonfilterapplicatione2e.configManager.ConfigManager;
import main.java.amazonfilterapplicatione2e.driverManager.DriverManager;
import main.java.amazonfilterapplicatione2e.logger.LoggerUtility;
import main.java.amazonfilterapplicatione2e.pathManager.PathManager;

// Takes a screenshot of the current thread's browser and saves it as a .png in this test's screenshots folder (the name starts with the search term).
// capture(...) takes any number of name parts, which are only used for the log. When compressImage=true the file is shrunk by ImageCompressor.
public class ScreenshotUtilUpdated {

	
	private  final static Logger log = LoggerUtility.getLogger(ScreenshotUtilUpdated.class);
	
	WebDriver driver;
	
	 public static String capture(String... names) {
	        WebDriver driver = DriverManager.getDriver(); // ✅ get from ThreadLocal
	        String inputNames=String.join("_", names);
	        
	        try {
	        	//get the screenshot path
	        	String screenShotPath = PathManager.getScreenshotPath(ThreadContext.get("testName"));

	        	// create folder
	        	File folder = new File(screenShotPath);
	        	folder.mkdirs();

	        	
	        	//creating a final uniqe image file name
	        	String finalPath= screenShotPath + File.separator + ThreadContext.get("testNameShort")+System.nanoTime()+".png";
	        		        	
	       
	        	// capture
	        		File src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
	        		
	        		  if(ConfigManager.getBoolean("compressImage", false)) {
	                  	try{
	                  		String imageQuality=ConfigManager.get("imageCompressionQuality");
	                  		
	                  		double parseImageQuality=Double.parseDouble(imageQuality);
	                  		ImageCompressor.compressImage(src, finalPath,parseImageQuality);
	                  	  }catch(Exception e) {
	                  		  log.warn("[{}] compression failed ({}), saving the normal screenshot instead.", ThreadContext.get("testName"), e.getMessage());
	                  		  FileUtils.copyFile(src, new File(finalPath));
	                  	  }
	                	  
	                  }else {
	                	  log.warn("[{}] handling it the default way[No compression].", ThreadContext.get("testName"));
	            		  FileUtils.copyFile(src, new File(finalPath));
	                  }

	        	return finalPath;

	        } catch (Exception e) {
	            log.warn("[{}] Screenshot failed: {}", ThreadContext.get("testName"), e.getMessage());
	            return null;
	        }
	        
	    }

	// A picture of ONE element (a result card), saved as screenshots/<test>/cards/<names>.png. It goes in its own subfolder on purpose:
	// the report attaches only the pictures that lie directly in the test folder, so card pictures do not fill the Extent and Allure
	// reports; they are kept next to them (and published with them). Returns the path, or null when it could not be taken.
	public static String captureElement(WebElement element, String... names) {
		try {
			String folder = PathManager.getScreenshotPath(ThreadContext.get("testName")) + File.separator + "cards";
			new File(folder).mkdirs();
			String fileName = String.join("_", names).replaceAll("[^A-Za-z0-9._-]+", "_");
			String finalPath = folder + File.separator + fileName + ".png";
			File src = element.getScreenshotAs(OutputType.FILE);
			if (ConfigManager.getBoolean("compressImage", false)) {
				try {
					ImageCompressor.compressImage(src, finalPath, Double.parseDouble(ConfigManager.get("imageCompressionQuality")));
					return finalPath;
				} catch (Exception e) {
					log.warn("[{}] card picture compression failed ({}), saving the normal picture instead.", ThreadContext.get("testName"), e.getMessage());
				}
			}
			FileUtils.copyFile(src, new File(finalPath));
			return finalPath;
		} catch (Exception e) {
			// the card moved or went stale while it was photographed: the check goes on without the picture
			log.warn("[{}] Card picture failed: {}", ThreadContext.get("testName"), e.getMessage());
			return null;
		}
	}
}
