package main.java.amazonfilterapplicatione2e.captcha;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriverException;
import org.testng.SkipException;

import main.java.amazonfilterapplicatione2e.base.BasePage;
import main.java.amazonfilterapplicatione2e.configManager.ConfigManager;
import main.java.amazonfilterapplicatione2e.logger.LoggerUtility;

// Clears pages that Amazon puts in the way, before a test goes on:
//   - the bot-check ("Continue shopping") page is handed to CaptchaHandler;
//   - a 503 "service unavailable" page is reloaded once (more reloads make Amazon throttle harder).
// If the page stays blocked the test is SKIPPED with the reason "Blocked by Amazon", never failed. Nothing here tries to hide the browser from Amazon.
// The check is light on purpose: it reads the address and the page size first. An earlier version read the whole page source twice per call (about 2.3 s per call).
public class BlockerHandler extends BasePage {

	private final Logger log = LoggerUtility.getLogger(BlockerHandler.class);

	private final CaptchaHandler captchaHandler = new CaptchaHandler();

	// A normal results or product page has thousands of elements (measured on amazon.in: about 5,500 and 7,000).
	// A bot-check or error page is tiny. The slower lookups below only run on pages smaller than this.
	private static final int BIG_PAGE_ELEMENTS = 1500;

	// The 503 page says "Please try again in a short while", so we reload it a few times, waiting a little between tries.
	// Reloaded ONCE: reloading again and again makes Amazon throttle us harder. (Was 3 reloads.)
	private static final int UNAVAILABLE_RETRIES = Math.max(1, ConfigManager.getInt("retries.BlockerHandler.reloadUnavailablePage", 1));
	private static final int UNAVAILABLE_WAIT_MS = 3000;

	private static final String CONTINUE_SHOPPING_XPATH =
			"//*[translate(normalize-space(.),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz')='continue shopping']";
	// Script and style elements are left out, so only text the visitor can read counts (a plain text() match also hit the words inside <script> tags).
	private static final String UNAVAILABLE_XPATH =
			"//*[not(self::script or self::style)][contains(text(),'Service Unavailable') or contains(text(),'rush hour')]";

	// Clears a bot-check ("Continue shopping") page or a "service unavailable" page, if one is showing.
	// Kept light: on a normal page this costs only reading the address and counting the page elements.
	public void clearBlockers() {
		long start = System.currentTimeMillis();

		// 1. Cheap checks first: the address, then the size of the page.
		boolean captchaUrl = isCaptchaUrl();
		boolean smallPage = !isBigPage();

		// 2. Only a small page can be a bot-check or error page, so only then look inside it.
		if (captchaUrl || (smallPage && hasContinueShoppingButton())) {
			captchaHandler.handleCaptcha();
		} else if (smallPage && isServiceUnavailablePage()) {
			reloadUntilAvailable();
		}

		log.info("[{}] clearBlockers took {} ms", ThreadContext.get("testName"), System.currentTimeMillis() - start);
	}

	private boolean isCaptchaUrl() {
		try {
			return driver.getCurrentUrl().toLowerCase().contains("validatecaptcha");
		} catch (WebDriverException e) {
			return false;
		}
	}

	// One small script call that counts the elements on the page. If it fails we cannot tell, so we look inside.
	private boolean isBigPage() {
		try {
			Object count = ((JavascriptExecutor) driver).executeScript("return document.getElementsByTagName('*').length");
			return ((Number) count).intValue() > BIG_PAGE_ELEMENTS;
		} catch (WebDriverException e) {
			return false;
		}
	}

	private boolean hasContinueShoppingButton() {
		try {
			return !driver.findElements(By.xpath(CONTINUE_SHOPPING_XPATH)).isEmpty();
		} catch (WebDriverException e) {
			return false;
		}
	}

	// Reloads the 503 page UNAVAILABLE_RETRIES time (once). The "Go to the home page" link on that page is NOT used,
	// because it would leave the search results and lose the filters we are working on.
	// If the page is still unavailable after the last try, the test is skipped (an Amazon-side problem, not a product bug).
	private void reloadUntilAvailable() {
		for (int attempt = 1; attempt <= UNAVAILABLE_RETRIES; attempt++) {
			log.info("[{}] Service unavailable page detected. Reloading (try {} of {})...", ThreadContext.get("testName"), attempt, UNAVAILABLE_RETRIES);
			driver.navigate().refresh();
			pause(UNAVAILABLE_WAIT_MS);

			if (isBigPage() || !isServiceUnavailablePage()) {
				return; // the page is back
			}
		}
		throw new SkipException("Blocked by Amazon: the service unavailable (503) page persisted after " + UNAVAILABLE_RETRIES + " reload. URL: " + driver.getCurrentUrl());
	}

	// pause(ms) is inherited from BasePage.

	private boolean isServiceUnavailablePage() {
		try {
			String title = driver.getTitle().toLowerCase();
			return title.contains("service unavailable") || title.contains("oops")
					|| !driver.findElements(By.xpath(UNAVAILABLE_XPATH)).isEmpty();
		} catch (WebDriverException e) {
			return false;
		}
	}

}
