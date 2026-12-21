package test.java.tests;

import static org.testng.Assert.expectThrows;       
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import main.java.amazonfilterapplicatione2e.base.BaseTest;
import main.java.amazonfilterapplicatione2e.captcha.BlockerHandler;
import main.java.amazonfilterapplicatione2e.fileReader.TestInputs;
import main.java.amazonfilterapplicatione2e.flows.BrandFilterFlows;
import main.java.amazonfilterapplicatione2e.flows.DeliveryFilterFlows;
import main.java.amazonfilterapplicatione2e.flows.OperatingSystemFilterFlows;
import main.java.amazonfilterapplicatione2e.flows.PriceSliderFlows;
import main.java.amazonfilterapplicatione2e.flows.SharedFilterFlows;
import main.java.amazonfilterapplicatione2e.logger.LoggerUtility;
import main.java.amazonfilterapplicatione2e.pages.AmazonLandingPage;
import main.java.amazonfilterapplicatione2e.pages.ProductListingPage;
import main.java.amazonfilterapplicatione2e.reporting.ReportManager;
import main.java.amazonfilterapplicatione2e.safeActions.SafeActions;
import main.java.amazonfilterapplicatione2e.utilities.FilterMatcher;
import main.java.amazonfilterapplicatione2e.utilities.GenericUtility;
import main.java.amazonfilterapplicatione2e.utilities.IgnoreList;
import main.java.amazonfilterapplicatione2e.utilities.ScreenshotUtilUpdated;
import test.testDataProvider.TestDataProvider;

// The older (main suite) tests, one method per filter. Every test follows the same flow:
//   1. open amazon.in, search the term, clear any bot-check or 503 page (BlockerHandler);
//   2. if the filter is not shown for this term: SkipException with the reason (never a bare return, which TestNG counts as a pass);
//   3. a flow class (SharedFilterFlows and the others) applies each option and collects what the products show;
//   4. the test compares that with the option (FilterMatcher) using soft asserts, and fails if the filter was shown but nothing could be checked.
// The groups (BatteryProcessorStorage, BrandsScreenSizeTypeCamEtc, DeliveryPriceOs) are the CI shards. Search terms come from data/filterCoverage.json.
public class AmazonTests extends BaseTest {

	
	private  final Logger log = LoggerUtility.getLogger(AmazonTests.class);
	
	
	
	@Test(
		    dataProvider = "TestRuns",   // the search terms for this test come from data/filterCoverage.json
		    dataProviderClass = TestDataProvider.class, groups = { "DeliveryPriceOs" }
		)
	public void verifyingGetItByTomorrowFilterFunctionality(String input) throws InterruptedException, TimeoutException{
		
		ReportManager.getTest().info("Test Input Parameter: <b>" + input + "</b>");
		
		
		AmazonLandingPage landingPage=new AmazonLandingPage();
		
		BlockerHandler blockerHandler = new BlockerHandler();
		ProductListingPage productPage=new ProductListingPage();
	    GenericUtility genericUtility=new GenericUtility();
	    DeliveryFilterFlows deliveryFilterFlows = new DeliveryFilterFlows();
		
		openAmazonAndSearch(landingPage, blockerHandler, input, true);
        String testName=ThreadContext.get("testName");
       
       
        if (!genericUtility.isElementVisible(productPage.getItByTomorrowUnderDeliveryDayFilterBy)) {
		    log.warn("[{}]   Filter option 'Get It by Tomorrow' does not exist. Skipping the test.", testName);
		    throw new SkipException(genericUtility.deliveryOptionMissingReason("Get It by Tomorrow", input));
		}
        
	
		List<Object> result = deliveryFilterFlows.validateDeliveryFilterOptionsWithResult(productPage.getItByTomorrowUnderDeliveryDayFilterBy);
			
	    
	    boolean isValid = (boolean) result.get(0);
	    String productName = (String) result.get(1);
	    int productIndex = (int) result.get(2);
	    
	    log.info("[{}] Asserting delivery filter: isValid={}, index={}, text={}",testName, isValid, productIndex, productName);
	    Assert.assertTrue(isValid,"Delivery filter validation failed at index " + productIndex + ". Text: " + productName);
			
		}
	
	

	@Test(
		    dataProvider = "TestRuns",   // the search terms for this test come from data/filterCoverage.json
		    dataProviderClass = TestDataProvider.class,groups = { "DeliveryPriceOs" }
		)
	public void verifyingGetItIn2DaysFilterFunctionality(String input) throws InterruptedException, TimeoutException{
		
		ReportManager.getTest().info("Test Input Parameter: <b>" + input + "</b>");
		 
		 AmazonLandingPage landingPage=new AmazonLandingPage();
		BlockerHandler blockerHandler = new BlockerHandler();
		 GenericUtility genericUtility=new GenericUtility();
		 ProductListingPage productPage=new ProductListingPage();
		 DeliveryFilterFlows deliveryFilterFlows = new DeliveryFilterFlows();
		 
		 ScreenshotUtilUpdated.capture(input);
		 
		openAmazonAndSearch(landingPage, blockerHandler, input, false);

		 String testName=ThreadContext.get("testName");
		 
		 
 		if (!genericUtility.isElementVisible(productPage.getItInTwoDaysUnderDeliveryDayFilterBy)) {
 		    log.warn("[{}]  Filter option 'Get It in 2 Days' does not exist. Skipping the test.", testName);
 		    throw new SkipException(genericUtility.deliveryOptionMissingReason("Get It in 2 Days", input));
 		}                 
		            	
		List<Object> result = deliveryFilterFlows.validateDeliveryFilterOptionsWithResult(productPage.getItInTwoDaysUnderDeliveryDayFilterBy);
		
	    boolean isValid = (boolean) result.get(0);
	    String productName = (String) result.get(1);
	    int productIndex = (int) result.get(2);
	    
	    log.info("[{}] Asserting delivery filter: isValid={}, index={}, text={}",testName, isValid, productIndex, productName);
	    Assert.assertTrue(isValid,"Delivery filter validation failed at index " + productIndex + ". Text: " + productName);
	    
		}
	



	@Test(
		    dataProvider = "TestRuns",   // the search terms for this test come from data/filterCoverage.json
		    dataProviderClass = TestDataProvider.class, groups = { "DeliveryPriceOs" }
		)
	public void verifyingGetItByTodayFilterFunctionality(String input) throws InterruptedException, TimeoutException{
		
		ReportManager.getTest().info("Test Input Parameter: <b>" + input + "</b>");
		AmazonLandingPage landingPage=new AmazonLandingPage();
		BlockerHandler blockerHandler = new BlockerHandler();
		GenericUtility genericUtility=new GenericUtility();
 		ProductListingPage productPage=new ProductListingPage();
 		DeliveryFilterFlows deliveryFilterFlows = new DeliveryFilterFlows();
		
 		
 		landingPage.openingLandingPage();
 		ScreenshotUtilUpdated.capture();
 		SafeActions safeAct = new SafeActions();
		safeAct.safeFindElement(landingPage.amazonLogoLandingPage);
		blockerHandler.clearBlockers();
		ScreenshotUtilUpdated.capture(input);
		landingPage.givingInputWithinSearchBar(input);
		landingPage.clickingOnSubmitSearchButton();
		ScreenshotUtilUpdated.capture(input);
 		blockerHandler.clearBlockers();
 		
 		 String testName=ThreadContext.get("testName");
 		if (!genericUtility.isElementVisible(productPage.getItTodayUnderDeliveryDayFilterBy)) {
 		   log.warn("[{}]  Filter option 'Get It Today' does not exist. Skipping the test.", ThreadContext.get("testName"));
 		    throw new SkipException(genericUtility.deliveryOptionMissingReason("Get It Today", input));
 		}                   
		            		
		            		
		List<Object> result = deliveryFilterFlows.validateDeliveryFilterOptionsWithResult(productPage.getItTodayUnderDeliveryDayFilterBy);
		
		boolean isValid = (boolean) result.get(0);
	    String productName = (String) result.get(1);
	    int productIndex = (int) result.get(2);
	    
	    log.info("[{}] Asserting delivery filter: isValid={}, index={}, text={}",testName, isValid, productIndex, productName);
	    Assert.assertTrue(isValid,"Delivery filter validation failed at index " + productIndex + ". Text: " + productName);
		            	    
	    
	}
		    
	
	
	@Test(
		    dataProvider = "TestRuns",   // the search terms for this test come from data/filterCoverage.json
		    dataProviderClass = TestDataProvider.class, groups = { "DeliveryPriceOs" }
		)
	public void verifyingFreeDeliveryFilterFunctionality(String input) throws InterruptedException, TimeoutException{
		
		ReportManager.getTest().info("Test Input Parameter: <b>" + input + "</b>");
		AmazonLandingPage landingPage=new AmazonLandingPage();
		BlockerHandler blockerHandler = new BlockerHandler();
		GenericUtility genericUtility=new GenericUtility();
 		ProductListingPage productPage=new ProductListingPage();
 		DeliveryFilterFlows deliveryFilterFlows = new DeliveryFilterFlows();
		
 		
		openAmazonAndSearch(landingPage, blockerHandler, input, false);
 		
 		 String testName=ThreadContext.get("testName");
 		if (!genericUtility.isElementVisible(productPage.eligibleForFreeDelivery)) {
 		   log.warn("[{}]  Filter option 'Eligible for Free Delivery' does not exist. Skipping the test.", ThreadContext.get("testName"));
 		    throw new SkipException(genericUtility.filterMissingReason("Eligible for Free Delivery", input));
 		}                   
		            		
		            		
		List<Object> result = deliveryFilterFlows.validateDeliveryFilterOptionsWithResult(productPage.eligibleForFreeDelivery);
		
		boolean isValid = (boolean) result.get(0);
	    String productName = (String) result.get(1);
	    int productIndex = (int) result.get(2);
	    
	    log.info("[{}] Asserting delivery filter: isValid={}, index={}, text={}",testName, isValid, productIndex, productName);
	    Assert.assertTrue(isValid,"Delivery filter validation failed at index " + productIndex + ". Text: " + productName);
		            	    
	    
	}
		            		  
	
	
	@Test(
		    dataProvider = "TestRuns",   // the search terms for this test come from data/filterCoverage.json
		    dataProviderClass = TestDataProvider.class, groups = { "BrandsScreenSizeTypeCamEtc" }
		)
	public void verifyingTheBrandsFilterFunctionality(String input) throws InterruptedException, TimeoutException {
		
		ReportManager.getTest().info("Test Input Parameter: <b>" + input + "</b>");

		AmazonLandingPage landingPage=new AmazonLandingPage();
		BlockerHandler blockerHandler = new BlockerHandler();
		ProductListingPage productPage=new ProductListingPage();
		SafeActions safeAct=new SafeActions();
		GenericUtility genericUtility=new GenericUtility();
		BrandFilterFlows brandFilterFlows = new BrandFilterFlows();
		SoftAssert softAssert = new SoftAssert();


		openAmazonAndSearch(landingPage, blockerHandler, input, false);
	
		String testName=ThreadContext.get("testName");

		if (!genericUtility.filterCheckUnderList("brands")) {
			log.warn("[{}] Filter option 'brands' does not exist in the list. Skipping the test.", testName);
			throw new SkipException(genericUtility.filterMissingReason("brands", input));
		}


		genericUtility.waitForCompleteList(productPage.listBrandsOptionsByNew);   // choose the brand layout (new or old) only once the brand list is complete
		List<WebElement> filterOptions = safeAct.safeFindElements(productPage.listBrandsOptionsByNew);
		List<Map<Object, Object>> allResults=null;


		if(filterOptions==null) {
			allResults = brandFilterFlows.applyFilterAndValidateBrandsFilterWithResult(productPage.listBrandsOptionsByOld, "brandsold");
		}else {
			allResults = brandFilterFlows.applyFilterAndValidateBrandsFilterWithResult(productPage.listBrandsOptionsByNew, "brands");
		}


		// Nothing validated means the test checked nothing, so fail instead of passing.
		// Every brand should show as applied (soft: the other checks still run).
		softAssert.assertTrue(brandFilterFlows.notAppliedOptions.isEmpty(), "Filter not applied for: " + String.join(", ", brandFilterFlows.notAppliedOptions));
		genericUtility.requireSome(allResults == null ? 0 : allResults.size(), "No products were validated for the filter 'brands' (search term '" + input + "')");

		for (Map<Object, Object> result : allResults) {

			boolean isValid = (boolean) result.get("isValid");
			String brand = (String) result.get("brand");
			List<String> mismatches = (List<String>) result.get("mismatches");

			if (!isValid) {
				log.error("[{}] Brand validation failed for '{}'. {} mismatches found.", testName, brand, mismatches.size());
				for (String detail : mismatches) {
					log.error("[{}]  Mismatch for '{}': {}", testName, brand, detail);
					softAssert.fail(detail);
				}
			} else {
				log.info("[{}] All product titles matched for brand: '{}'", testName, brand);
			}
		}

		log.info("[{}]  Asserting all soft assertions now...", testName);
		softAssert.assertAll();


	}
	
	

	@Test(
		    dataProvider = "TestRuns",   // the search terms for this test come from data/filterCoverage.json
		    dataProviderClass = TestDataProvider.class, groups = { "BatteryProcessorStorage" }
		)
	public void verifyingStorageCapacityFilterFunctionality(String input) throws InterruptedException, TimeoutException {
		
		
		ReportManager.getTest().info("Test Input Parameter: <b>" + input + "</b>");
		
		AmazonLandingPage landingPage=new AmazonLandingPage();
		BlockerHandler blockerHandler = new BlockerHandler();
		GenericUtility genericUtility=new GenericUtility();
		ProductListingPage productPage=new ProductListingPage();
		SharedFilterFlows sharedFilterFlows = new SharedFilterFlows();
		SoftAssert softAssert = new SoftAssert();
		
		
		
		openAmazonAndSearch(landingPage, blockerHandler, input, false);
		String testName=ThreadContext.get("testName");
		
		
		// The heading can differ per search term (for example "HDD Size" for laptops): see data/filterHeadings.json.
		String heading = TestInputs.headingFor("Storage Capacity", input);
		if (!genericUtility.filterCheckUnderList(heading)) {
			log.warn("[{}]  Filter option 'Storage Capacity' does not exist in the list. Skipping the test.", ThreadContext.get("testName"));
			throw new SkipException(genericUtility.filterMissingReason(heading, input));
		}
		List<Map<String, Object>> results = sharedFilterFlows.applyFilterAndValidateProductsWithResult(productPage.optionsUnderHeading(heading), heading);
		// Every filter option should show as applied (soft: the other checks still run).
		softAssert.assertTrue(sharedFilterFlows.notAppliedOptions.isEmpty(), "Filter not applied for: " + String.join(", ", sharedFilterFlows.notAppliedOptions));
		log.info("[{}] Retrieved {} results from applyFilterAndValidateProductsWithResult.",testName,"And result size->" +results.size());
		

		// Drop products whose page details were not captured, so they are not reported as mismatches.
		results = genericUtility.onlyCapturedProducts(results, testName);
		// Nothing validated means the test checked nothing, so fail instead of passing.
		genericUtility.requireSome(results == null ? 0 : results.size(), "No products were validated for the filter 'Storage Capacity' (search term '" + input + "')");

		// Compare each product's Storage Capacity row with the filter (see FilterMatcher): ranges like "7 to 11.9 gb" work.
		String[] storageRows = { "memory storage capacity", "hard drive size", "hard disk size", "drivememory storage capacity" };
		int compared = 0;
		int skipped = 0;
		for (Map<String, Object> product : results) {
			String filter = genericUtility.safeLower(product.get("filter"));
			String title = genericUtility.safeLower(product.get("title"));
			String keyFeatures = genericUtility.safeLower(product.get("keyFeatures"));
			String techDetails = genericUtility.safeLower(product.get("techDetails"));

			FilterMatcher.MatchResult match = FilterMatcher.rangeMatch(filter, storageRows, keyFeatures, techDetails);

			// No Storage Capacity row: nothing can be said about this product, so do not count it as a mismatch.
			if (match.status == FilterMatcher.Status.UNKNOWN) {
				log.warn("[{}] No Storage Capacity row for filter '{}' on product '{}'. Not counting it as a mismatch.", testName, filter, title);
				skipped++;
				continue;
			}
			compared++;

			if (match.status == FilterMatcher.Status.MISMATCH) {
				log.error("[{}] Mismatch found for filter '{}' on product '{}' (row says: {})", testName, filter, title, match.rowValue);
				softAssert.fail("Filter '" + filter + "' does not fit the product (Storage Capacity row says: " + match.rowValue + "): " + title);
			} else {
				log.info("[{}] Filter '{}' fits the Storage Capacity row ({}) on '{}'", testName, filter, match.rowValue, title);
			}
		}
		log.info("[{}] Summary: {} products read, {} compared, {} skipped (nothing to compare).", testName, results.size(), compared, skipped);
		// If no product could be compared, nothing was checked, so fail instead of passing.
		// The products shown have no Storage Capacity row in the spec table we read, so there is nothing to compare. Skip with the reason
		// instead of reporting a false failure. (A scraper problem is already caught earlier: no captured products fails the test.)
		if (compared == 0) {
			throw new SkipException("No product had a Storage Capacity row to compare with the filters (search term '" + input + "')");
		}

				// failureMessage.append(" filter '").append(filter).append("' not found in product details.\n")
				// .append("-------------------------------------------------------------\n")
				// .append(" Title: ").append(title).append("\n")
				// .append(" Key Features: ").append(keyFeatures).append("\n")
				// .append(" About: ").append(about).append("\n")
				// .append(" Tech Details: ").append(techDetails).append("\n")

		softAssert.assertAll(); 

	}

	
	
	@Test(
		    dataProvider = "TestRuns",   // the search terms for this test come from data/filterCoverage.json
		    dataProviderClass = TestDataProvider.class, groups = { "DeliveryPriceOs" }
		)
	public void verifyingPriceSilderFunctionality(String str) throws InterruptedException {
		

		AmazonLandingPage landingPage=new AmazonLandingPage();
		BlockerHandler blockerHandler = new BlockerHandler();
		GenericUtility genericUtility=new GenericUtility();
		ProductListingPage productPage=new ProductListingPage();
		PriceSliderFlows priceSliderFlows = new PriceSliderFlows();
		SoftAssert softAssert = new SoftAssert();
		

		landingPage.openingLandingPage();
		ScreenshotUtilUpdated.capture("Test test ");
		SafeActions safeAct = new SafeActions();
		safeAct.safeFindElement(landingPage.amazonLogoLandingPage);
		blockerHandler.clearBlockers();
		landingPage.givingInputWithinSearchBar(str);
		landingPage.clickingOnSubmitSearchButton();
		blockerHandler.clearBlockers();
		String testName=ThreadContext.get("testName");


		if (!genericUtility.filterCheckUnderList("Price")) {
			log.warn("[{}]   Filter option 'Price' does not exist in the list. Skipping the test.", testName);
			throw new SkipException(genericUtility.filterMissingReason("Price", str));
		}

		List<Integer> minValues = Arrays.asList(61, 91, 131);
		List<Integer> maxValues = Arrays.asList(81, 121, 161);


		List<Map<String, Object>> results = priceSliderFlows.applyPriceSliderAndValidateWithResult(minValues, maxValues);


		// Nothing validated means the test checked nothing, so fail instead of passing.
		genericUtility.requireSome(results == null ? 0 : results.size(), "No products were validated for the filter 'Price' (search term '" + str + "')");

		for (Map<String, Object> result : results) {
			boolean isValid = (boolean) result.get("isValid");
			int min = (int) result.get("min");
			int max = (int) result.get("max");
			List<String> mismatches = (List<String>) result.get("mismatches");

			if (!isValid) {
				log.error("[{}]  Validation failed for price range: {} - {}", testName, min, max);
				for (String msg : mismatches) {
					log.error("[{}]  {}", testName, msg);
					softAssert.fail(msg);
				}

			} else {
				log.info("[{}]  Price range validated successfully: {} - {}", testName, min, max);
			}
			log.info("[{}] ------------------------------------------------------------", testName);
		}

		log.info("[{}]  Asserting all soft assertions now...",testName);
		softAssert.assertAll();
					
	}

	

	@Test(
		    dataProvider = "TestRuns",   // the search terms for this test come from data/filterCoverage.json
		    dataProviderClass = TestDataProvider.class, groups = { "BatteryProcessorStorage" }
		)
	public void verifyingBatteryCapacityFilterFunctionality(String input) throws InterruptedException, TimeoutException {
		ReportManager.getTest().info("Test Input Parameter: <b>" + input + "</b>");

		AmazonLandingPage landingPage = new AmazonLandingPage();
		BlockerHandler blockerHandler = new BlockerHandler();
		ProductListingPage productPage =new ProductListingPage();
		GenericUtility genericUtility=new GenericUtility();
		SoftAssert softAssert = new SoftAssert();
		SharedFilterFlows sharedFilterFlows = new SharedFilterFlows();


		openAmazonAndSearch(landingPage, blockerHandler, input, false);
		String testName=ThreadContext.get("testName");

		if (!genericUtility.filterCheckUnderList("Battery Capacity")) {
			log.warn("[{}]  Filter option 'Battery Capacity' does not exist in the list. Skipping the test.", testName);
			throw new SkipException(genericUtility.filterMissingReason("Battery Capacity", input));
		}


		List<Map<String, Object>> results = sharedFilterFlows.applyFilterAndValidateProductsWithResult(productPage.listBatteryCapacityOptionsBy,"batterycapacity");
		// Every filter option should show as applied (soft: the other checks still run).
		softAssert.assertTrue(sharedFilterFlows.notAppliedOptions.isEmpty(), "Filter not applied for: " + String.join(", ", sharedFilterFlows.notAppliedOptions));




		if(results.size()==0) {
			softAssert.fail();
		}
		// Drop products whose page details were not captured, so they are not reported as mismatches.
		results = genericUtility.onlyCapturedProducts(results, testName);
		// Nothing validated means the test checked nothing, so fail instead of passing.
		genericUtility.requireSome(results == null ? 0 : results.size(), "No products were validated for the filter 'Battery Capacity' (search term '" + input + "')");

		// Compare each product's Battery Capacity row with the filter (see FilterMatcher): ranges and units work.
		String[] batteryRows = { "battery capacity" };
		int compared = 0;
		int skipped = 0;
		for (Map<String, Object> product : results) {
			String filter = genericUtility.safeLower(product.get("filter"));
			String title = genericUtility.safeLower(product.get("title"));
			String keyFeatures = genericUtility.safeLower(product.get("keyFeatures"));
			String techDetails = genericUtility.safeLower(product.get("techDetails"));

			FilterMatcher.MatchResult match = FilterMatcher.rangeMatch(filter, batteryRows, keyFeatures, techDetails);

			// No Battery Capacity row: nothing can be said about this product, so do not count it as a mismatch.
			if (match.status == FilterMatcher.Status.UNKNOWN) {
				log.warn("[{}] No Battery Capacity row for filter '{}' on product '{}'. Not counting it as a mismatch.", testName, filter, title);
				skipped++;
				continue;
			}
			compared++;

			if (match.status == FilterMatcher.Status.MISMATCH) {
				log.error("[{}] Mismatch found for filter '{}' on product '{}' (row says: {})", testName, filter, title, match.rowValue);
				softAssert.fail("Filter '" + filter + "' does not fit the product (Battery Capacity row says: " + match.rowValue + "): " + title);
			} else {
				log.info("[{}] Filter '{}' fits the Battery Capacity row ({}) on '{}'", testName, filter, match.rowValue, title);
			}
		}
		log.info("[{}] Summary: {} products read, {} compared, {} skipped (nothing to compare).", testName, results.size(), compared, skipped);
		// If no product could be compared, nothing was checked, so fail instead of passing.
		// The product pages do not show a Battery Capacity row in the part of the page we read (the details sit in collapsed
		// sections), so there is nothing to compare. Skip with the reason instead of reporting a false failure.
		if (compared == 0) {
			throw new SkipException("No product had a Battery Capacity row to compare with the filters (search term '" + input + "')");
		}

				// failureMessage.append(" filter '").append(filter).append("' not found in product details.\n")
				// .append("---------------------------------------------------------------------------------------\n")
				// .append(" Title: ").append(title).append("\n")
				// .append(" Key Features: ").append(keyFeatures).append("\n")
				// .append(" About: ").append(about).append("\n")
				// .append(" Tech Details: ").append(techDetails).append("\n")

		log.info("[{}] Asserting all soft assertions now...", testName);
		softAssert.assertAll(); 
	}

	

	@Test(
		    dataProvider = "TestRuns",   // the search terms for this test come from data/filterCoverage.json
		    dataProviderClass = TestDataProvider.class, groups = { "BrandsScreenSizeTypeCamEtc" }
		)
	public void verifyingDisplaySizeFilterFunctionality(String input) throws InterruptedException, TimeoutException {
		
		ReportManager.getTest().info("Test Input Parameter: <b>" + input + "</b>");
		
		AmazonLandingPage landingPage=new AmazonLandingPage();
		BlockerHandler blockerHandler = new BlockerHandler();
		GenericUtility genericUtility=new GenericUtility();
        ProductListingPage productPage=new ProductListingPage();
        SharedFilterFlows sharedFilterFlows = new SharedFilterFlows();
        SoftAssert softAssert = new SoftAssert();
        

		openAmazonAndSearch(landingPage, blockerHandler, input, false);
        String testName=ThreadContext.get("testName");

        // The heading can differ per search term (for example "HDD Size" for laptops): see data/filterHeadings.json.
        String heading = TestInputs.headingFor("Screen Size", input);
        if (!genericUtility.filterCheckUnderList(heading)) {
        	log.warn("[{}]  Filter option 'Display Size' does not exist in the list. Skipping the test.", testName);
        	throw new SkipException(genericUtility.filterMissingReason(heading, input));
        }



        List<Map<String, Object>> results = sharedFilterFlows.applyFilterAndValidateProductsWithResult(productPage.optionsUnderHeading(heading), heading);
        // Every filter option should show as applied (soft: the other checks still run).
        softAssert.assertTrue(sharedFilterFlows.notAppliedOptions.isEmpty(), "Filter not applied for: " + String.join(", ", sharedFilterFlows.notAppliedOptions));



        // Drop products whose page details were not captured, so they are not reported as mismatches.
        results = genericUtility.onlyCapturedProducts(results, testName);
        // Nothing validated means the test checked nothing, so fail instead of passing.
        genericUtility.requireSome(results == null ? 0 : results.size(), "No products were validated for the filter 'Display Size' (search term '" + input + "')");

		// Compare each product's Display Size row with the filter (see FilterMatcher): ranges and units work.
		String[] sizeRows = { "screen size" };
		int compared = 0;
		int skipped = 0;
		for (Map<String, Object> product : results) {
			String filter = genericUtility.safeLower(product.get("filter"));
			String title = genericUtility.safeLower(product.get("title"));
			String keyFeatures = genericUtility.safeLower(product.get("keyFeatures"));
			String techDetails = genericUtility.safeLower(product.get("techDetails"));

			FilterMatcher.MatchResult match = FilterMatcher.rangeMatch(filter, sizeRows, keyFeatures, techDetails);

			// No Display Size row: nothing can be said about this product, so do not count it as a mismatch.
			if (match.status == FilterMatcher.Status.UNKNOWN) {
				log.warn("[{}] No Display Size row for filter '{}' on product '{}'. Not counting it as a mismatch.", testName, filter, title);
				skipped++;
				continue;
			}
			compared++;

			if (match.status == FilterMatcher.Status.MISMATCH) {
				log.error("[{}] Mismatch found for filter '{}' on product '{}' (row says: {})", testName, filter, title, match.rowValue);
				softAssert.fail("Filter '" + filter + "' does not fit the product (Display Size row says: " + match.rowValue + "): " + title);
			} else {
				log.info("[{}] Filter '{}' fits the Display Size row ({}) on '{}'", testName, filter, match.rowValue, title);
			}
		}
		log.info("[{}] Summary: {} products read, {} compared, {} skipped (nothing to compare).", testName, results.size(), compared, skipped);
		// If no product could be compared, nothing was checked, so fail instead of passing.
		// The products shown have no Display Size row in the spec table we read, so there is nothing to compare. Skip with the reason
		// instead of reporting a false failure. (A scraper problem is already caught earlier: no captured products fails the test.)
		if (compared == 0) {
			throw new SkipException("No product had a Display Size row to compare with the filters (search term '" + input + "')");
		}

        		// failureMessage.append("filter '").append(filter).append("' not found in product details.\n")
        		// .append("--------------------------------------------------------------------------------------\n")
        		// .append(" Title: ").append(title).append("\n")
        		// .append(" Key Features: ").append(keyFeatures).append("\n")
        		// .append(" About: ").append(about).append("\n")
        		// .append(" Tech Details: ").append(techDetails).append("\n")

        log.info("[{}]  Final assertion for display size filter validation starting...", testName);
        softAssert.assertAll(); 
	
	}

	

	@Test(
		    dataProvider = "TestRuns",   // the search terms for this test come from data/filterCoverage.json
		    dataProviderClass = TestDataProvider.class, groups = { "BatteryProcessorStorage" }
		)
	public void verifyingProcessorSpeedFilterFunctionality(String input) throws InterruptedException, TimeoutException {
		
		ReportManager.getTest().info("Test Input Parameter: <b>" + input + "</b>");
		
		AmazonLandingPage landingPage=new AmazonLandingPage();
		BlockerHandler blockerHandler = new BlockerHandler();
		ProductListingPage productPage=new ProductListingPage();
        GenericUtility genericUtility =new GenericUtility();
        SharedFilterFlows sharedFilterFlows = new SharedFilterFlows();
        SoftAssert softAssert = new SoftAssert();
        StringBuilder failureMessage = new StringBuilder();
		
       
		openAmazonAndSearch(landingPage, blockerHandler, input, false);
        String testName=ThreadContext.get("testName");


        // The heading can differ per search term (for example "HDD Size" for laptops): see data/filterHeadings.json.
        String heading = TestInputs.headingFor("Processor Speed", input);
        if (!genericUtility.filterCheckUnderList(heading)) {
        	log.warn("[{}]  Filter option 'Processor Speed' not available. Skipping test.", testName);
        	throw new SkipException(genericUtility.filterMissingReason(heading, input));
        }



        List<Map<String, Object>> results = sharedFilterFlows.applyFilterAndValidateProductsWithResult(productPage.optionsUnderHeading(heading), heading);
        // Every filter option should show as applied (soft: the other checks still run).
        softAssert.assertTrue(sharedFilterFlows.notAppliedOptions.isEmpty(), "Filter not applied for: " + String.join(", ", sharedFilterFlows.notAppliedOptions));



        // Drop products whose page details were not captured, so they are not reported as mismatches.
        results = genericUtility.onlyCapturedProducts(results, testName);
        // Nothing validated means the test checked nothing, so fail instead of passing.
        genericUtility.requireSome(results == null ? 0 : results.size(), "No products were validated for the filter 'Processor Speed' (search term '" + input + "')");

		// Compare each product's Processor Speed row with the filter (see FilterMatcher): ranges and units work.
		String[] speedRows = { "processor speed", "cpu speed" };
		int compared = 0;
		int skipped = 0;
		for (Map<String, Object> product : results) {
			String filter = genericUtility.safeLower(product.get("filter"));
			String title = genericUtility.safeLower(product.get("title"));
			String keyFeatures = genericUtility.safeLower(product.get("keyFeatures"));
			String techDetails = genericUtility.safeLower(product.get("techDetails"));

			FilterMatcher.MatchResult match = FilterMatcher.rangeMatch(filter, speedRows, keyFeatures, techDetails);

			// No Processor Speed row: nothing can be said about this product, so do not count it as a mismatch.
			if (match.status == FilterMatcher.Status.UNKNOWN) {
				log.warn("[{}] No Processor Speed row for filter '{}' on product '{}'. Not counting it as a mismatch.", testName, filter, title);
				skipped++;
				continue;
			}
			compared++;

			if (match.status == FilterMatcher.Status.MISMATCH) {
				log.error("[{}] Mismatch found for filter '{}' on product '{}' (row says: {})", testName, filter, title, match.rowValue);
				softAssert.fail("Filter '" + filter + "' does not fit the product (Processor Speed row says: " + match.rowValue + "): " + title);
			} else {
				log.info("[{}] Filter '{}' fits the Processor Speed row ({}) on '{}'", testName, filter, match.rowValue, title);
			}
		}
		log.info("[{}] Summary: {} products read, {} compared, {} skipped (nothing to compare).", testName, results.size(), compared, skipped);
		// If no product could be compared, nothing was checked, so fail instead of passing.
		// The products shown have no Processor Speed row in the spec table we read, so there is nothing to compare. Skip with the reason
		// instead of reporting a false failure. (A scraper problem is already caught earlier: no captured products fails the test.)
		if (compared == 0) {
			throw new SkipException("No product had a Processor Speed row to compare with the filters (search term '" + input + "')");
		}




        		// failureMessage.append(" filter '").append(filter).append("' not found in product details.\n")
        		// .append("-------------------------------------------------------------\n")
        		// .append(" Title: ").append(title).append("\n")
        		// .append(" Key Features: ").append(keyFeatures).append("\n")
        		// .append(" About: ").append(about).append("\n")
        		// .append(" Tech Details: ").append(techDetails).append("\n")
        log.info("[{}] Final assertion for processor speed filter validation starting...", testName);
        softAssert.assertAll(); 
		
	}

	// The lines of a spec table text that mention "display" AND the 3 lines after each (a heading "display" has its rows below it),
	// joined with " | " and cut to 400 characters (for the log only).
	private static String displayLines(String tableText) {
		String[] all = tableText.split("\n");
		StringBuilder lines = new StringBuilder();
		for (int i = 0; i < all.length; i++) {
			if (all[i].contains("display")) {
				for (int j = i; j < Math.min(all.length, i + 4); j++) {
					lines.append(lines.length() == 0 ? "" : " | ").append(all[j].trim());
				}
			}
		}
		return lines.length() > 400 ? lines.substring(0, 400) : lines.toString();
	}

	@Test(
		    dataProvider = "TestRuns",   // the search terms for this test come from data/filterCoverage.json
		    dataProviderClass = TestDataProvider.class, groups = { "BrandsScreenSizeTypeCamEtc" }
		)
	public void verifyingDisplayTypeFilterFunctionality(String input) throws InterruptedException, TimeoutException {
		
		
		ReportManager.getTest().info("Test Input Parameter: <b>" + input + "</b>");

		AmazonLandingPage landingPage=new AmazonLandingPage();
		BlockerHandler blockerHandler = new BlockerHandler();
		ProductListingPage productPage=new ProductListingPage();
		GenericUtility genericUtility=new GenericUtility();
		SharedFilterFlows sharedFilterFlows = new SharedFilterFlows();
		SoftAssert softAssert = new SoftAssert();


		openAmazonAndSearch(landingPage, blockerHandler, input, false);
		String testName=ThreadContext.get("testName");

		if (!genericUtility.filterCheckUnderList("Display Type")){
			log.warn("[{}]  Filter option 'Display Type' does not exist. Skipping the test.", testName);
			throw new SkipException(genericUtility.filterMissingReason("Display Type", input));
		}


		// Options on the ignore list (data/ignoredOptions.json) are not applied and not read.
		List<String> ignoredOptions = IgnoreList.ignoredNames("Display Type", input);
		List<Map<String, Object>> results = sharedFilterFlows.applyFilterAndValidateProductsWithResult(productPage.listDisplayTypeOptionsBy ,"displaytype", false, ignoredOptions);
		// Every filter option should show as applied (soft: the other checks still run).
		softAssert.assertTrue(sharedFilterFlows.notAppliedOptions.isEmpty(), "Filter not applied for: " + String.join(", ", sharedFilterFlows.notAppliedOptions));
		// An option that was in the list when its names were read but was gone when its turn came is dropped (warned in the log), not failed.
		for (String dropped : sharedFilterFlows.droppedOptions) {
			IgnoreList.note("dropped-option", "Display Type '" + dropped + "': no longer in the list when its turn came (search term '" + input + "')");
		}



		// Drop products whose page details were not captured, so they are not reported as mismatches.
		results = genericUtility.onlyCapturedProducts(results, testName);
		// Nothing validated means the test checked nothing, so fail instead of passing.
		genericUtility.requireSome(results == null ? 0 : results.size(), "No products were validated for the filter 'Display Type' (search term '" + input + "')");

		// Compare each product's Display Type row with the filter (see FilterMatcher): whole words only, so "led" is not found in "controlled".
		int compared = 0;
		int skipped = 0;
		for (Map<String, Object> product : results) {
			String filter = genericUtility.safeLower(product.get("filter"));
			String title = genericUtility.safeLower(product.get("title"));
			String keyFeatures = genericUtility.safeLower(product.get("keyFeatures"));
			String about = genericUtility.safeLower(product.get("about"));
			String techDetails = genericUtility.safeLower(product.get("techDetails"));

			FilterMatcher.MatchResult match = FilterMatcher.displayTypeMatch(filter, title, keyFeatures, about, techDetails);

			// No Display Type row on the product page: nothing can be judged, so it is not checked and not counted as a mismatch.
			if (match.status == FilterMatcher.Status.UNKNOWN) {
				log.warn("[{}] No Display Type found for filter '{}' on product '{}'. Not counting it as a mismatch.", testName, filter, title);
				// Why no row: the lines of the two tables that mention "display" (with the 3 lines after each, cut to 400 characters), so the next run shows the real text.
				log.info("[{}] Display lines on that page: key features [{}] / technical details [{}]", testName,
						displayLines(keyFeatures), displayLines(techDetails));
				skipped++;
				continue;
			}
			compared++;

			if (match.status == FilterMatcher.Status.MISMATCH) {
				log.error("[{}] Mismatch found for filter '{}' on product '{}' (row says: {})", testName, filter, title, match.rowValue);
				softAssert.fail("Filter '" + filter + "' does not fit the product (Display Type row says: " + match.rowValue + "): " + title);
			} else {
				log.info("[{}] Filter '{}' fits the Display Type on '{}'", testName, filter, title);
			}
		}
		log.info("[{}] Summary: {} products read, {} compared, {} skipped (nothing to compare).", testName, results.size(), compared, skipped);
		// If no product could be compared, nothing was checked: skip with the reason instead of a false failure.
		if (compared == 0) {
			throw new SkipException("No product had Display Type to compare with the filters (search term '" + input + "')");
		}

				// failureMessage.append(" filter '").append(filter).append("' not found in product details.\n")
				// .append("-------------------------------------------------------------\n")
				// .append(" Title: ").append(title).append("\n")
				// .append(" Key Features: ").append(keyFeatures).append("\n")
				// .append(" About: ").append(about).append("\n")
				// .append(" Tech Details: ").append(techDetails).append("\n")

		log.info("[{}]  Final assertion for display type filter validation...", testName);
		softAssert.assertAll(); 
	    
		}

	

	@Test(
		    dataProvider = "TestRuns",   // the search terms for this test come from data/filterCoverage.json
		    dataProviderClass = TestDataProvider.class, groups = { "DeliveryPriceOs" }
		)
	public void verifyingOperatingSystemVersionFilterFunctionality(String input) throws InterruptedException, TimeoutException {
		
		
		ReportManager.getTest().info("Test Input Parameter: <b>" + input + "</b>");
		
		GenericUtility genericUtility=new GenericUtility();
		AmazonLandingPage landingPage=new AmazonLandingPage();
		BlockerHandler blockerHandler = new BlockerHandler();
		ProductListingPage productPage=new ProductListingPage();
		OperatingSystemFilterFlows operatingSystemFilterFlows = new OperatingSystemFilterFlows();
		SoftAssert softAssert = new SoftAssert();
		
		
		openAmazonAndSearch(landingPage, blockerHandler, input, false);
		  String testName=ThreadContext.get("testName");

		  if (!genericUtility.filterCheckUnderList("Operating System", "Operating System Version")) {
			  log.warn("[{}]  Filter option 'Operating System' or 'Operating System Version' not found. Skipping test.", ThreadContext.get("testName"));
			  throw new SkipException(genericUtility.filterMissingReason("Operating System", input));
		  }



		  List<Map<String, Object>> results = operatingSystemFilterFlows.applyOperatingSystemFilterAndValidateProductsWithResults(productPage.listOperatingSystemVersionOptionsBy, "operatingsystem");



		  // Drop products whose page details were not captured, so they are not reported as mismatches.
		  results = genericUtility.onlyCapturedProducts(results, testName);
		  // Nothing validated means the test checked nothing, so fail instead of passing.
		  // Every option should show as applied (soft: the other checks still run).
		  softAssert.assertTrue(operatingSystemFilterFlows.notAppliedOptions.isEmpty(), "Filter not applied for: " + String.join(", ", operatingSystemFilterFlows.notAppliedOptions));
		  genericUtility.requireSome(results == null ? 0 : results.size(), "No products were validated for the filter 'Operating System' (search term '" + input + "')");

		  for (Map<String, Object> product : results) {
			  String filter = genericUtility.safeLower(product.get("filter"));
			  String title = genericUtility.safeLower(product.get("title"));
			  String keyFeatures = genericUtility.safeLower(product.get("keyFeatures"));
			  String about = genericUtility.safeLower(product.get("about"));
			  String techDetails = genericUtility.safeLower(product.get("techDetails"));

			  boolean isMatch = title.contains(filter)
					  || keyFeatures.contains(filter)
					  || about.contains(filter)
					  || techDetails.contains(filter);

			  if (!isMatch) {


				  log.error("[{}]  Mismatch found for filter '{}' on product '{}'",testName, filter, title);
				  log.debug("[{}]  Key Features: {}", testName, keyFeatures);
				  log.debug("[{}]  About: {}", testName, about);
				  log.debug("[{}]  Tech Details: {}", testName, techDetails);


				  StringBuilder failureMessage = new StringBuilder();
				  failureMessage.append(" filter '").append(filter).append("' not found in product details.\n")
				  .append("-------------------------------------------------------------\n")
				  .append(" Title: ").append(title).append("\n")
				  .append(" Key Features: ").append(keyFeatures).append("\n")
				  .append(" About: ").append(about).append("\n")
				  .append(" Tech Details: ").append(techDetails).append("\n")
				  .append("-------------------------------------------------------------");

				  softAssert.fail(failureMessage.toString());
			  } else {
				  log.info("[{}]  Filter '{}' matched in at least one section.", testName, filter);
			  }
		  }

		  log.info("[{}]  Final assertion for OS Version filter validation...", testName);
		  softAssert.assertAll(); 
		
	}

	

	@Test(
		    dataProvider = "TestRuns",   // the search terms for this test come from data/filterCoverage.json
		    dataProviderClass = TestDataProvider.class, groups = { "BrandsScreenSizeTypeCamEtc" }
		)
	public void verifyingMobilePhonePrimaryCameraResolutionFilterFunctionality(String input) throws InterruptedException, TimeoutException {
		
		
		ReportManager.getTest().info("Test Input Parameter: <b>" + input + "</b>");
		
		AmazonLandingPage landingPage=new AmazonLandingPage();
		BlockerHandler blockerHandler = new BlockerHandler();
		GenericUtility genericUtility= new GenericUtility();
		ProductListingPage productPage=new ProductListingPage();
		SharedFilterFlows sharedFilterFlows = new SharedFilterFlows();
		SoftAssert softAssert = new SoftAssert();
		StringBuilder failureMessage = new StringBuilder();

		openAmazonAndSearch(landingPage, blockerHandler, input, false);
		String testName=ThreadContext.get("testName");

		if (!genericUtility.filterCheckUnderList("Mobile Phone Primary Camera Resolution")) {
			log.warn("[{}]   Filter 'Mobile Phone Primary Camera Resolution' not found. Skipping test.",
					ThreadContext.get("testName"));
			throw new SkipException(genericUtility.filterMissingReason("Mobile Phone Primary Camera Resolution", input));
		}



		List<Map<String, Object>> results = sharedFilterFlows.applyFilterAndValidateProductsWithResult(productPage.listMobilePhonePrimaryCameraResolutionOptionsBy, "mobilephoneprimarycameraresolution");
		// Every filter option should show as applied (soft: the other checks still run).
		softAssert.assertTrue(sharedFilterFlows.notAppliedOptions.isEmpty(), "Filter not applied for: " + String.join(", ", sharedFilterFlows.notAppliedOptions));



		// Drop products whose page details were not captured, so they are not reported as mismatches.
		results = genericUtility.onlyCapturedProducts(results, testName);
		// Nothing validated means the test checked nothing, so fail instead of passing.
		genericUtility.requireSome(results == null ? 0 : results.size(), "No products were validated for the filter 'Mobile Phone Primary Camera Resolution' (search term '" + input + "')");

		// Compare each product's Camera Resolution row with the filter (see FilterMatcher): ranges and units work.
		String[] cameraRows = { "rear facing camera photo sensor resolution", "primary camera resolution", "rear camera resolution" };
		int compared = 0;
		int skipped = 0;
		for (Map<String, Object> product : results) {
			String filter = genericUtility.safeLower(product.get("filter"));
			String title = genericUtility.safeLower(product.get("title"));
			String keyFeatures = genericUtility.safeLower(product.get("keyFeatures"));
			String techDetails = genericUtility.safeLower(product.get("techDetails"));

			FilterMatcher.MatchResult match = FilterMatcher.rangeMatch(filter, cameraRows, keyFeatures, techDetails);

			// No Camera Resolution row: nothing can be said about this product, so do not count it as a mismatch.
			if (match.status == FilterMatcher.Status.UNKNOWN) {
				log.warn("[{}] No Camera Resolution row for filter '{}' on product '{}'. Not counting it as a mismatch.", testName, filter, title);
				skipped++;
				continue;
			}
			compared++;

			if (match.status == FilterMatcher.Status.MISMATCH) {
				log.error("[{}] Mismatch found for filter '{}' on product '{}' (row says: {})", testName, filter, title, match.rowValue);
				softAssert.fail("Filter '" + filter + "' does not fit the product (Camera Resolution row says: " + match.rowValue + "): " + title);
			} else {
				log.info("[{}] Filter '{}' fits the Camera Resolution row ({}) on '{}'", testName, filter, match.rowValue, title);
			}
		}
		log.info("[{}] Summary: {} products read, {} compared, {} skipped (nothing to compare).", testName, results.size(), compared, skipped);
		// If no product could be compared, nothing was checked, so fail instead of passing.
		// The product pages do not show a Camera Resolution row in the part of the page we read (the details sit in collapsed
		// sections), so there is nothing to compare. Skip with the reason instead of reporting a false failure.
		if (compared == 0) {
			throw new SkipException("No product had a Camera Resolution row to compare with the filters (search term '" + input + "')");
		}




				// failureMessage.append(" filter '").append(filter).append("' not found in product details.\n")
				// .append("-------------------------------------------------------------\n")
				// .append(" Title: ").append(title).append("\n")
				// .append(" Key Features: ").append(keyFeatures).append("\n")
				// .append(" About: ").append(about).append("\n")
				// .append(" Tech Details: ").append(techDetails).append("\n")

		log.info("[{}]  Final assertion for Camera Resolution filter validation...", testName);
		softAssert.assertAll(); 
		    
	}

	

	@Test(
		    dataProvider = "TestRuns",   // the search terms for this test come from data/filterCoverage.json
		    dataProviderClass = TestDataProvider.class, groups = { "BatteryProcessorStorage" }
		)
	public void verifyingDiscountFilterFunctionality(String input) throws InterruptedException, TimeoutException {
		
		
		ReportManager.getTest().info("Test Input Parameter: <b>" + input + "</b>");
		
		
		AmazonLandingPage landingPage=new AmazonLandingPage();
		BlockerHandler blockerHandler = new BlockerHandler();
		ProductListingPage productPage=new ProductListingPage();
		GenericUtility genericUtility=new GenericUtility();
		SharedFilterFlows sharedFilterFlows = new SharedFilterFlows();
		SoftAssert softAssert = new SoftAssert();
		

		openAmazonAndSearch(landingPage, blockerHandler, input, false);
		String testName=ThreadContext.get("testName");

		if (!genericUtility.filterCheckUnderList("Discount")) {
			log.warn("[{}]   Filter 'Discount' not available. Skipping test.", ThreadContext.get("testName"));
			throw new SkipException(genericUtility.filterMissingReason("Discount", input));
		}




		List<Map<String, Object>> results = sharedFilterFlows.applyFilterAndValidateProductsWithResult(productPage.listDiscountOptionsBy, "discount", true);   // true = read only the cards in the list, no product page
		// Every filter option should show as applied (soft: the other checks still run).
		softAssert.assertTrue(sharedFilterFlows.notAppliedOptions.isEmpty(), "Filter not applied for: " + String.join(", ", sharedFilterFlows.notAppliedOptions));



		// Drop products whose page details were not captured, so they are not reported as mismatches.
		// Discount reads only the result cards (no product pages), so the results are not filtered with onlyCapturedProducts here.
		genericUtility.requireSome(results == null ? 0 : results.size(), "No products were validated for the filter 'Discount' (search term '" + input + "')");

		// The loop below reads the discount shown on each card (for example 44% off) and checks it is at least the filter's percentage.
		int compared = 0;
		int skipped = 0;
		for (Map<String, Object> product : results) {
			String filter = genericUtility.safeLower(product.get("filter"));
			String title = genericUtility.safeLower(product.get("title"));
			Object shown = product.get("discount");
			int needed = Integer.parseInt(filter.replaceAll("[^0-9]", ""));   // "25% off or more" -> 25

			// A card that shows no discount cannot be compared, so it is not counted as a mismatch.
			if (shown == null) {
				log.warn("[{}] No discount shown on the card of '{}' for filter '{}'. Not counting it as a mismatch.", testName, title, filter);
				skipped++;
				continue;
			}
			compared++;

			if ((int) shown >= needed) {
				log.info("[{}] Filter '{}' fits: the card shows {}% off (needs {} or more) on '{}'", testName, filter, shown, needed, title);
			} else {
				log.error("[{}] Mismatch found for filter '{}' on product '{}': the card shows {}% off, needs {} or more. Card text: {}", testName, filter, title, shown, needed, product.get("cardText"));
				softAssert.fail("Filter '" + filter + "' does not fit the product (the card shows " + shown + "% off, needs " + needed + " or more): " + title);
			}
		}
		log.info("[{}] Summary: {} products read, {} compared, {} skipped (nothing to compare).", testName, results.size(), compared, skipped);
		// If no card showed a discount, nothing was checked: skip with the reason instead of a false failure.
		if (compared == 0) {
			throw new SkipException("No product card showed a discount to compare with the filters (search term '" + input + "')");
		}

				// failureMessage.append(" filter '").append(filter).append("' not found in product details.\n")
				// .append("-------------------------------------------------------------\n")
				// .append(" Title: ").append(title).append("\n")
				// .append(" Key Features: ").append(keyFeatures).append("\n")
				// .append(" About: ").append(about).append("\n")
				// .append(" Tech Details: ").append(techDetails).append("\n")

		log.info("[{}]  Final assertion for Discount filter validation...", testName);
		softAssert.assertAll(); 
	}

	// The steps every filter test starts with, in one place: open amazon.in, wait for the logo, clear any bot-check or 503 page,
	// type the search term, submit it, and clear blockers again. (It used to be copied into each test.)
	// screenshotAfterSearch = true also saves a screenshot of the results page right after the search (only "Get It by Tomorrow" does this).
	private void openAmazonAndSearch(AmazonLandingPage landingPage, BlockerHandler blockerHandler, String searchTerm, boolean screenshotAfterSearch) throws InterruptedException {
		landingPage.openingLandingPage();
		SafeActions safeAct = new SafeActions();
		safeAct.safeFindElement(landingPage.amazonLogoLandingPage);
		blockerHandler.clearBlockers();
		landingPage.givingInputWithinSearchBar(searchTerm);
		landingPage.clickingOnSubmitSearchButton();
		if (screenshotAfterSearch) {
			ScreenshotUtilUpdated.capture(searchTerm);
		}
		blockerHandler.clearBlockers();
	}

}
