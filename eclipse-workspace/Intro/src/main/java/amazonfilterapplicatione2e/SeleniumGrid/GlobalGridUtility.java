package main.java.amazonfilterapplicatione2e.SeleniumGrid;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.RemoteWebDriver;

// Builds a remote (Selenium Grid) driver for Firefox, Edge or Chrome.
// Only DriverManager calls it, and only when <browser>.runOnGrid=true in UtilData.properties. It is false by default, so normal runs open a local browser.
public class GlobalGridUtility {
//This file and methods are with respect to the situation where the Local machine acts as Grid,Hub and also the Node is present on the same local machine.
	
	public static WebDriver createRemoteFirefoxDriver(String gridHubUrl,FirefoxOptions firefoxOptions) {
		
		  try {
		        URI uri = URI.create(gridHubUrl);
		        URL url = uri.toURL();

		        return new RemoteWebDriver(url, firefoxOptions);

		    } catch (MalformedURLException e) {
		        throw new RuntimeException("Invalid Grid URL: " + gridHubUrl, e);
		    }
		  
	}
	
	
	
	
	public static WebDriver createRemoteEdgeDriver(String gridHubUrl,EdgeOptions edgeOptions) {
		
		  try {
		        URI uri = URI.create(gridHubUrl);
		        URL url = uri.toURL();

		        return new RemoteWebDriver(url, edgeOptions);

		    } catch (MalformedURLException e) {
		        throw new RuntimeException("Invalid Grid URL: " + gridHubUrl, e);
		    }
		  
	}
	
	
	
	
	public static WebDriver createRemoteChromeDriver(String gridHubUrl,ChromeOptions chromeOptions) {
		
		  try {
		        URI uri = URI.create(gridHubUrl);
		        URL url = uri.toURL();

		        return new RemoteWebDriver(url, chromeOptions);

		    } catch (MalformedURLException e) {
		        throw new RuntimeException("Invalid Grid URL: " + gridHubUrl, e);
		    }
		  
	}
	
	
	

}
