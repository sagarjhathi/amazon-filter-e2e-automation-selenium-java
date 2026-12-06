package main.java.amazonfilterapplicatione2e.safeActions;
import org.apache.logging.log4j.Logger;   
import org.apache.logging.log4j.ThreadContext;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import main.java.amazonfilterapplicatione2e.base.BasePage;
import main.java.amazonfilterapplicatione2e.configManager.ConfigManager;
import main.java.amazonfilterapplicatione2e.logger.LoggerUtility;
import main.java.amazonfilterapplicatione2e.pages.ProductListingPage;
import main.java.amazonfilterapplicatione2e.utilities.GenericUtility;
import main.java.amazonfilterapplicatione2e.utilities.ScreenshotUtilUpdated;

import java.time.Duration;
import java.util.List;
import java.util.NoSuchElementException;

// Safer versions of the basic browser actions (click, find one or many elements, click a filter option and confirm it) used by the pages and flows.
// They try again when an element is stale or not ready, log what happened, and give up quietly instead of throwing when the element cannot be used.
public class SafeActions extends BasePage{
   
	private  final Logger log = LoggerUtility.getLogger(SafeActions.class);

	
	private WebDriverWait safeWait;

	private WebDriverWait getSafeWait() {
	    if (safeWait == null) {
	        safeWait = new WebDriverWait(driver, Duration.ofSeconds(ConfigManager.getInt("safeActionsWaitTime", 10)));
	    }
	    return safeWait;
	}

	// How many tries an action gets in total (1 = no retry). Set per action in UtilData.properties
	// as retries.SafeActions.<action>; the second number is the value used when the key is missing.
	private int attemptsFor(String action, int defaultAttempts) {
	    return Math.max(1, ConfigManager.getInt("retries.SafeActions." + action, defaultAttempts));
	}

	// ---- Required actions: retry, and THROW ElementNotFoundException when the element still cannot be used. ----
	// Use these when the test cannot go on without the element, so the failure names the locator instead of a NullPointerException later.

	public WebElement requireElement(By locator) {
		WebElement element = safeFindElement(locator);
		if (element == null) {
			throw new ElementNotFoundException("Required element not found (not visible or not clickable) after "
					+ attemptsFor("findElement", 2) + " attempts: " + locator);
		}
		return element;
	}

	public List<WebElement> requireElements(By locator) {
		List<WebElement> elements = safeFindElements(locator);
		if (elements == null) {
			throw new ElementNotFoundException("Required elements not found after " + attemptsFor("findElements", 2) + " attempts: " + locator);
		}
		return elements;
	}

	public void requireClick(By locator) {
		if (!clickWithRetries(locator, attemptsFor("click", 2), true)) {
			throw new ElementNotFoundException("Required element could not be clicked after " + attemptsFor("click", 2) + " attempts: " + locator);
		}
	}

	// ---- Optional actions: ONE short try, no page refresh, and false / null when the element is not there. ----
	// Use these for things that exist only on some pages (a "See more" button, a seller section). A missing element costs
	// safeActionsOptionalWaitTime seconds (default 5) instead of the full retry-and-refresh cycle.

	public boolean safeClickIfPresent(By locator) {
		boolean clicked = clickWithRetries(locator, 2, false);   // 2nd try only after a blocked click or a stale element, never after a timeout
		if (!clicked) {
			log.info("[{}] Optional element not present, continuing the test: {}", ThreadContext.get("testName"), locator);
		}
		return clicked;
	}

	public WebElement safeFindElementIfPresent(By locator) {
		try {
			WebElement element = optionalWait().until(ExpectedConditions.visibilityOfElementLocated(locator));
			return element;
		} catch (TimeoutException | StaleElementReferenceException e) {
			log.info("[{}] Optional element not present, continuing the test: {}", ThreadContext.get("testName"), locator);
			return null;
		}
	}

	private WebDriverWait optionalWait() {
		return new WebDriverWait(driver, Duration.ofSeconds(ConfigManager.getInt("safeActionsOptionalWaitTime", 5)));
	}

	// Waits for the element to be present, visible and clickable, then clicks it. Returns true when it clicked.
	// refreshBetween: reload the page between tries (not after the last try, a reload then helps nobody).
	private boolean clickWithRetries(By locator, int maxAttempts, boolean refreshBetween) {
		WebDriverWait wait = refreshBetween ? getSafeWait() : optionalWait();
		for (int attempt = 1; attempt <= maxAttempts; attempt++) {
			try {
				WebElement element = wait.until(ExpectedConditions.presenceOfElementLocated(locator));
				wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
				wait.until(ExpectedConditions.elementToBeClickable(locator));
				element.click();
				log.info("[{}] Clicked {} (try {} of {})", ThreadContext.get("testName"), locator, attempt, maxAttempts);
				return true;
			} catch (TimeoutException | ElementClickInterceptedException | StaleElementReferenceException e) {
				if (!refreshBetween && e instanceof TimeoutException) {
					break;   // an optional element that never showed up: do not wait again
				}
				log.info("[{}] Could not click {} (try {} of {}): {}", ThreadContext.get("testName"), locator, attempt, maxAttempts, e.getClass().getSimpleName());
				if (refreshBetween && attempt < maxAttempts) {
					driver.navigate().refresh();
				}
			}
		}
		return false;
	}

	// Clicks and gives up quietly (returns after a log line) when the element cannot be used. For a click that must work, use requireClick.
	public void safeClick(By locator) {
		log.info("[{}] Within safeClick method", ThreadContext.get("testName"));
		int maxAttempts = attemptsFor("click", 2);
		if (!clickWithRetries(locator, maxAttempts, true)) {
			log.info("[{}] Skipping click action: element not clickable after {} attempts - {}", ThreadContext.get("testName"), maxAttempts, locator);
		}
	}

	// Returns null (not an empty list) when nothing was found; for a list the test needs, use requireElements.
	public List<WebElement> safeFindElements(By locator) {
		log.info("[{}] Within safeFindElements ", ThreadContext.get("testName"));
		int maxAttempts = attemptsFor("findElements", 2);
		for (int attempt = 1; attempt <= maxAttempts; attempt++) {
			try {
				List<WebElement> elements = getSafeWait().until(ExpectedConditions.presenceOfAllElementsLocatedBy(locator));
				log.info("[{}] Found {} elements for {} (try {} of {})", ThreadContext.get("testName"), elements.size(), locator, attempt, maxAttempts);
				return elements;
			} catch (TimeoutException | NoSuchElementException | StaleElementReferenceException e) {
				log.info("[{}] Elements not found for {} (try {} of {})", ThreadContext.get("testName"), locator, attempt, maxAttempts);
				if (attempt < maxAttempts) {
					driver.navigate().refresh();
					log.info("[{}] Refreshed the page before trying again", ThreadContext.get("testName"));
				}
			}
		}
		log.info("[{}] Skipping action: elements not found after {} attempts - {}", ThreadContext.get("testName"), maxAttempts, locator);
		return null;
	}

	// Returns null when the element is not usable; for an element the test needs, use requireElement.
	public WebElement safeFindElement(By locator) {
		log.info("[{}] Within safeFindElement method", ThreadContext.get("testName"));
		int maxAttempts = attemptsFor("findElement", 2);
		for (int attempt = 1; attempt <= maxAttempts; attempt++) {
			try {
				WebElement element = getSafeWait().until(ExpectedConditions.presenceOfElementLocated(locator));
				getSafeWait().until(ExpectedConditions.visibilityOfElementLocated(locator));
				getSafeWait().until(ExpectedConditions.elementToBeClickable(locator));
				log.info("[{}] Found {} (try {} of {})", ThreadContext.get("testName"), locator, attempt, maxAttempts);
				return element;
			} catch (TimeoutException | StaleElementReferenceException e) {
				log.info("[{}] Element not found for {} (try {} of {})", ThreadContext.get("testName"), locator, attempt, maxAttempts);
				if (attempt < maxAttempts) {
					driver.navigate().refresh();
					log.info("[{}] Refreshed the page before trying again", ThreadContext.get("testName"));
				}
			}
		}
		log.info("[{}] Skipping action: element not found after {} attempts - {}", ThreadContext.get("testName"), maxAttempts, locator);
		return null;
	}


		public WebElement safeFindElement(WebElement locator) {
			log.info("[{}] Within safeFindElement method", ThreadContext.get("testName"));

		    int attempts = 0;
		    int maxAttempts = attemptsFor("findElement", 2);
		    while (attempts < maxAttempts) {
		        try {
		        	
		            WebElement element = getSafeWait().until(ExpectedConditions.visibilityOf(locator));
		            getSafeWait().until(ExpectedConditions.elementToBeClickable(locator));
					log.info("[{}]Found the element returning it ,element ->"+element, ThreadContext.get("testName"));
		            return element;
		        } catch (TimeoutException | StaleElementReferenceException e) {
					log.info("[{}]Retrying findElement for: ->"+locator, ThreadContext.get("testName"));

		            attempts++;
		            
		                driver.navigate().refresh();
						log.info("[{}]Refrehsing the page , while trying to safely find : ->"+locator, ThreadContext.get("testName"));
		             
		             
		        }
		    }
		


			log.info("[{}] Skipping action: Element not found after "+attempts+"   attemps", ThreadContext.get("testName"));

		    log.info("[{}] {}", ThreadContext.get("testName"), "Skipping action: Element not found after " + maxAttempts + " attempts - " + locator);
		    return null;
		}







		public boolean safeClickBooleanWithScreenShot(By locator,String filterName,String filterOption) throws InterruptedException, java.util.concurrent.TimeoutException {
			    log.info("[{}] Within safeClickBooleanWithScreenShot method", ThreadContext.get("testName"));

				GenericUtility genericUtility=new GenericUtility();
				SafeActions safeAct=new SafeActions();
				ProductListingPage productPage=new ProductListingPage();
				String testName = ThreadContext.get("logFileName");
				String filterOptionToPass=filterOption;
				
		    int attempts = 0;
		    int maxAttempts = attemptsFor("clickFilterOption", 3);
		    while (attempts < maxAttempts) {
		        try {

                	genericUtility.smoothScrollToElement(productPage.getfilterHeaderByTypeAndName(filterName));
                
                	try {
                    	genericUtility.clickMoreButtonIfPresent(safeAct, genericUtility, productPage.getMoreButtonByFilterTypeAndName(filterName));

                	}catch(Exception e) {
        			    log.info("[{}] could not find more button", ThreadContext.get("testName"));
                	}
                	

                	WebElement element = getSafeWait().until(ExpectedConditions.presenceOfElementLocated(locator));
		            getSafeWait().until(ExpectedConditions.visibilityOfElementLocated(locator));
		            getSafeWait().until(ExpectedConditions.elementToBeClickable(locator));
		            element.click();
		         
		            
		            genericUtility.smoothScrollToElement(productPage.getfilterHeaderByTypeAndName(filterName));
		                   
		            
		        
		    
		            try {
                    	genericUtility.clickMoreButtonIfPresent(safeAct, genericUtility, productPage.getMoreButtonByFilterTypeAndName(filterName));
                	}catch(Exception e) {
        			    log.info("[{}] could not find more button", ThreadContext.get("testName"));
                	}
		            
		    
                	
		            genericUtility.smoothScrollToElement(productPage.getAppliedfilterByTypeAndName(filterName, filterOption));
		    
					log.info("[{}] Clicked the element using safe click ,element is "+element ,ThreadContext.get("testName"));
		            ScreenshotUtilUpdated.capture(testName,filterOptionToPass);
		            return true; // success
		        } catch (TimeoutException | ElementClickInterceptedException | StaleElementReferenceException e) {
		            log.info("[{}] {}", ThreadContext.get("testName"), "Retrying click for: " + locator + " - Attempt " + (attempts + 1));
					log.info("[{}] Cannot click the button, element ->"+locator ,ThreadContext.get("testName"));
		            attempts++;
		            
		            try {
		            	
		                   driver.navigate().refresh();
		                		
		                	log.info("[{}] Cannot apply filter taking failed screenshot for ->"+filterOption ,ThreadContext.get("testName"));
		                	genericUtility.smoothScrollToElement(productPage.getfilterHeaderByTypeAndName(filterName));
		               

		                	try {
		                    	genericUtility.clickMoreButtonIfPresent(safeAct, genericUtility, productPage.getMoreButtonByFilterTypeAndName(filterName));

		                	}catch(Exception E) {
		        			    log.info("[{}] could not find more button", ThreadContext.get("testName"));
		                	}
		                	
		       
				            ScreenshotUtilUpdated.capture(testName,filterOptionToPass,"failed filter apply screenshot-");
		                
		                
						log.info("[{}] Refrshing the page , while trying to click ->"+locator ,ThreadContext.get("testName"));



		     }
		            catch(Exception ee) {

		            }
		    }
		    }
			log.info("[{}]Skipping click action: Element not clickable after"+attempts+"   attempts" ,ThreadContext.get("testName"));

		    log.info("[{}] {}", ThreadContext.get("testName"), "Skipping click action: Element not clickable after " + maxAttempts + " attempts - " + locator);
			return false;
		    }
		
		
		
		
		
		
		public String safeGetFilterOptionText(By locator, int index) {

		    for (int attempt = 1; attempt <= 3; attempt++) {
		        try {
		            log.info("[{}] Trying to read filter option {} (attempt {}/3)",
		                     ThreadContext.get("testName"), index, attempt);

		   
		            List<WebElement> list= getSafeWait().until(ExpectedConditions.presenceOfAllElementsLocatedBy(locator));

		            if (index >= list.size()) {
		                log.warn("[{}] Index {} out of bounds (size={})",
		                         ThreadContext.get("testName"), index, list.size());
		                return "";
		            }

		            String text = list.get(index).getText().trim();
		            log.info("[{}] Successfully read filter option {} = '{}'",
		                     ThreadContext.get("testName"), index, text);
		            return text;   // SUCCESS

		        } catch (StaleElementReferenceException sere) {
		            log.warn("[{}] Stale element for index {} on attempt {}/3 — retrying...",
		                     ThreadContext.get("testName"), index, attempt);
		        } catch (Exception e) {
		            log.warn("[{}] Error reading filter option {} on attempt {}/3 — {}",
		                     ThreadContext.get("testName"), index, attempt, e.getMessage());
		        }

		    }

		    log.error("[{}] Failed to read filter option {} after 3 attempts",
		              ThreadContext.get("testName"), index);

		    return "";
		}


}
