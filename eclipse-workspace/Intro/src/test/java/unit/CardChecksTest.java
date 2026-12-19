package test.java.unit;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import main.java.amazonfilterapplicatione2e.fileReader.TestInputs;
import main.java.amazonfilterapplicatione2e.flows.Card;
import main.java.amazonfilterapplicatione2e.flows.ProductPageFlows.BadgeFacts;
import main.java.amazonfilterapplicatione2e.flows.ProductPageFlows.RatingFacts;
import main.java.amazonfilterapplicatione2e.flows.ProductPageFlows.SellerFacts;
import main.java.amazonfilterapplicatione2e.utilities.CardChecks;
import main.java.amazonfilterapplicatione2e.utilities.CardChecks.Judged;
import main.java.amazonfilterapplicatione2e.utilities.CardChecks.Verdict;
import test.java.tests.CardFilterChecks;

// Unit tests for the card checks: no browser, no Amazon.
public class CardChecksTest {

	private Card card(String title, String price, String mrp, String discount, String rating, String delivery) {
		Card card = new Card();
		card.title = title;
		card.price = price;
		card.mrp = mrp;
		card.discount = discount;
		card.rating = rating;
		card.delivery = delivery;
		return card;
	}

	private Judged judged(Verdict verdict) {
		return new Judged("item", verdict);
	}

	// ---- numbers and names ----

	@Test
	public void firstNumberReadsThePriceThePercentAndTheStars() {
		Assert.assertEquals(CardChecks.firstNumber("₹26,000"), 26000.0);
		Assert.assertEquals(CardChecks.firstNumber("(44% off)"), 44.0);
		Assert.assertEquals(CardChecks.firstNumber("4.1 out of 5 stars"), 4.1);
		Assert.assertEquals(CardChecks.firstNumber("4 Stars & Up"), 4.0);
		Assert.assertTrue(Double.isNaN(CardChecks.firstNumber("no number")));
		Assert.assertTrue(Double.isNaN(CardChecks.firstNumber("")));
	}

	@Test
	public void sameSellerIgnoresCaseAndTheCutOffEnding() {
		Assert.assertTrue(CardChecks.sameSeller("NEW TECH WORLD ...", "New Tech World Pvt Ltd"));
		Assert.assertTrue(CardChecks.sameSeller("Appario Retail Private Ltd", "appario retail"));
		Assert.assertFalse(CardChecks.sameSeller("Cloudtail India", "Appario Retail"));
	}

	// ---- the three card rules ----

	@Test
	public void brandRuleUsesTheTitleAndKnowsAliases() {
		Assert.assertEquals(CardChecks.BRANDS.judge("Sony", card("Sony WH-1000XM5 Headphones", "", "", "", "", "")), Verdict.FITS);
		Assert.assertEquals(CardChecks.BRANDS.judge("Apple", card("iPhone 15 128 GB", "", "", "", "", "")), Verdict.FITS);
		Assert.assertEquals(CardChecks.BRANDS.judge("Sony", card("boAt Rockerz 450", "", "", "", "", "")), Verdict.DOES_NOT_FIT);
		Assert.assertEquals(CardChecks.BRANDS.judge("Sony", card("", "", "", "", "", "")), Verdict.NO_VALUE);
		Assert.assertEquals(CardChecks.BRANDS.threshold(), 1.0);   // every rule is strict unless the settings say otherwise
	}

	@Test
	public void customerReviewsRuleComparesTheStars() {
		Assert.assertEquals(CardChecks.CUSTOMER_REVIEWS.judge("4 Stars & Up", card("", "", "", "", "4.1 out of 5 stars", "")), Verdict.FITS);
		Assert.assertEquals(CardChecks.CUSTOMER_REVIEWS.judge("4 Stars & Up", card("", "", "", "", "3.9 out of 5 stars", "")), Verdict.DOES_NOT_FIT);
		Assert.assertEquals(CardChecks.CUSTOMER_REVIEWS.judge("4 Stars & Up", card("", "", "", "", "", "")), Verdict.NO_VALUE);
		Assert.assertEquals(CardChecks.CUSTOMER_REVIEWS.threshold(), 1.0);
	}

	@Test
	public void freeDeliveryRuleLooksForTheWords() {
		Assert.assertEquals(CardChecks.FREE_DELIVERY.judge("x", card("", "", "", "", "", "FREE delivery Tue, 4 Nov")), Verdict.FITS);
		Assert.assertEquals(CardChecks.FREE_DELIVERY.judge("x", card("", "", "", "", "", "Delivery ₹40")), Verdict.DOES_NOT_FIT);
		Assert.assertEquals(CardChecks.FREE_DELIVERY.judge("x", card("", "", "", "", "", "")), Verdict.NO_VALUE);
	}

	// ---- price and self-check ----

	@Test
	public void priceVerdictHandlesOpenSides() {
		Card cheap = card("a", "₹500", "", "", "", "");
		Assert.assertEquals(CardChecks.priceVerdict(cheap, 100.0, 1000.0).verdict, Verdict.FITS);
		Assert.assertEquals(CardChecks.priceVerdict(cheap, 600.0, null).verdict, Verdict.DOES_NOT_FIT);
		Assert.assertEquals(CardChecks.priceVerdict(cheap, null, 400.0).verdict, Verdict.DOES_NOT_FIT);
		Assert.assertEquals(CardChecks.priceVerdict(cheap, null, null).verdict, Verdict.FITS);
		Assert.assertEquals(CardChecks.priceVerdict(card("a", "", "", "", "", ""), null, null).verdict, Verdict.NO_VALUE);
	}

	@Test
	public void selfCheckAllowsOnePointOfRounding() {
		Assert.assertEquals(CardChecks.selfCheckVerdict(card("a", "₹700", "₹1,000", "(30% off)", "", "")).verdict, Verdict.FITS);
		Assert.assertEquals(CardChecks.selfCheckVerdict(card("a", "₹700", "₹1,000", "(31% off)", "", "")).verdict, Verdict.FITS);
		Assert.assertEquals(CardChecks.selfCheckVerdict(card("a", "₹700", "₹1,000", "(40% off)", "", "")).verdict, Verdict.DOES_NOT_FIT);
		Assert.assertEquals(CardChecks.selfCheckVerdict(card("a", "₹700", "", "(30% off)", "", "")).verdict, Verdict.NO_VALUE);
	}

	// ---- product page verdicts ----

	@Test
	public void badgeVerdictTreatsCannotShipAsNoValue() {
		BadgeFacts has = new BadgeFacts();
		has.badge = "Pay on Delivery";
		Assert.assertEquals(CardChecks.badgeVerdict(has, "o").verdict, Verdict.FITS);

		BadgeFacts missing = new BadgeFacts();
		Assert.assertEquals(CardChecks.badgeVerdict(missing, "o").verdict, Verdict.DOES_NOT_FIT);

		BadgeFacts cannotShip = new BadgeFacts();
		cannotShip.cannotShip = true;
		Assert.assertEquals(CardChecks.badgeVerdict(cannotShip, "o").verdict, Verdict.NO_VALUE);

		BadgeFacts problem = new BadgeFacts();
		problem.problem = "page not read";
		Assert.assertEquals(CardChecks.badgeVerdict(problem, "o").verdict, Verdict.NO_VALUE);
	}

	@Test
	public void sellerVerdictLooksAtTheBuyBoxAndTheOtherOffers() {
		SellerFacts buyBox = new SellerFacts();
		buyBox.seller = "Appario Retail Private Ltd";
		Assert.assertEquals(CardChecks.sellerVerdict(buyBox, "Appario Retail").verdict, Verdict.FITS);

		SellerFacts other = new SellerFacts();
		other.seller = "Cloudtail";
		other.offerSellers = Arrays.asList("Cloudtail", "Appario Retail");
		Assert.assertEquals(CardChecks.sellerVerdict(other, "Appario Retail").verdict, Verdict.FITS);

		SellerFacts wrong = new SellerFacts();
		wrong.seller = "Cloudtail";
		Assert.assertEquals(CardChecks.sellerVerdict(wrong, "Appario Retail").verdict, Verdict.DOES_NOT_FIT);

		Assert.assertEquals(CardChecks.sellerVerdict(new SellerFacts(), "Appario Retail").verdict, Verdict.NO_VALUE);
	}

	@Test
	public void ratingVerdictAllowsOneTenth() {
		RatingFacts page = new RatingFacts();
		page.rating = "4.2 out of 5 stars";
		Assert.assertEquals(CardChecks.ratingVerdict(page, "4.1 out of 5 stars").verdict, Verdict.FITS);
		Assert.assertEquals(CardChecks.ratingVerdict(page, "4.5 out of 5 stars").verdict, Verdict.DOES_NOT_FIT);
		Assert.assertEquals(CardChecks.ratingVerdict(new RatingFacts(), "4.1 out of 5 stars").verdict, Verdict.NO_VALUE);
	}

	// ---- checkShare ----

	@Test
	public void checkShareFailsBelowTheThresholdAndPassesAbove() {
		SoftAssert low = new SoftAssert();
		CardChecks.checkShare(low, "low", Arrays.asList(judged(Verdict.FITS), judged(Verdict.DOES_NOT_FIT)), 0.9);
		Assert.assertThrows(AssertionError.class, low::assertAll);

		SoftAssert high = new SoftAssert();
		CardChecks.checkShare(high, "high", Arrays.asList(judged(Verdict.FITS), judged(Verdict.FITS), judged(Verdict.NO_VALUE)), 0.9);
		high.assertAll();
	}

	@Test
	public void checkShareWithNothingJudgedFailsByDefault() {
		SoftAssert none = new SoftAssert();
		CardChecks.checkShare(none, "none", Arrays.asList(judged(Verdict.NO_VALUE), judged(Verdict.NO_VALUE)), 0.9);
		Assert.assertThrows(AssertionError.class, none::assertAll);
		SoftAssert empty = new SoftAssert();
		CardChecks.checkShare(empty, "empty", new ArrayList<Judged>(), 0.9);
		Assert.assertThrows(AssertionError.class, empty::assertAll);
	}

	@Test
	public void checkShareWithNothingJudgedCanBeSetToInconclusive() {
		System.setProperty("cardChecks.nothingJudged", "inconclusive");
		try {
			SoftAssert soft = new SoftAssert();
			CardChecks.checkShare(soft, "none", Arrays.asList(judged(Verdict.NO_VALUE)), 0.9);
			soft.assertAll();   // a warning on the test, no failure
		} finally {
			System.clearProperty("cardChecks.nothingJudged");
		}
	}

	// ---- the settings: strict unless the file says otherwise ----

	@Test
	public void aMissingSettingMeansStrict() {
		Assert.assertEquals(CardChecks.thresholdFor("noSuchCheck"), 1.0);
		Assert.assertFalse(CardChecks.noValueIsFailure("noSuchCheck"));
		Assert.assertEquals(CardChecks.discountBufferPoints(), 0);
	}

	@Test
	public void aThresholdCanBeChangedWithoutTouchingTheCode() {
		System.setProperty("cardChecks.threshold.brands", "0.5");
		try {
			Assert.assertEquals(CardChecks.BRANDS.threshold(), 0.5);
			SoftAssert soft = new SoftAssert();
			CardChecks.checkShare(soft, "half", Arrays.asList(judged(Verdict.FITS), judged(Verdict.DOES_NOT_FIT)), "brands");
			soft.assertAll();   // 1 of 2 judged fit, 0.5 is enough
		} finally {
			System.clearProperty("cardChecks.threshold.brands");
		}
	}

	@Test
	public void aCardWithNoValueIsAFailureWhenTheSettingSaysSo() {
		System.setProperty("cardChecks.noValueIsFailure.price", "true");
		System.setProperty("cardChecks.noValueIsFailure.brands", "false");
		try {
			List<Judged> items = Arrays.asList(judged(Verdict.FITS), judged(Verdict.NO_VALUE));
			List<Judged> asFailure = CardChecks.applyNoValuePolicy("price", items);
			Assert.assertEquals(asFailure.get(1).verdict, Verdict.DOES_NOT_FIT);
			Assert.assertTrue(asFailure.get(1).what.contains("the card shows no price"), asFailure.get(1).what);   // the reason is in the message
			Assert.assertEquals(CardChecks.applyNoValuePolicy("brands", items).get(1).verdict, Verdict.NO_VALUE);   // off: listed, not judged
		} finally {
			System.clearProperty("cardChecks.noValueIsFailure.price");
			System.clearProperty("cardChecks.noValueIsFailure.brands");
		}
	}

	// ---- discount ----

	@Test
	public void discountRuleComparesThePrintedDiscountWithTheLevel() {
		Assert.assertEquals(CardChecks.DISCOUNT.judge("60% Off or more", card("a", "", "", "(65% off)", "", "")), Verdict.FITS);
		Assert.assertEquals(CardChecks.DISCOUNT.judge("60% Off or more", card("a", "", "", "(60% off)", "", "")), Verdict.FITS);   // exactly the level fits
		Assert.assertEquals(CardChecks.DISCOUNT.judge("60% Off or more", card("a", "", "", "(59% off)", "", "")), Verdict.DOES_NOT_FIT);   // no buffer by default
		Assert.assertEquals(CardChecks.DISCOUNT.judge("60% Off or more", card("a", "", "", "", "", "")), Verdict.NO_VALUE);
		Assert.assertEquals(CardChecks.DISCOUNT.threshold(), 1.0);
	}

	// D54: a coupon or bank offer on the card is not the discount of the product.
	@Test
	public void discountRuleIgnoresOtherPercentTextOnTheCard() {
		Card coupon = card("a", "", "", "", "", "");
		coupon.cardText = "Phone Save extra 70% off with coupon, 10% off with bank card";
		Assert.assertEquals(CardChecks.DISCOUNT.judge("60% Off or more", coupon), Verdict.NO_VALUE);   // no printed discount: the coupon text does not count
		Card both = card("a", "", "", "(44% off)", "", "");
		both.cardText = "Phone (44% off) Up to 70% off on exchange";
		Assert.assertEquals(CardChecks.DISCOUNT.judge("60% Off or more", both), Verdict.DOES_NOT_FIT);   // the printed 44% decides
	}

	@Test
	public void discountBufferCanBeSetInTheSettings() {
		System.setProperty("cardChecks.discount.bufferPoints", "5");
		try {
			Assert.assertEquals(CardChecks.DISCOUNT.judge("60% Off or more", card("a", "", "", "(55% off)", "", "")), Verdict.FITS);
			Assert.assertEquals(CardChecks.DISCOUNT.judge("60% Off or more", card("a", "", "", "(54% off)", "", "")), Verdict.DOES_NOT_FIT);
		} finally {
			System.clearProperty("cardChecks.discount.bufferPoints");
		}
	}

	// ---- the card tests: their terms, and the 4 CI shards (TestNG groups) ----

	private static final List<String> SHARDS = Arrays.asList(
			"CardSeller", "CardBrandsReviewsDelivery", "CardTopBrandsPayOnDelivery", "CardRatingPriceDiscountSelfCheck");

	// The tests TestNG will run: for each card test method, one run per search term listed for it in filterCoverage.json.
	@Test
	public void cardFilterChecksHasTenKindsOfTestsAndTheCoveragePromisesFiftyRuns() {
		int kinds = 0;
		int runs = 0;
		for (Method method : CardFilterChecks.class.getDeclaredMethods()) {
			if (method.isAnnotationPresent(Test.class)) {
				kinds++;
				runs += TestInputs.termsFor(method.getName()).size();
			}
		}
		Assert.assertEquals(kinds, 10, "kinds of test");
		Assert.assertEquals(runs, 50, "tests in the suite");
	}

	// Every card test is in exactly one of the 4 shards (and in CardChecks, which is all of them), so no test is left out of the CI.
	@Test
	public void everyCardTestIsInExactlyOneShard() {
		for (Method method : CardFilterChecks.class.getDeclaredMethods()) {
			if (!method.isAnnotationPresent(Test.class)) {
				continue;
			}
			List<String> groups = Arrays.asList(method.getAnnotation(Test.class).groups());
			long shards = SHARDS.stream().filter(groups::contains).count();
			Assert.assertEquals(shards, 1, method.getName() + " must be in exactly one shard group, its groups: " + groups);
			Assert.assertTrue(groups.contains("CardChecks"), method.getName() + " must also be in the CardChecks group");
		}
	}

	// ---- delivery filters judged on the card text ----

	private static final String MOTOROLA_CARD = "Motorola Edge 70 Fusion (Pantone Silhouette, 8GB RAM, 128GB Storage)\n4.3\n(653)\n3K+ bought in past month\n₹31,749\nM.R.P:\n₹42,999 (26% off)\nFREE delivery Tue, 8 Dec\nAdd to cart";

	@Test
	public void deliveryVerdictCardWithOnlyALaterDateDoesNotFitTomorrow() {
		java.util.Set<String> tomorrow = new java.util.HashSet<>(Arrays.asList("Today", "7 Dec", "Tomorrow"));
		Assert.assertEquals(CardChecks.deliveryVerdict(MOTOROLA_CARD, tomorrow), Verdict.DOES_NOT_FIT);
	}

	@Test
	public void deliveryVerdictCardWithATomorrowLineFits() {
		java.util.Set<String> tomorrow = new java.util.HashSet<>(Arrays.asList("Today", "Tomorrow", "7 Dec"));
		Assert.assertEquals(CardChecks.deliveryVerdict("Phone\nFREE delivery Tue, 8 Dec\nOr fastest delivery Tomorrow 8 am - 12 pm", tomorrow), Verdict.FITS);
	}

	@Test
	public void deliveryVerdictCardWithNoDeliveryLineIsNotJudged() {
		java.util.Set<String> tomorrow = new java.util.HashSet<>(Arrays.asList("Today", "Tomorrow", "7 Dec"));
		Assert.assertEquals(CardChecks.deliveryVerdict("Phone\nCurrently unavailable.", tomorrow), Verdict.NO_VALUE);
		Assert.assertEquals(CardChecks.deliveryVerdict("", tomorrow), Verdict.NO_VALUE);
	}

	// An allowed "3 Dec" must not be found inside "13 Dec" (a substring match would be a false pass).
	@Test
	public void deliveryVerdictDateIsMatchedAsAWholeWord() {
		java.util.Set<String> allowed = new java.util.HashSet<>(Arrays.asList("Today", "3 Dec", "Tomorrow", "4 Dec"));
		Assert.assertEquals(CardChecks.deliveryVerdict("Phone\nFREE delivery Sun, 13 Dec", allowed), Verdict.DOES_NOT_FIT);
		Assert.assertEquals(CardChecks.deliveryVerdict("Phone\nFREE delivery Thu, 3 Dec", allowed), Verdict.FITS);
	}

	// Card text has no space between its blocks: "TodayAdd to cart". A capital letter after the part is fine (same-day delivery is real).
	@Test
	public void deliveryVerdictAcceptsAPartFollowedByACapitalLetter() {
		java.util.Set<String> today = new java.util.HashSet<>(Arrays.asList("Today", "20 Dec"));
		Assert.assertEquals(CardChecks.deliveryVerdict("FREE delivery Sun, 20 DecOr fastest delivery TodayAdd to cart", today), Verdict.FITS);
	}

	// A lowercase letter or a digit after the part is a different word or date.
	@Test
	public void deliveryVerdictRejectsAPartFollowedByALetterOrDigit() {
		Assert.assertEquals(CardChecks.deliveryVerdict("FREE delivery Sun, 20 December", java.util.Collections.singleton("20 Dec")), Verdict.DOES_NOT_FIT);
		Assert.assertEquals(CardChecks.deliveryVerdict("FREE delivery Tomorrows", java.util.Collections.singleton("Tomorrow")), Verdict.DOES_NOT_FIT);
		Assert.assertEquals(CardChecks.deliveryVerdict("FREE delivery 12 Dec2", java.util.Collections.singleton("12 Dec")), Verdict.DOES_NOT_FIT);
	}

	// Card #50, Motorola G06 Power: a second "Get it faster" offer has its own M.R.P.; the first offer's M.R.P. goes with the main price.
	@Test
	public void firstMrpTakesTheFirstOffer() {
		String twoOffers = "Motorola G06 Power 3.8 (427) One-time purchase ₹12,299 M.R.P: ₹19,999 (39% off) FREE delivery 21 - 22 Dec Get it faster ₹12,989 M.R.P: ₹13,999 (7% off)";
		Assert.assertEquals(CardChecks.firstMrp(twoOffers), "₹19,999");
	}

	// Card #27: a unit price "(₹49,900/100 g)" comes before the real M.R.P. and has no "M.R.P:" in front of it.
	@Test
	public void firstMrpSkipsAUnitPrice() {
		Assert.assertEquals(CardChecks.firstMrp("Cable ₹499 (₹49,900/100 g) M.R.P: ₹1,299 (62% off)"), "₹1,299");
		Assert.assertEquals(CardChecks.firstMrp("Echo Dot ₹4,999 FREE delivery"), "");
		Assert.assertEquals(CardChecks.firstMrp(null), "");
	}
}
