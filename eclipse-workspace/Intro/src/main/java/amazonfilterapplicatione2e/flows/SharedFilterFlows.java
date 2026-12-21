package main.java.amazonfilterapplicatione2e.flows;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;

import main.java.amazonfilterapplicatione2e.base.BasePage;
import main.java.amazonfilterapplicatione2e.captcha.BlockerHandler;
import main.java.amazonfilterapplicatione2e.configManager.ConfigManager;
import main.java.amazonfilterapplicatione2e.logger.LoggerUtility;
import main.java.amazonfilterapplicatione2e.pages.ProductListingPage;
import main.java.amazonfilterapplicatione2e.safeActions.SafeActions;
import main.java.amazonfilterapplicatione2e.utilities.CardChecks;
import main.java.amazonfilterapplicatione2e.utilities.GenericUtility;
import main.java.amazonfilterapplicatione2e.utilities.IgnoreList;
import main.java.amazonfilterapplicatione2e.utilities.ScreenshotUtilUpdated;

// The shared flow behind most older tests. For each option of a filter: click it, confirm it shows as applied (the filter group's own "Clear" link),
// open the first products (or, when readListingOnly is true, read only the result cards) and collect the details of each product into one map.
// The test then compares these maps with the filter. How many options and products are used comes from ConfigManager.getLimit (UtilData.properties, IS_CRON).
public class SharedFilterFlows extends BasePage {

	
	
	private  final Logger log = LoggerUtility.getLogger(SharedFilterFlows.class);

	SafeActions safeAct;
	GenericUtility genericUtility;
	BlockerHandler blockerHandler;
	ProductListingPage productPage;

	// Filter options that did not show as applied after the click. The tests report them (a soft assertion).
	public List<String> notAppliedOptions = new ArrayList<>();
	// Options that were in the list when the names were read but were gone when their turn came. They are logged, not failed.
	public List<String> droppedOptions = new ArrayList<>();
	// The folded section of the product page's technical details that the running filter needs ("" = none). Set per call.
	private String sectionToOpen = "";
	
	public SharedFilterFlows() {
		
		this.productPage= new ProductListingPage();
		this.safeAct = new SafeActions();
		this.genericUtility = new GenericUtility();
		this.blockerHandler = new BlockerHandler();
	}
	
	
	// The usual call: opens every product page and reads its details.
	public List<Map<String, Object>> applyFilterAndValidateProductsWithResult(By filterOptionsBy, String filterName) throws InterruptedException, TimeoutException {
		return applyFilterAndValidateProductsWithResult(filterOptionsBy, filterName, false);
	}

	// readListingOnly = true reads only the card in the results list (used by the Discount test) and opens no product page.
	public List<Map<String, Object>> applyFilterAndValidateProductsWithResult(By filterOptionsBy, String filterName, boolean readListingOnly) throws InterruptedException, TimeoutException {
		return applyFilterAndValidateProductsWithResult(filterOptionsBy, filterName, readListingOnly, null);
	}

	// The same, and skipOptions are option names that are never applied or read (the ignore list, see utilities/IgnoreList).
	// The options are picked BY NAME: the names are read once, the skipped names are taken out, the run limit is applied to what is left,
	// and each name is applied when its turn comes. A name that is no longer in the live list then is dropped (warning), not failed.
	public List<Map<String, Object>> applyFilterAndValidateProductsWithResult(By filterOptionsBy, String filterName, boolean readListingOnly, List<String> skipOptions) throws InterruptedException, TimeoutException {

		String testName = ThreadContext.get("testName");
		log.info("[{}] Within applyFilterAndValidateProductsWithResult method", testName);

		notAppliedOptions = new ArrayList<>();
		droppedOptions = new ArrayList<>();
		sectionToOpen = filterName.equalsIgnoreCase("displaytype") ? "Display" : "";



		genericUtility.waitForCompleteList(filterOptionsBy);   // count the options only once the list is complete
		List<WebElement> filterOptions = safeAct.safeFindElements(filterOptionsBy);
		List<Map<String, Object>> results = new ArrayList<>();

		// safeFindElements returns null (not an empty list) once it exhausts its own retries.
		if (filterOptions == null) {
			log.warn("[{}] No filter options found for locator -> {}", ThreadContext.get("testName"), filterOptionsBy);
			return results;
		}

		log.info("[{}] Within applyFilterAndValidateProductsWithResult filterOptions size is -> "+filterOptions.size(), ThreadContext.get("testName"));

		
		boolean isCron = Boolean.parseBoolean(System.getenv("IS_CRON"));

		// The names, read once: text trimmed, blank ones left out (a hidden option, for example one under "See more", reads blank and cannot be
		// clicked), each name once, in the order of the page.
		LinkedHashSet<String> nameSet = new LinkedHashSet<>();
		for (WebElement option : filterOptions) {
			try {
				String name = collapse(option.getText());
				if (!name.isEmpty()) {
					nameSet.add(name);
				}
			} catch (WebDriverException e) {
				log.info("[{}] An option of '{}' changed while its name was read: {}", testName, filterName, firstLine(e.getMessage()));
			}
		}
		List<String> names = new ArrayList<>(nameSet);
		if (names.isEmpty()) {
			log.warn("[{}] '{}': the list counted {} option(s) but no option name could be read (the list changed between the count and the read); nothing will be checked",
					testName, filterName, filterOptions.size());
			return results;
		}

		// The ignore list first, then the run limit on what is left.
		names = IgnoreList.leaveOut(testName, filterName, names, names, skipOptions);

		// How many filter options to run: a number or "all", never more than the page shows (see ConfigManager.getLimit).
		// Discount (readListingOnly) has its own keys.
		int filterOptionSize;
		if (readListingOnly) {
			filterOptionSize = ConfigManager.getLimit("discountFilterOptions", names.size());
		} else if (isCron) {
			filterOptionSize = ConfigManager.getLimit("runForAllFilterOptionsCI", "overideFilteOptionsCount", names.size());
		} else {
			filterOptionSize = ConfigManager.getLimit("runForAllFilterOptions", "overideFilteOptionsCount", names.size());
		}
		names = names.subList(0, filterOptionSize);
		log.info("[{}] FILTER '{}': checking {} option(s): [{}]", testName, filterName, names.size(), String.join(" | ", names));

		// The address of the results page before any option is applied. clearOption goes back to it if Clear fails.
		String listingUrl = driver.getCurrentUrl();

		for (int filterOption = 0; filterOption < names.size(); filterOption++) {
			String filterValue = names.get(filterOption);
			log.info("[{}] OPTION {} of {}: '{}'", testName, filterOption + 1, names.size(), filterValue);

			// The list may have changed since the names were read (Amazon changes some lists). Look once, wait 3 s, look again: still gone = dropped, not failed.
			boolean gone = !isStillListed(filterOptionsBy, filterValue);
			if (gone) {
				pause(3000);
				gone = !isStillListed(filterOptionsBy, filterValue);
			}
			if (gone) {
				droppedOptions.add(filterValue);
				log.warn("[{}] '{}' is no longer in the '{}' list (Amazon changed it since it was read), so it is dropped, not failed", testName, filterValue, filterName);
				continue;
			}

			// Click, check it shows as selected (reload once and click again if it does not): see GenericUtility.applyOption.
			// If it still does not, the products below are not filtered, so record the reason, skip this option, and go on.
			String notApplied = genericUtility.applyOption(safeAct, filterName, filterValue, listingUrl);
			blockerHandler.clearBlockers();
			if (notApplied != null) {
				log.error("[{}] Filter '{}': {}", ThreadContext.get("testName"), filterName, notApplied);
				notAppliedOptions.add(notApplied);
				continue;
			}

			
		
			String currentWindow = driver.getWindowHandle();

			genericUtility.waitForCompleteList(productPage.productNameListingPageBy);   // count the products only once the list is complete
			List<WebElement> productNameListingPage = safeAct.safeFindElements(productPage.productNameListingPageBy);
			int productNameListingPageSize=productNameListingPage.size();
			
			
			// How many products (Discount: cards) to read per option. Discount has its own key.
			if (readListingOnly) {
				productNameListingPageSize = ConfigManager.getLimit("discountCardsPerOption", productNameListingPageSize);
			} else if (isCron) {
				productNameListingPageSize = ConfigManager.getLimit("runForAllProductsUnderListingCI", "overideProductsListingCount", productNameListingPageSize);
			} else {
				productNameListingPageSize = ConfigManager.getLimit("runForAllProductsUnderListing", "overideProductsListingCount", productNameListingPageSize);
			}
			
			
			
			
	
			for (int productIndex = 1; productIndex <=productNameListingPageSize-1; productIndex++) {
				
				
			
				productNameListingPage=safeAct.safeFindElements(productPage.productNameListingPageBy);
				
				if (productIndex >= productNameListingPage.size()) {
				    break;
				}
				log.info("[{}] Within productNameListingPage loop in applyFilterAndValidateProductsWithResult", ThreadContext.get("testName"));

				Map<String, Object> productResult = readListingOnly
						? readListingDiscount(productIndex, filterValue)
						: applyFilterOptionsAndFetchProductDetailsGlobal(productIndex, filterValue, currentWindow, safeAct);
				log.info("[{}]  Added 'filter','title','keyFeatures', 'about', 'techDetails' into the Map -> productResult", ThreadContext.get("testName"));

				results.add(productResult);
				log.info("[{}]  Added 'productResult' Map into the 'results' i.e list of maps ", ThreadContext.get("testName"));
				log.info("[{}]==========================================================================================================", ThreadContext.get("testName"));

			}

			genericUtility.clearOption(safeAct, filterName, listingUrl);
			log.info("[{}] Clearing the filter value ->"+filterValue+"within productNameListingPage loop", ThreadContext.get("testName"));

			log.info("[{}]==========================================================================================================", ThreadContext.get("testName"));
			log.info("[{}]==========================================================================================================", ThreadContext.get("testName"));

		}
		log.info("[{}] returning the 'results' i.e list of Maps; dropped (no longer listed): {}", ThreadContext.get("testName"), CardChecks.joinOrNone(droppedOptions));
		return results;
	}

	// True when the live list has this option, or when the list cannot be read or is empty (that says nothing about this option: it goes on
	// to be applied and fails there with its own reason). Looks without waiting. The page's text of every option is read in ONE call (an option
	// under a collapsed "See more" shows no text, but its textContent is there); the text as shown is only looked at when that finds nothing.
	@SuppressWarnings("unchecked")
	private boolean isStillListed(By filterOptionsBy, String name) {
		try {
			List<WebElement> live = driver.findElements(filterOptionsBy);
			if (live.isEmpty()) {
				return true;
			}
			List<String> held = (List<String>) ((JavascriptExecutor) driver).executeScript("return arguments[0].map(e => e.textContent);", live);
			if (held.stream().anyMatch(text -> IgnoreList.sameName(text, name))) {
				return true;
			}
			return live.stream().anyMatch(option -> IgnoreList.sameName(option.getText(), name));
		} catch (WebDriverException e) {
			return true;
		}
	}

	
	
	
	// Reads the discount shown on a product's card in the results list, for example "(44% off)" -> 44.
	// "discount" stays null when the card shows none. The product page is not opened.
	public Map<String, Object> readListingDiscount(int productIndex, String filterValue) {
		Map<String, Object> productResult = new HashMap<>();
		productResult.put("filter", filterValue);
		productResult.put("title", "");
		productResult.put("discount", null);

		try {
			WebElement title = driver.findElement(productPage.getProductByIndex(productIndex));
			WebElement card = title.findElement(By.xpath("./ancestor::div[@data-component-type='s-search-result']"));
			String cardText = card.getText().replaceAll("\\s+", " ");

			java.util.regex.Matcher percent = java.util.regex.Pattern.compile("(\\d+)% off").matcher(cardText);
			productResult.put("title", title.getText().trim());
			productResult.put("cardText", cardText);   // kept so a surprising number can be traced to the card text
			if (percent.find()) {
				productResult.put("discount", Integer.parseInt(percent.group(1)));
			}
		} catch (Exception e) {
			log.warn("[{}] Could not read the card of product {} for filter '{}': {}", ThreadContext.get("testName"), productIndex, filterValue, e.getMessage());
		}
		return productResult;
	}


	// The technical details of a product page are folded sections ("Display", "Connectivity", ...). Their rows are not in the page until the
	// heading is clicked, so the text read before shows only the headings (Main #70 and #72: no "Display Type" row in 186 products).
	// Opens the section with this heading, if the page has it, and waits for it to show as expanded. No section name: nothing to do.
	private void openTechnicalDetailsSection(String sectionName) {
		if (sectionName.isEmpty()) {
			return;
		}
		By header = By.xpath("//div[@id='prodDetails']//a[contains(@class,'a-expander-header')][.//span[normalize-space(text())='" + sectionName + "']]");
		if (safeAct.safeFindElementIfPresent(header) == null) {
			log.info("[{}] The technical details have no '{}' section to open", ThreadContext.get("testName"), sectionName);
			return;
		}
		genericUtility.smoothScrollToElement(header);
		if (safeAct.safeClickIfPresent(header)) {
			try {
				wait.until(d -> "true".equals(d.findElement(header).getAttribute("aria-expanded")));
				log.info("[{}] Opened the '{}' section of the technical details", ThreadContext.get("testName"), sectionName);
			} catch (Exception e) {
				log.warn("[{}] The '{}' section did not show as expanded: {}", ThreadContext.get("testName"), sectionName, e.getMessage());
			}
		}
	}

	public Map<String, Object>applyFilterOptionsAndFetchProductDetailsGlobal(
			 
		    int productIndex,
		    String filterValue,
	        String currentWindow,
	        SafeActions safeAct

		 ) throws InterruptedException, TimeoutException{
 

	 String testName = ThreadContext.get("logFileName");
	 int beforeProductClick = driver.getWindowHandles().size();
	
	 
	 Map<String, Object> productResult = new HashMap<>();
	 productResult.put("filter", filterValue);
	 
	try {
		
		WebElement productElement = safeAct.requireElement(productPage.getProductByIndex(productIndex));
		genericUtility.smoothScrollToElement(productPage.getProductByIndex(productIndex));
		log.info("[{}] Getting product by index in productNameListingPage loop", testName);
		
	
		boolean isWindowOpened=genericUtility.openClickOnNewPage(productElement,beforeProductClick);

		log.info("[{}] Opened product in new tab via Ctrl+Click inside productNameListingPage loop", testName);

		if(isWindowOpened) {
			genericUtility.waitForNewWindowAndSwitch(currentWindow,beforeProductClick);
			log.info("[{}] Swithcing to the new window  within productNameListingPage loop", testName);
		}else {
			 log.warn("[{}] Could not open product in a new tab", testName);
		}
} catch (Exception e) {
	log.info("[{}] Failed to Ctrl+Click product index " + productIndex+"  for filter value->"+filterValue, testName);
}

log.info("[{}] Clicked product name to open in new tab from productNameListingPage loop", testName);

// If the click didn't open a new tab, it may have navigated in the same tab (fine, keep going)
// or done nothing at all (still on the listing page). This tells the two apart before we spend
// time on the retry-heavy scrape/click calls below, which would otherwise just time out.
try {
	blockerHandler.clearBlockers();
} catch (Exception e) {
	log.warn("[{}] Blocker on product page did not clear: {}", testName, e.getMessage());
}

// (said "not loaded" for about half of the loaded pages: a wrapped title is covered by its parent at the centre point)
boolean productPageLoaded = genericUtility.isElementVisible(productPage.productNameIndividualPage);
if (!productPageLoaded) {
	log.warn("[{}] Product detail page did not load for index {} filter '{}'; skipping detail scrape to avoid redundant retries/timeouts", testName, productIndex, filterValue);
}

// Wait for the parts of the product page, then read only the parts that exist (a missing part used to cost a long wait
// and a page refresh inside fetchTextWithRetries).
boolean[] sectionPresent = productPageLoaded ? genericUtility.waitForProductSections() : new boolean[4];
String name="";
try {
if (productPageLoaded) {
name = genericUtility.fetchTextWithRetries(productPage.productNameIndividualPage, safeAct);
String keyFeatures = sectionPresent[1] ? genericUtility.fetchTextWithRetries(productPage.productKeyFeatureBlock, safeAct) : "";
String about = sectionPresent[2] ? genericUtility.fetchTextWithRetries(productPage.aboutThisItemBulletPoint, safeAct) : "";
if (sectionPresent[3]) {
	openTechnicalDetailsSection(sectionToOpen);
}
String techDetails = sectionPresent[3] ? genericUtility.fetchTextWithRetries(productPage.technicalDetailsBlockIndividualPage, safeAct) : "";

genericUtility.addFieldIfPresent("title",name ,filterValue,productIndex,productResult);
genericUtility.addFieldIfPresent("keyFeatures",keyFeatures ,filterValue,productIndex,productResult);
genericUtility.addFieldIfPresent("about",about ,filterValue,productIndex,productResult);
genericUtility.addFieldIfPresent("techDetails",techDetails ,filterValue,productIndex,productResult);
log.info("[{}] Extracting 'name' , 'keyFeatures', 'about' , 'techDetails' within productNameListingPage loop", testName);
}

}catch(Exception e) {
	log.info("[{}] Something went wrong while switching or extracting the details", testName);

}


try {
	if (productPageLoaded) {
	 if(genericUtility.isElementInViewport(productPage.showMoreOnlyIndividualPage)) {
     	String productNamePlusIndex="Product Index="+productIndex;
     	genericUtility.smoothScrollToElement(productPage.reportAnIssue);

     	ScreenshotUtilUpdated.capture(testName, filterValue, productNamePlusIndex);
			log.info("[{}] Within Try block  clicking 'show more' hence Taking screen shot available button on ui", testName);
     }else {
    	 // The button exists only on some product pages. Look for it with the short optional wait FIRST: scrolling to a missing
    	 // button used to cost a full wait-refresh-wait (about 13 s) before the optional click even started.
    	 if (safeAct.safeFindElementIfPresent(genericUtility.seeMoreProductDetailsButtonIndividualPageBy) != null) {
    		 genericUtility.smoothScrollToElement(genericUtility.seeMoreProductDetailsButtonIndividualPageBy);
    		 safeAct.safeClickIfPresent(genericUtility.seeMoreProductDetailsButtonIndividualPageBy);
    	 }
			 log.info("[{}] Within try block for clicking see more deatils within productNameListingPage loop", testName);
     }
	}

} catch (Exception e1) {
    
	genericUtility.smoothScrollToElement(productPage.showMoreOnlyIndividualPage);
	
	
	String productNamePlusIndex="Product Name="+name+"  "+"Product Index="+productIndex;
	ScreenshotUtilUpdated.capture(testName, filterValue, productNamePlusIndex);
	log.info("[{}] Within catch block Cannot click 'see more details' hence Taking screen shot available button on ui", testName);

   
	log.info("[{}] Within catch block for clicking 'see more deatils' within productNameListingPage loop", testName);
 
}finally {
	// Only close/switch if we actually left the listing window; closeCurrentWindowAndSwitchBack
	// closes every handle that isn't currentWindow, so calling it while already back on
	// currentWindow (e.g. click never navigated) would otherwise close all other open windows.
	if(!driver.getWindowHandle().equals(currentWindow)){
	genericUtility.closeCurrentWindowAndSwitchBack(currentWindow);
	log.info("[{}]  going back to product listing via closeCurrentWindowAndSwitchBack ", testName);
	}else {
		log.info("[{}]  Already on the original window -> {}; nothing to close", testName, currentWindow);
	}
}


 return  productResult;


 }


}
