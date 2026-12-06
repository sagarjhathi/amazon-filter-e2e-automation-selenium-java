package main.java.amazonfilterapplicatione2e.utilities;

import java.io.File;  

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FileUtils;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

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
	        	System.out.println(finalPath+"   -->> final path if param exist");
	        		        	
	       
	        	// capture
	        		File src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
	        		
	        		  if(ConfigManager.getBoolean("compressImage", false)) {
	                  	try{
	                  		String imageQuality=ConfigManager.get("imageCompressionQuality");
	                  		System.out.println(imageQuality);
	                  		
	                  		double parseImageQuality=Double.parseDouble(imageQuality);
	                  		System.out.println(parseImageQuality);
	                  		ImageCompressor.compressImage(src, finalPath,parseImageQuality);
	                  	  }catch(Exception e) {
	                  		  log.warn("[{}] compression quality / compressImage method failed, handling it the default way[No compression].", ThreadContext.get("testName"));
	                  		  FileUtils.copyFile(src, new File(finalPath));
	                  	  }
	                	  
	                  }else {
	                	  log.warn("[{}] handling it the default way[No compression].", ThreadContext.get("testName"));
	            		  FileUtils.copyFile(src, new File(finalPath));
	                  }

	        	return finalPath;

	        } catch (Exception e) {
	            System.out.println("Screenshot failed: " + e.getMessage()+ThreadContext.get("testName"));
	            return null;
	        }
	        
	    }
}
