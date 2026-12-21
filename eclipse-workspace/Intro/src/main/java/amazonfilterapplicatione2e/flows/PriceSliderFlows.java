package main.java.amazonfilterapplicatione2e.flows;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.openqa.selenium.WebElement;

import main.java.amazonfilterapplicatione2e.base.BasePage;
import main.java.amazonfilterapplicatione2e.logger.LoggerUtility;
import main.java.amazonfilterapplicatione2e.pages.ProductListingPage;
import main.java.amazonfilterapplicatione2e.safeActions.SafeActions;
import main.java.amazonfilterapplicatione2e.utilities.GenericUtility;
import main.java.amazonfilterapplicatione2e.utilities.ScreenshotUtilUpdated;

// Flow for the price filter (the price range inputs). For each min/max pair it applies the range, reads the prices of the cards and returns them
// together with the applied range, so the test can check that every price is inside the range. Both lists must have the same size.
public class PriceSliderFlows extends BasePage{

	
	private  final Logger log = LoggerUtility.getLogger(PriceSliderFlows.class);
	
	
	public List<Map<String, Object>> applyPriceSliderAndValidateWithResult(List<Integer> minValues, List<Integer> maxValues) throws InterruptedException {

		log.info("[{}] Within applyPriceSliderAndValidateWithResult method", ThreadContext.get("testName"));

		if (minValues.size() != maxValues.size()) {
			log.info("[{}] Checking if the Min value and Max value list size are same", ThreadContext.get("testName"));
			throw new IllegalArgumentException("minValues and maxValues must be of same size");
		}


		ProductListingPage productPage = new ProductListingPage();
		GenericUtility genericUtility=new GenericUtility();
		SafeActions safeAct = new SafeActions();
		
		
		List<Map<String, Object>> results = new ArrayList<>();

		// Scroll to make slider visible
		genericUtility.smoothScrollToElement(productPage.priceMinSliderButton);


		for (int i = 0; i < minValues.size(); i++) {
			int min = minValues.get(i);
			int max = maxValues.get(i);
		

				// Capture the URL before applying, so we can detect the round-trip below. Amazon's
				// slider snaps to its own price brackets rather than the exact value we set via JS,
				// so we can't reliably wait for an exact "low-price=61" match - we only know the URL
				// will change once the (possibly snapped) filter is actually applied.
				String urlBeforeApply = driver.getCurrentUrl();

				// Apply slider
				genericUtility.setSliderValue(safeAct.requireElement(productPage.priceMinSliderButton), min);
				genericUtility.setSliderValue(safeAct.requireElement(productPage.priceMaxSliderButton), max);

				// Wait for the URL to actually change and carry a price filter - this is what
				// distinguishes "this iteration's filter applied" from stale state left over from
				// the previous iteration (unlike waiting on resetPriceRangeProductPage, which stays
				// visible across iterations and so never really waits after the first one). The
				// exact applied values are read back from the labels below, not assumed here.
				wait.until(d -> !d.getCurrentUrl().equals(urlBeforeApply)
						&& d.getCurrentUrl().contains("low-price")
						&& d.getCurrentUrl().contains("high-price"));

				String maxPriceApplied = safeAct.requireElement(productPage.maxPriceFilterApplied).getText();
				String minPriceApplied = safeAct.requireElement(productPage.minPriceFilterApplied).getText();

				// Now safely fetch new prices
				// One price per result card (the first one in the card). Only real result cards are read: carousels
				// on the page are not filtered by price and gave false "out of range" mismatches.
				List<String> prices = new ArrayList<>();
				List<WebElement> resultCards = safeAct.safeFindElements(productPage.searchResultCardsBy);
				if (resultCards == null) {
					log.warn("[{}] No result cards found for min={} max={}", ThreadContext.get("testName"), min, max);
					resultCards = new ArrayList<>();
				}
				for (WebElement resultCard : resultCards) {
					List<WebElement> cardPrices = resultCard.findElements(productPage.priceWholeInCardBy);
					if (cardPrices.isEmpty()) {
						continue;   // a card with no price (for example "currently unavailable") has nothing to compare
					}
					WebElement cardPrice = cardPrices.get(0);
					String text = cardPrice.getText();
					if (text.isBlank()) {
						text = cardPrice.getAttribute("textContent");   // getText is empty for a card that is not in view yet
					}
					prices.add(text == null ? "" : text);
				}


			
			for(int k=0;k<prices.size();k++) {
				log.info("[{}] Min Price Applied is  "+minPriceApplied+"   Product Price is "+prices.get(k)+"  Max Price Applied is "+maxPriceApplied, ThreadContext.get("testName"));
			}
			
			String appliedFilter="Max Price="+maxPriceApplied+"  "+"Min price="+minPriceApplied;

			List<String> mismatches = new ArrayList<>();
			boolean isValid = true;
			int pricesCompared = 0;

			String testName = ThreadContext.get("logFileName");
			genericUtility.smoothScrollToElement(productPage.priceMinSliderButton);
			ScreenshotUtilUpdated.capture(testName,appliedFilter);

			double maxPriceFilterAppliedVal = Double.parseDouble(GenericUtility.extractPriceOrFail(maxPriceApplied));
			double minPriceFilterAppliedVal = Double.parseDouble(GenericUtility.extractPriceOrFail(minPriceApplied));

			for (int j = 0; j < prices.size(); j++) {


				String productPrice = prices.get(j);
				double productPriceVal;
				try {
					productPriceVal = Double.parseDouble(GenericUtility.extractPriceOrFail(productPrice));
				} catch (IllegalArgumentException e) {
					log.warn("[{}] Skipping product at index {}: could not extract a price from '{}' - {}",
							ThreadContext.get("testName"), j, productPrice, e.getMessage());
					continue;
				}
				pricesCompared++;

				if (productPriceVal <= maxPriceFilterAppliedVal &&  productPriceVal>=minPriceFilterAppliedVal) {
					log.info("[{}] Price Check <= Max & >= Min  Product Price is ->"+productPriceVal, ThreadContext.get("testName"));
					log.info("[{}] Min Price Applied is  "+minPriceFilterAppliedVal+"   Product Price is "+prices.get(j)+"  Max Price Applied is "+maxPriceFilterAppliedVal, ThreadContext.get("testName"));

				} else {
					log.info("[{}] Product Price Not Under the Range of Min & Max", ThreadContext.get("testName"));
					log.info("[{}] Min Price Applied is  "+minPriceFilterAppliedVal+"   Product Price is "+prices.get(j)+"  Max Price Applied is "+maxPriceFilterAppliedVal, ThreadContext.get("testName"));

					String errorMessage =
						    "Price out of range: " +
						    "ProductIndex=" + j +
						    ", AppliedMin=" + minPriceFilterAppliedVal +
						    ", AppliedMax=" + maxPriceFilterAppliedVal +
						    ", ActualPrice=" + productPriceVal;
					mismatches.add(errorMessage);
					isValid = false;
				}
			}

			// A range where no card price could be read proves nothing: it is a failure, not a pass.
			if (pricesCompared == 0) {
				mismatches.add("No card price could be read for this range (" + prices.size() + " cards with a price element)");
				isValid = false;
			}
			log.info("[{}] Price range {} - {}: {} card price(s) compared", ThreadContext.get("testName"), min, max, pricesCompared);

			Map<String, Object> result = new HashMap<>();
			result.put("min", min);
			result.put("max", max);
			result.put("isValid", isValid);
			result.put("mismatches", mismatches);
			log.info("[{}] Adding the data 'min','max','isValid' ,'mismatches' to 'result' Map->"+max, ThreadContext.get("testName"));

			results.add(result);
			log.info("[{}] Adding the 'results'  Map to the master 'allResults' i.e is List of maps->"+max, ThreadContext.get("testName"));


		
		}
		log.info("[{}] Returning the data here in the end", ThreadContext.get("testName"));

		return results;
	}
		
}
