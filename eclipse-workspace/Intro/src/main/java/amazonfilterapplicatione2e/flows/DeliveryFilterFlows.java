package main.java.amazonfilterapplicatione2e.flows;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;


import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import main.java.amazonfilterapplicatione2e.base.BasePage;
import main.java.amazonfilterapplicatione2e.logger.LoggerUtility;
import main.java.amazonfilterapplicatione2e.pages.ProductListingPage;
import main.java.amazonfilterapplicatione2e.safeActions.SafeActions;
import main.java.amazonfilterapplicatione2e.utilities.CardChecks;
import main.java.amazonfilterapplicatione2e.utilities.CardChecks.Verdict;
import main.java.amazonfilterapplicatione2e.utilities.ScreenshotUtilUpdated;

// Flow for the delivery filters (Get It Today / by Tomorrow / in 2 Days, and Free Delivery). It clicks the option, confirms it shows as selected,
// then checks the delivery text of every result card against the days that option accepts. Returns [all valid?, message, number of cards].
public class DeliveryFilterFlows extends BasePage{

	private  final Logger log = LoggerUtility.getLogger(DeliveryFilterFlows.class);
	
	ProductListingPage productPage;
	SafeActions safeAct ;
	
	public DeliveryFilterFlows() {
		
		this.productPage = new ProductListingPage();
		this.safeAct = new SafeActions();
	}
	
	

	
	public List<Object> validateDeliveryFilterOptionsWithResult(By filterOptions) throws InterruptedException {
		log.info("[{}] Within validateDeliveryFilterOptionsWithResult method", ThreadContext.get("testName"));

		
		safeAct.safeClick(filterOptions);


		String testName = ThreadContext.get("baseTestName");

		// filterOption is derived from the calling test's method name (see the switch in
		// ProductListingPage.getDeliveryDayFilterByName) — renaming that test method breaks this.
		String filterOption=productPage.getDeliveryDayFilterByName(testName);
		ScreenshotUtilUpdated.capture(testName,filterOption);

		log.info("[" + ThreadContext.get("testName") + "] Clicked on " + filterOptions);

		// Make sure the option really shows as selected (Amazon makes a selected option bold).
		// If the click did not work, the cards below are unfiltered and checking them proves nothing.
		By selectedOption = productPage.getSelectedDeliveryOptionBy(filterOption);
		try {
			new WebDriverWait(driver, Duration.ofSeconds(10)).until(ExpectedConditions.presenceOfElementLocated(selectedOption));
		} catch (TimeoutException e) {
			log.error("[{}] '{}' is not shown as selected after clicking it", ThreadContext.get("testName"), filterOption);
			return Arrays.asList(false, "'" + filterOption + "' was not shown as selected after clicking it", -1);
		}



		// Reads the whole card instead of the scoped data-cy='delivery-recipe' locator in
		// ProductListingPage — not every card has that element due to Amazon's dynamic result
		// layout, so scoping to it would throw/skip on cards where it's missing.
		List<WebElement> deliveryElements = safeAct.safeFindElements(productPage.listProductCardsBy);

		// No cards means nothing can be checked, so report it as a failure instead of "all valid".
		if (deliveryElements == null || deliveryElements.isEmpty()) {
			log.error("[{}] No product cards found after applying the delivery filter", ThreadContext.get("testName"));
			return Arrays.asList(false, "No product cards were found after applying the filter", -1);
		}


		// "Get It by Tomorrow" and "Get It in 2 Days" mean "by" that day, so a card with fastest delivery
		// Today also qualifies. Each option therefore accepts its own text plus the earlier days.
		// Dates are matched as day + month (e.g. "22 Oct"), which fits "Thu, 22 Oct" on the card.
		// Amazon.in uses the India date, while the CI runner uses UTC, so take the date in India.
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
		LocalDate indiaToday = LocalDate.now(ZoneId.of("Asia/Kolkata"));
		String today = indiaToday.format(formatter);
		String tomorrow = indiaToday.plusDays(1).format(formatter);
		String inTwoDays = indiaToday.plusDays(2).format(formatter);

		Set<String> allowedDateParts = new HashSet<>();
		switch (filterOption) {
		case "Get It By Today":
			Collections.addAll(allowedDateParts, "Today", today);
			break;
		case "Get It by Tomorrow":
			Collections.addAll(allowedDateParts, "Today", today, "Tomorrow", tomorrow);
			break;
		case "Get It in 2 Days":
			Collections.addAll(allowedDateParts, "Today", today, "Tomorrow", tomorrow, inTwoDays);
			break;
		case "Eligible for Free Delivery":
			allowedDateParts.add("FREE delivery");
			break;
		default:
			throw new IllegalArgumentException("No allowed delivery text defined for: " + filterOption);
		}

		
		
		log.info("[{}] Created hashset with required data to assert with Within validateDeliveryFilterOptionsWithResult method", ThreadContext.get("testName"));

		log.info("[" + ThreadContext.get("testName") + "] this is the set  " + allowedDateParts);

		// Card flow: each card gets a verdict from CardChecks.deliveryVerdict (FITS, DOES_NOT_FIT, NO_VALUE).
		// Strict (owner, D44): ONE card that prints a delivery line without an allowed day fails the test, and every such card is listed.
		// A card that prints no delivery line at all is listed as "not judged", not failed. Nothing judged is a failure, never a pass.
		// No Assert here on purpose: this is a flow method; the test in AmazonTests asserts on (isValid, text, index).
		int judged = 0;
		int firstBadIndex = -1;
		List<String> notFitting = new ArrayList<>();
		List<String> notJudged = new ArrayList<>();
		for (int i = 0; i < deliveryElements.size(); i++) {
			String text = deliveryElements.get(i).getText();
			Verdict verdict = CardChecks.deliveryVerdict(text, allowedDateParts);
			if (verdict == Verdict.NO_VALUE) {
				notJudged.add("#" + i);
				continue;
			}
			judged++;
			if (verdict == Verdict.DOES_NOT_FIT) {
				if (firstBadIndex < 0) {
					firstBadIndex = i;
				}
				notFitting.add("#" + i + ": " + text);
				log.info("[{}] Card {} does not fit '{}': {}", ThreadContext.get("testName"), i, filterOption, text);
			}
		}
		log.info("[{}] Delivery cards for '{}': {} judged, {} do not fit, {} not judged (no delivery line): {}", ThreadContext.get("testName"),
				filterOption, judged, notFitting.size(), notJudged.size(), notJudged);

		if (judged == 0) {
			return Arrays.asList(false, "No card showed a delivery line, so '" + filterOption + "' could not be checked (" + deliveryElements.size() + " cards read)", -1);
		}
		if (!notFitting.isEmpty()) {
			return Arrays.asList(false, notFitting.size() + " of " + judged + " cards do not show an allowed day for '" + filterOption + "': " + String.join(" || ", notFitting), firstBadIndex);
		}
		return Arrays.asList(true, "All " + judged + " cards with a delivery line fit (" + notJudged.size() + " cards show none and were not judged)", -1);
	}
		
	
}
