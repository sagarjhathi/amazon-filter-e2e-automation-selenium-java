package test.java.tests;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.testng.ITestResult;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import io.qameta.allure.Allure;
import main.java.amazonfilterapplicatione2e.base.BaseTest;
import main.java.amazonfilterapplicatione2e.configManager.ConfigManager;
import main.java.amazonfilterapplicatione2e.fileReader.TestInputs;
import main.java.amazonfilterapplicatione2e.flows.Card;
import main.java.amazonfilterapplicatione2e.flows.CardFilterFlows;
import main.java.amazonfilterapplicatione2e.flows.CardFilterFlows.OptionCards;
import main.java.amazonfilterapplicatione2e.flows.CardFilterFlows.PriceRangeCards;
import main.java.amazonfilterapplicatione2e.flows.ProductPageFlows;
import main.java.amazonfilterapplicatione2e.flows.ProductPageFlows.BadgeFacts;
import main.java.amazonfilterapplicatione2e.flows.ProductPageFlows.RatingFacts;
import main.java.amazonfilterapplicatione2e.flows.ProductPageFlows.SellerFacts;
import main.java.amazonfilterapplicatione2e.logger.LoggerUtility;
import main.java.amazonfilterapplicatione2e.pages.ProductListingPage;
import main.java.amazonfilterapplicatione2e.reporting.ReportManager;
import main.java.amazonfilterapplicatione2e.utilities.CardChecks;
import main.java.amazonfilterapplicatione2e.utilities.CardChecks.CardRule;
import main.java.amazonfilterapplicatione2e.utilities.CardChecks.Judged;
import main.java.amazonfilterapplicatione2e.utilities.CardChecks.OptionRow;
import main.java.amazonfilterapplicatione2e.utilities.GenericUtility;
import main.java.amazonfilterapplicatione2e.utilities.IgnoreList;
import main.java.amazonfilterapplicatione2e.utilities.ShardPlanner;

// Checks the filters whose result the page states exactly (numbers, labels, ASINs), against the product cards or the product pages.
// One test per kind of check and search term (10 kinds x the search terms). A filter the search does not show is skipped, with the reason.
// What was read is saved in collected/ before any check. The rules and thresholds are in utilities/CardChecks.java; the steps on the pages
// are in flows/CardFilterFlows.java and flows/ProductPageFlows.java. This class only says what to open, what to read and what to compare.
//
// Run (own suite file; a technical error is retried once, an assertion failure is not):  mvn test "-Dsurefire.suiteXmlFiles=src/test/runners/CardFilterChecks.xml"
//   The CI runs it in 4 shards, shared by RUN TIME (J5): a run is one test on one search term, and ShardPlanner puts the longest runs
//   first, each into the shard with the least total so far (estimates: data/shardEstimates.json). A Seller run is long, so Seller is spread over the shards.
//   "-DcardChecks.shard=2"   one shard, 1 to 4 (blank = every run). "-Dgroups=CardChecks" = every card test, as before.
//   "-DcardChecks.terms=Headphones"   only these search terms (comma separated); the terms of each test are in data/filterCoverage.json
//   "-DsellerProductsPerOption=all|N"  "-DbadgeProducts=all|N"  "-DratingProducts=all|N"  "-DpageDelayMs=2000"
public class CardFilterChecks extends BaseTest {

	private final Logger log = LoggerUtility.getLogger(CardFilterChecks.class);

	// Every run of the card tests ("method|term"): each @Test method with each search term it covers.
	public static List<String> allRuns() {
		List<String> runs = new ArrayList<>();
		for (Method method : CardFilterChecks.class.getDeclaredMethods()) {
			if (method.isAnnotationPresent(Test.class)) {
				TestInputs.termsFor(method.getName()).forEach(term -> runs.add(method.getName() + "|" + term));
			}
		}
		return runs;
	}

	// The run -> shard plan, worked out once from the estimates.
	private static Map<String, Integer> shardPlan;

	private static synchronized Map<String, Integer> shardPlan() {
		if (shardPlan == null) {
			shardPlan = ShardPlanner.plan(allRuns(), TestInputs.shardEstimates(), ShardPlanner.SHARDS);
		}
		return shardPlan;
	}

	// The search terms of one test that belong to a shard (shard == null: all of them).
	public static List<String> termsInShard(String testName, Integer shard) {
		List<String> terms = TestInputs.termsFor(testName);
		if (shard == null) {
			return terms;
		}
		return terms.stream().filter(term -> shard.equals(shardPlan().get(testName + "|" + term))).collect(Collectors.toList());
	}

	// A test that reads no cards at all has found nothing to judge.
	private static final String EXPECT_CARDS = "At least one card was read";

	// The search terms of each test come from data/filterCoverage.json (TestInputs.termsFor), like the old tests.
	// -DcardChecks.terms=Headphones,Mobile limits a run to those terms (only the ones the test covers).
	// parallel = true: the terms of one test run side by side, as many as data-provider-thread-count in the suite file says (2).
	@DataProvider(name = "SearchTerms", parallel = true)
	public Object[][] searchTerms(Method testMethod) {
		List<String> terms = termsInShard(testMethod.getName(), ShardPlanner.parseShard(ConfigManager.get("cardChecks.shard"), ShardPlanner.SHARDS));
		String only = ConfigManager.get("cardChecks.terms");
		if (only != null && !only.isBlank()) {
			List<String> wanted = Arrays.stream(only.split(",")).map(String::trim).filter(t -> !t.isEmpty()).collect(Collectors.toList());
			terms = terms.stream().filter(wanted::contains).collect(Collectors.toList());
		}
		Object[][] data = new Object[terms.size()][1];
		for (int i = 0; i < terms.size(); i++) {
			data[i][0] = terms.get(i);
		}
		return data;
	}


	// ---------------------------------------------------------------------------------------------
	// FILTERS CHECKED ON THE CARDS
	// ---------------------------------------------------------------------------------------------

	@Test(dataProvider = "SearchTerms", groups = { "CardChecks" }, description = "Brands filter, checked on the cards")
	public void brandsFilterCheckedOnTheCards(String searchTerm) throws InterruptedException {
		checkCardRule(searchTerm, CardChecks.BRANDS);
	}

	@Test(dataProvider = "SearchTerms", groups = { "CardChecks" }, description = "Customer Reviews filter, checked on the cards")
	public void customerReviewsFilterCheckedOnTheCards(String searchTerm) throws InterruptedException {
		checkCardRule(searchTerm, CardChecks.CUSTOMER_REVIEWS);
	}

	@Test(dataProvider = "SearchTerms", groups = { "CardChecks" }, description = "Eligible for Free Delivery filter, checked on the cards")
	public void freeDeliveryFilterCheckedOnTheCards(String searchTerm) throws InterruptedException {
		checkCardRule(searchTerm, CardChecks.FREE_DELIVERY);
	}

	// Loose rule and a low threshold, because the printed discount is not always the one the filter uses (see CardChecks.DISCOUNT).
	@Test(dataProvider = "SearchTerms", groups = { "CardChecks" }, description = "Discount filter, checked on the cards")
	public void discountFilterCheckedOnTheCards(String searchTerm) throws InterruptedException {
		checkCardRule(searchTerm, CardChecks.DISCOUNT);
	}

	@Test(dataProvider = "SearchTerms", groups = { "CardChecks" }, description = "Price range filter, checked on the cards")
	public void priceRangeFilterCheckedOnTheCards(String searchTerm) throws InterruptedException {
		start(searchTerm + ": Price range filter, checked on the cards",
				searchTerm + " Price: every range is applied; the URL and both sliders show the range, and every card price is inside it");
		SoftAssert soft = new SoftAssert();
		CardFilterFlows cardFilterFlows = new CardFilterFlows();

		cardFilterFlows.openSearchResults(searchTerm);
		List<PriceRangeCards> results = cardFilterFlows.applyPriceRangesAndReadCards();

		// Only a search that offers no ranges is skipped. Ranges that were offered but could not be applied fail the test below.
		if (results.isEmpty() && cardFilterFlows.notAppliedOptions.isEmpty()) {
			throw new SkipException("This search offers no price ranges");
		}
		CardChecks.saveCollected(searchTerm, "Price", results);

		soft.assertEquals(cardFilterFlows.notAppliedOptions, new ArrayList<String>(), "Ranges not applied");
		soft.assertTrue(!results.isEmpty(), "At least one price range was read");
		for (PriceRangeCards range : results) {
			// Three places state the range: the URL (in paise), the two sliders, and the prices on the cards. A side that is open has no limit to compare.
			Double min = range.min == null ? null : range.min / 100.0;
			Double max = range.max == null ? null : range.max / 100.0;
			soft.assertEquals(range.urlRange, range.expectedUrlRange, "'" + range.option + "': the range in the URL");
			if (min != null) {
				soft.assertEquals(CardChecks.firstNumber(range.sliderMin), (double) min, "'" + range.option + "': the lower slider reads '" + range.sliderMin + "'");
			}
			if (max != null) {
				soft.assertEquals(CardChecks.firstNumber(range.sliderMax), (double) max, "'" + range.option + "': the upper slider reads '" + range.sliderMax + "'");
			}
			// A card with no main offer ("currently unavailable") has no price to judge: it is left out and the count is logged.
				List<Card> offered = withMainOffer(range.cards);
				if (offered.size() < range.cards.size()) {
					log.info("[{}] Price '{}': {} card(s) with no main offer are not judged", ThreadContext.get("testName"), range.option, range.cards.size() - offered.size());
				}
				CardChecks.checkShare(soft, searchTerm + " Price '" + range.option + "'",
					offered.stream().map(card -> CardChecks.priceVerdict(card, min, max)).collect(Collectors.toList()), "price");
		}
		soft.assertAll();
	}

	@Test(dataProvider = "SearchTerms", groups = { "CardChecks" }, description = "price, M.R.P. and printed discount of each card agree")
	public void cardSelfCheck(String searchTerm) throws InterruptedException {
		start(searchTerm + ": price, M.R.P. and printed discount of each card agree",
				searchTerm + " card self-check: (M.R.P. - price) / M.R.P. rounds to the printed discount; at least " + share("selfCheck") + " of the cards must agree");
		SoftAssert soft = new SoftAssert();
		CardFilterFlows cardFilterFlows = new CardFilterFlows();

		cardFilterFlows.openSearchResults(searchTerm);
		List<Card> cards = cardFilterFlows.readListingCards();
		CardChecks.saveCollected(searchTerm, "Card self-check", cards);

		cardFilterFlows.logDisagreeingCards(cards);   // RAW lines for the cards that disagree, so a wrong M.R.P. can be told from a wrong read
		CardChecks.checkShare(soft, searchTerm + " card self-check",
				cards.stream().map(CardChecks::selfCheckVerdict).collect(Collectors.toList()), "selfCheck");
		soft.assertAll();
	}


	// ---------------------------------------------------------------------------------------------
	// FILTERS AND FACTS CHECKED ON THE PRODUCT PAGES
	// ---------------------------------------------------------------------------------------------

	@Test(dataProvider = "SearchTerms", groups = { "CardChecks" }, description = "Pay On Delivery filter, checked on the product pages")
	public void payOnDeliveryFilterCheckedOnTheProductPages(String searchTerm) throws InterruptedException {
		start(searchTerm + ": Pay On Delivery filter, checked on the product pages",
				searchTerm + " Pay On Delivery: the filter is applied; at least " + share("payOnDelivery") + " of the product pages read must show the Pay on Delivery card (a product that cannot be shipped to the location is not judged)");
		SoftAssert soft = new SoftAssert();
		ProductListingPage productPage = new ProductListingPage();
		GenericUtility genericUtility = new GenericUtility();
		CardFilterFlows cardFilterFlows = new CardFilterFlows();
		ProductPageFlows productPageFlows = new ProductPageFlows();

		cardFilterFlows.openSearchResults(searchTerm);
		genericUtility.skipIfFilterMissing("Pay On Delivery", searchTerm);

		List<OptionCards> results = cardFilterFlows.applyFilterAndReadCards("Pay On Delivery", productPage.optionLinksBy("Pay On Delivery"));
		soft.assertEquals(cardFilterFlows.notAppliedOptions, new ArrayList<String>(), "Options not applied");
		soft.assertTrue(!results.isEmpty(), "The filter was applied");

		// The filter is applied, so the share of product pages (cardChecks.threshold.payOnDelivery) must show the Pay on Delivery card. A product with no main offer is not opened.
		List<Judged> judged = new ArrayList<>();
		List<Object> saved = new ArrayList<>();
		for (OptionCards result : results) {
			List<BadgeFacts> products = productPageFlows.readPayOnDeliveryBadges(withMainOffer(result.cards), CardChecks.badgeProducts());
			saved.add(savedOption(result.option, products));
			products.forEach(product -> judged.add(CardChecks.badgeVerdict(product, result.option)));
		}
		CardChecks.saveCollected(searchTerm, "Pay On Delivery pages", saved);
		CardChecks.checkShare(soft, searchTerm + " Pay on Delivery card on the product pages", judged, "payOnDelivery");
		soft.assertAll();
	}

	@Test(dataProvider = "SearchTerms", groups = { "CardChecks" }, description = "Top Brands filter, checked on the product pages")
	public void topBrandsFilterCheckedOnTheProductPages(String searchTerm) throws InterruptedException {
		start(searchTerm + ": Top Brands filter, checked on the product pages",
				searchTerm + " Top Brands: the filter is applied; at least " + share("topBrand") + " of the product pages read must show the Top Brand card (a product that cannot be shipped to the location is not judged)");
		SoftAssert soft = new SoftAssert();
		ProductListingPage productPage = new ProductListingPage();
		CardFilterFlows cardFilterFlows = new CardFilterFlows();
		ProductPageFlows productPageFlows = new ProductPageFlows();
		String topBrands = "Top Brands";

		cardFilterFlows.openSearchResults(searchTerm);

		// The heading changes with the search ("Cell Phone Brands" for mobiles), so it is found by the option.
		String heading = cardFilterFlows.headingOfOption(topBrands);
		if (heading.isEmpty()) {
			throw new SkipException("This search has no '" + topBrands + "' option");
		}

		List<OptionCards> results = cardFilterFlows.applyFilterAndReadCards(heading, productPage.optionLinksBy(heading), Arrays.asList(topBrands));
		soft.assertEquals(cardFilterFlows.notAppliedOptions, new ArrayList<String>(), "Options not applied");
		soft.assertTrue(!results.isEmpty(), "The filter was applied");

		// The filter is applied, so the share of product pages (cardChecks.threshold.topBrand) must show the Top Brand card. A product with no main offer is not opened.
		List<Judged> judged = new ArrayList<>();
		List<Object> saved = new ArrayList<>();
		for (OptionCards result : results) {
			List<BadgeFacts> products = productPageFlows.readTopBrandBadges(withMainOffer(result.cards), CardChecks.badgeProducts());
			saved.add(savedOption(result.option, products));
			products.forEach(product -> judged.add(CardChecks.badgeVerdict(product, result.option)));
		}
		CardChecks.saveCollected(searchTerm, "Top Brands pages", saved);
		CardChecks.checkShare(soft, searchTerm + " Top Brand card on the product pages", judged, "topBrand");
		soft.assertAll();
	}

	// A product page that was read and shows no matching seller fails the option (cardChecks.threshold.seller, J3); a page that could not be read is not judged.
	@Test(dataProvider = "SearchTerms", groups = { "CardChecks" }, description = "Seller filter, checked on the product pages")
	public void sellerFilterCheckedOnTheProductPages(String searchTerm) throws InterruptedException {
		start(searchTerm + ": Seller filter, checked on the product pages",
				searchTerm + " Seller: each option is applied; every product page read must show that seller in the buy box or in another offer (at least " + share("seller") + " of the pages read; a page not read is not judged)");
		SoftAssert soft = new SoftAssert();
		ProductListingPage productPage = new ProductListingPage();
		GenericUtility genericUtility = new GenericUtility();
		CardFilterFlows cardFilterFlows = new CardFilterFlows();
		ProductPageFlows productPageFlows = new ProductPageFlows();

		cardFilterFlows.openSearchResults(searchTerm);
		genericUtility.skipIfFilterMissing("Seller", searchTerm);

		// Options on the ignore list (data/ignoredOptions.json) are not applied and not read.
		List<String> ignored = IgnoreList.ignoredNames("Seller", searchTerm);
		List<OptionCards> results = cardFilterFlows.applyFilterAndReadCards("Seller", productPage.optionLinksBy("Seller"), null, ignored);
		soft.assertEquals(cardFilterFlows.notAppliedOptions, new ArrayList<String>(), "Options not applied");

		// The product is sold by the option's seller in the buy box or in another offer. An unavailable product has no offer to read, so it is not opened.
		List<Judged> judged = new ArrayList<>();
		List<Object> saved = new ArrayList<>();
		List<SellerFacts> allProducts = new ArrayList<>();
		List<OptionRow> rows = new ArrayList<>();
		for (OptionCards result : results) {
			List<Card> offered = withMainOffer(result.cards);
			List<SellerFacts> products = productPageFlows.readSellers(offered, CardChecks.sellerProducts(),
					seller -> CardChecks.sameSeller(seller, result.option));
			if (products.isEmpty()) {
				log.warn("[{}] {} Seller '{}': no page was opened ({} card(s) read, {} unavailable or without a main offer)", ThreadContext.get("testName"),
						searchTerm, result.option, result.cards.size(), result.cards.size() - offered.size());
			}
			saved.add(savedOption(result.option, products));
			allProducts.addAll(products);
			List<Judged> verdicts = products.stream().map(product -> CardChecks.sellerVerdict(product, result.option)).collect(Collectors.toList());
			CardChecks.logSellerResult(searchTerm + " Seller", result.option, verdicts);
			rows.add(new OptionRow(result.option, CardChecks.checkSeller(soft, searchTerm + " Seller", result.option, verdicts)));
			judged.addAll(verdicts);
		}
		CardChecks.logSellerSummary(searchTerm + " Seller", allProducts);
		CardChecks.logOptionsSummary(searchTerm + " Seller", rows, ignored, cardFilterFlows.notAppliedOptions, cardFilterFlows.droppedOptions);
		CardChecks.saveCollected(searchTerm, "Seller pages", saved);

		for (Judged item : judged) {
			if (item.verdict == CardChecks.Verdict.DOES_NOT_FIT && ReportManager.getTest() != null) {
				ReportManager.getTest().warning("seller-mismatch: " + item.what);
			}
		}
		soft.assertTrue(!judged.isEmpty(), "At least one product page was read");
		soft.assertAll();
	}

	@Test(dataProvider = "SearchTerms", groups = { "CardChecks" }, description = "rating on the card equals the rating on the product page")
	public void ratingOnTheCardEqualsRatingOnTheProductPage(String searchTerm) throws InterruptedException {
		start(searchTerm + ": rating on the card equals the rating on the product page",
				searchTerm + " rating: the rating on the card equals the rating on the product page (within 0.1); at least " + share("cardRating") + " must agree");
		SoftAssert soft = new SoftAssert();
		CardFilterFlows cardFilterFlows = new CardFilterFlows();
		ProductPageFlows productPageFlows = new ProductPageFlows();

		cardFilterFlows.openSearchResults(searchTerm);
		List<Card> cards = cardFilterFlows.readListingCards().stream()
				.filter(card -> !card.rating.isEmpty() && !card.hasNoMainOffer())
				.collect(Collectors.toList());
		Map<String, String> cardRatingOf = new HashMap<>();
		cards.forEach(card -> cardRatingOf.putIfAbsent(card.asin, card.rating));

		List<RatingFacts> products = productPageFlows.readRatings(cards, CardChecks.ratingProducts());
		List<Object> saved = new ArrayList<>();
		products.forEach(product -> saved.add(savedRating(product, cardRatingOf.getOrDefault(product.asin, ""))));
		CardChecks.saveCollected(searchTerm, "Rating pages", saved);

		CardChecks.checkShare(soft, searchTerm + " card rating against product page",
				products.stream().map(product -> CardChecks.ratingVerdict(product, cardRatingOf.getOrDefault(product.asin, ""))).collect(Collectors.toList()), "cardRating");
		soft.assertAll();
	}


	// ---------------------------------------------------------------------------------------------
	// STEPS
	// ---------------------------------------------------------------------------------------------

	// Brands, Customer Reviews and Eligible for Free Delivery: every option is applied and each card is judged by the rule of the filter.
	private void checkCardRule(String searchTerm, CardRule rule) throws InterruptedException {
		String heading = rule.heading;
		start(searchTerm + ": " + heading + " filter, checked on the cards",
				searchTerm + " " + heading + ": every option is applied; " + rule.description + "; at least " + share(rule.key) + " of the cards must fit");
		SoftAssert soft = new SoftAssert();
		ProductListingPage productPage = new ProductListingPage();
		GenericUtility genericUtility = new GenericUtility();
		CardFilterFlows cardFilterFlows = new CardFilterFlows();

		cardFilterFlows.openSearchResults(searchTerm);
		genericUtility.skipIfFilterMissing(heading, searchTerm);

		// Options on the ignore list (data/ignoredOptions.json) are not applied and not read.
		List<String> ignored = IgnoreList.ignoredNames(heading, searchTerm);
		List<OptionCards> results = cardFilterFlows.applyFilterAndReadCards(heading, productPage.optionLinksBy(heading), null, ignored);
		CardChecks.saveCollected(searchTerm, heading, results);

		soft.assertEquals(cardFilterFlows.notAppliedOptions, new ArrayList<String>(), "Options not applied");
		List<OptionRow> rows = new ArrayList<>();
		for (OptionCards result : results) {
			List<Judged> judged = result.cards.stream()
					.map(card -> new Judged(rule.itemName(card), rule.judge(result.option, card)))
					.collect(Collectors.toList());
			rows.add(new OptionRow(result.option, CardChecks.checkShare(soft, searchTerm + " " + heading + " '" + result.option + "'", judged, rule.key)));
		}
		CardChecks.logOptionsSummary(searchTerm + " " + heading, rows, ignored, cardFilterFlows.notAppliedOptions, cardFilterFlows.droppedOptions);
		soft.assertTrue(countCards(results) > 0, EXPECT_CARDS);
		soft.assertAll();
	}

	// The first lines of a test: its name (as in the Playwright spec) and the rule it applies, in the test's own log.
	private void start(String name, String rule) {
		log.info("[{}] TEST: {}", ThreadContext.get("testName"), name);
		// Allure shows the description as the test name, which has no search term; set the real name (with the term) here.
		Allure.getLifecycle().updateTestCase(testResult -> testResult.setName(name));
		if (ReportManager.getTest() != null) {
			ReportManager.getTest().info("<b>" + name + "</b>");
		}
		CardChecks.logRule(rule);
	}

	// How the test ended, in the test's own log (the thread's log, so tests running side by side do not mix).
	@AfterMethod(alwaysRun = true)
	public void logFinished(ITestResult result) {
		String outcome = result.getStatus() == ITestResult.SUCCESS ? "passed" : result.getStatus() == ITestResult.SKIP ? "skipped" : "failed";
		long took = result.getEndMillis() - result.getStartMillis();
		log.info("[{}] Finished '{}': {} in {} ms", ThreadContext.get("testName"), result.getMethod().getMethodName(), outcome, took);
		if (result.getThrowable() != null && result.getThrowable().getMessage() != null) {
			String[] lines = result.getThrowable().getMessage().split("\n");
			for (int i = 0; i < Math.min(3, lines.length); i++) {
				log.info("[{}]   {}", ThreadContext.get("testName"), lines[i]);
			}
		}
	}

	private int countCards(List<OptionCards> results) {
		return results.stream().mapToInt(result -> result.cards.size()).sum();
	}

	// A product with no main offer ("currently unavailable") has nothing to read on its page, so it is not opened.
	private List<Card> withMainOffer(List<Card> cards) {
		return cards.stream().filter(card -> !card.hasNoMainOffer()).collect(Collectors.toList());
	}

	private Map<String, Object> savedOption(String option, Object products) {
		Map<String, Object> entry = new HashMap<>();
		entry.put("option", option);
		entry.put("products", products);
		return entry;
	}

	private Map<String, Object> savedRating(RatingFacts product, String cardRating) {
		Map<String, Object> entry = new HashMap<>();
		entry.put("product", product);
		entry.put("cardRating", cardRating);
		return entry;
	}

	// The share a check needs, as text for the test description ("100%"), read from the settings.
	private String share(String key) {
		return Math.round(CardChecks.thresholdFor(key) * 100) + "%";
	}

	private String shorten(String text, int max) {
		return text.length() > max ? text.substring(0, max) : text;
	}
}
