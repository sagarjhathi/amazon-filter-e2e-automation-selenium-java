package main.java.amazonfilterapplicatione2e.utilities;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.testng.asserts.SoftAssert;

import com.google.gson.GsonBuilder;

import main.java.amazonfilterapplicatione2e.configManager.ConfigManager;
import main.java.amazonfilterapplicatione2e.flows.Card;
import main.java.amazonfilterapplicatione2e.flows.ProductPageFlows.BadgeFacts;
import main.java.amazonfilterapplicatione2e.flows.ProductPageFlows.RatingFacts;
import main.java.amazonfilterapplicatione2e.flows.ProductPageFlows.SellerFacts;
import main.java.amazonfilterapplicatione2e.logger.LoggerUtility;
import main.java.amazonfilterapplicatione2e.reporting.ReportManager;

// What the card tests compare and report. Nothing here opens a page: the flows read, this judges.
public class CardChecks {

	private static final Logger log = LoggerUtility.getLogger(CardChecks.class);

	// ---- Run settings (UtilData.properties, or -D on the command line) ----

	// A limit on the cards or product pages a check opens. A blank value, "all", or anything that is not a whole number from 1 up means
	// every card on the listing (Integer.MAX_VALUE); a whole number caps it, so an explicit -D value still wins. More page opens raise the
	// chance of Amazon 503 pages, so a smaller number is the way to a lighter run.
	public static int limitOf(String value) {
		if (value != null) {
			try {
				int number = Integer.parseInt(value.trim());
				if (number >= 1) {
					return number;
				}
			} catch (NumberFormatException e) {
				// "all", blank or text: every card
			}
		}
		return Integer.MAX_VALUE;
	}

	public static int sellerProducts() {
		return limitOf(ConfigManager.get("sellerProductsPerOption"));   // product pages opened per Seller option
	}

	public static int badgeProducts() {
		return limitOf(ConfigManager.get("badgeProducts"));             // per Top Brands / Pay on Delivery
	}

	public static int ratingProducts() {
		return limitOf(ConfigManager.get("ratingProducts"));            // for the rating check
	}


	// ---- How strict a check is (UtilData.properties, or -D on the command line). Nothing about strictness is fixed in the code. ----
	// Every check has a key: brands, customerReviews, freeDelivery, discount, price, selfCheck, cardRating, payOnDelivery, topBrand.

	// The share of judged cards that must fit, for one check. A missing key means 1.0: every judged card must fit.
	public static double thresholdFor(String key) {
		return ConfigManager.getDouble("cardChecks.threshold." + key, 1.0);
	}

	// Does a card that shows nothing for this check count as a failure? A missing key means no: the card is listed, not judged.
	public static boolean noValueIsFailure(String key) {
		return ConfigManager.getBoolean("cardChecks.noValueIsFailure." + key, false);
	}

	// What a check does when not one card could be judged: "fail" (the default) or "inconclusive" (a warning on the test, no failure).
	public static boolean nothingJudgedFails() {
		return !"inconclusive".equalsIgnoreCase(ConfigManager.get("cardChecks.nothingJudged", "fail").trim());
	}

	// How many points below the level of a Discount option a card may print and still fit. 0 means the card must show the level or more.
	public static int discountBufferPoints() {
		return ConfigManager.getInt("cardChecks.discount.bufferPoints", 0);
	}

	// A picture of each result card read (saved by CardFilterFlows next to the test's screenshots, in the folder cards/):
	//   "all" (default): every card read, up to cardChecks.cardPictures.maxPerTest per test;  "problems": only a card that shows no price or whose
	//   price, M.R.P. and printed discount do not agree;  "off": none. A picture shows what the card really looked like when a check disagrees with it.
	public static String cardPictures() {
		return ConfigManager.get("cardChecks.cardPictures", "all").trim().toLowerCase();
	}

	// The most card pictures one test saves (a safety limit: pictures are many, and they are published with the reports).
	public static int cardPicturesMaxPerTest() {
		return ConfigManager.getInt("cardChecks.cardPictures.maxPerTest", 40);
	}

	// What is missing, in words, when a card with no value is turned into a failure (used in the failure message).
	private static final Map<String, String> MISSING = new LinkedHashMap<>();
	static {
		MISSING.put("brands", "the card shows no title");
		MISSING.put("customerReviews", "the card shows no rating");
		MISSING.put("freeDelivery", "the card shows no delivery line");
		MISSING.put("discount", "the card prints no '(NN% off)' discount");
		MISSING.put("price", "the card shows no price");
		MISSING.put("selfCheck", "the card does not show all of price, M.R.P. and printed discount");
		MISSING.put("cardRating", "the card or its product page shows no rating");
		MISSING.put("payOnDelivery", "the product page could not be read or cannot ship to the chosen location");
		MISSING.put("topBrand", "the product page could not be read or cannot ship to the chosen location");
	}


	// ---- Verdicts ----

	// NO_VALUE: the page does not show what the rule needs, so it is listed, not judged (unless the check's noValueIsFailure is true).
	public enum Verdict { FITS, DOES_NOT_FIT, NO_VALUE }

	public static class Judged {
		public final String what;
		public final Verdict verdict;

		public Judged(String what, Verdict verdict) {
			this.what = what;
			this.verdict = verdict;
		}
	}


	// ---- Reading numbers and names ----

	// The first number in a text: "₹26,000" is 26000, "(44% off)" is 44, "4.1 out of 5 stars" is 4.1, "4 Stars & Up" is 4. NaN when there is none.
	public static double firstNumber(String text) {
		if (text == null) {
			return Double.NaN;
		}
		Matcher number = Pattern.compile("\\d[\\d,]*\\.?\\d*").matcher(text);
		return number.find() ? Double.parseDouble(number.group().replace(",", "")) : Double.NaN;
	}

	private static final Pattern PRICE = Pattern.compile("₹\\s?[\\d,]+(?:\\.\\d+)?");
	// What may follow the main price: any unit prices in brackets, then "M.R.P:" and its amount.
	private static final Pattern MRP_RIGHT_AFTER = Pattern.compile("^\\s*(?:\\(₹[^)]*/[^)]*\\)\\s*)*M\\.R\\.P:?\\s*(₹\\s?[\\d,]+(?:\\.\\d+)?)");

	// The M.R.P. of the MAIN offer of a card, read from the card text: "₹12,299 M.R.P: ₹19,999 (39% off) ... Get it faster ₹12,989 M.R.P: ₹13,999"
	// gives "₹19,999". The main price is the first price that is not an M.R.P. and not a unit price in brackets; its M.R.P. is the one that
	// comes right after it (a unit price such as "(₹49,900/100 g)" in between is skipped). A second offer's M.R.P. is never used: when the main
	// offer prints none, the result is "" (the card has no M.R.P.), even if a second offer has one. Same rule as the TypeScript twin (J7).
	public static String firstMrp(String cardText) {
		if (cardText == null) {
			return "";
		}
		Matcher price = PRICE.matcher(cardText);
		while (price.find()) {
			String before = cardText.substring(Math.max(0, price.start() - 12), price.start());
			if (before.matches("(?s).*(M\\.R\\.P:?\\s*|\\()$")) {
				continue;   // the price of an M.R.P., or the inside of a unit price: not the main price
			}
			Matcher mrp = MRP_RIGHT_AFTER.matcher(cardText.substring(price.end()));
			return mrp.find() ? mrp.group(1).replaceAll("\\s+", "") : "";
		}
		return "";
	}

	// A brand or seller name without the "..." Amazon puts at the end of a long one.
	public static String cleanName(String name) {
		return name.replaceAll("\\s*(\\.{3}|…)\\s*$", "").replaceAll("\\s+", " ").trim();
	}

	// The two seller names only have to start the same way, whichever is shorter ("NEW TECH WORLD ..." is cut).
	public static boolean sameSeller(String pageSeller, String option) {
		String page = cleanName(pageSeller).toLowerCase();
		String wanted = cleanName(option).toLowerCase();
		return page.startsWith(wanted) || wanted.startsWith(page);
	}


	// ---- Filters checked on the cards: the rule of each says whether one card fits the option applied ----

	// One rule: what the filter promises about every card.
	public static class CardRule {
		public final String heading;
		public final String key;           // the name of this check in the settings (cardChecks.threshold.<key>)
		public final String description;
		private final java.util.function.BiFunction<String, Card, Verdict> rule;
		private final java.util.function.Function<Card, String> nameOf;   // how an item of this check is named in a failure message

		CardRule(String heading, String key, String description, java.util.function.BiFunction<String, Card, Verdict> rule) {
			this(heading, key, description, rule, card -> shorten(card.title, 50));
		}

		CardRule(String heading, String key, String description, java.util.function.BiFunction<String, Card, Verdict> rule,
				java.util.function.Function<Card, String> nameOf) {
			this.heading = heading;
			this.key = key;
			this.description = description;
			this.rule = rule;
			this.nameOf = nameOf;
		}

		public String itemName(Card card) {
			return nameOf.apply(card);
		}

		// Read from the settings each time, so a -D on the command line is always seen.
		public double threshold() {
			return thresholdFor(key);
		}

		public Verdict judge(String option, Card card) {
			return rule.apply(option, card);
		}
	}

	public static final CardRule BRANDS = new CardRule("Brands", "brands",
			"the brand, or a known alias of it, is a whole word of the card's title",
			(option, card) -> card.title.isEmpty() ? Verdict.NO_VALUE : BrandMatcher.titleHasBrand(option, card.title) ? Verdict.FITS : Verdict.DOES_NOT_FIT);

	public static final CardRule CUSTOMER_REVIEWS = new CardRule("Customer Reviews", "customerReviews",
			"the card's rating is at least the option's stars",
			(option, card) -> card.rating.isEmpty() ? Verdict.NO_VALUE : firstNumber(card.rating) >= firstNumber(option) ? Verdict.FITS : Verdict.DOES_NOT_FIT,
				// "title (rating text)", so a failure shows why; this filter only (J4)
				card -> shorten(card.title, 50) + " (" + (card.rating.isEmpty() ? "no rating" : card.rating) + ")");

	public static final CardRule FREE_DELIVERY = new CardRule("Eligible for Free Delivery", "freeDelivery",
			"the card prints a \"FREE delivery\" line",
			(option, card) -> card.delivery.isEmpty() ? Verdict.NO_VALUE : card.delivery.toLowerCase().contains("free delivery") ? Verdict.FITS : Verdict.DOES_NOT_FIT);

	// A simple check on the discount the card PRINTS next to its price, "(44% off)" (Card.discount). Other "% off" text on a card (coupons, bank
	// offers, deal badges) is not the discount of the product and is not looked at. Amazon's own basis for "60% Off or more" is not on the page, so
	// the card is not recalculated: the printed percent is compared with the level (cardChecks.discount.bufferPoints allows some points below it;
	// 0 by default). Decisions D51 and D54.
	public static final CardRule DISCOUNT = new CardRule("Discount", "discount",
			"the discount printed on the card, \"(NN% off)\", is the option's level or more",
			(option, card) -> card.discount.isEmpty() ? Verdict.NO_VALUE
					: firstNumber(card.discount) >= firstNumber(option) - discountBufferPoints() ? Verdict.FITS : Verdict.DOES_NOT_FIT);

	// A delivery filter (Get It Today / by Tomorrow / in 2 Days, Eligible for Free Delivery) judged on ONE result card's text.
	// allowedParts are the words or dates the option accepts (for example "Tomorrow", "7 Dec"). A card that prints no delivery line at all
	// (no "delivery" and no "get it by", for example "Currently unavailable") is NO_VALUE: listed, not judged. A card that prints one
	// but none of the allowed parts does NOT fit (for example only "FREE delivery Tue, 8 Dec" under "Get It by Tomorrow").
	public static Verdict deliveryVerdict(String cardText, java.util.Set<String> allowedParts) {
		String lower = cardText == null ? "" : cardText.toLowerCase();
		if (!lower.contains("delivery") && !lower.contains("get it by")) {
			return Verdict.NO_VALUE;
		}
		for (String part : allowedParts) {
			if (hasWholePart(cardText, part)) {
				return Verdict.FITS;
			}
		}
		return Verdict.DOES_NOT_FIT;
	}

	// True when the part stands alone in the text: "3 Dec" is not found inside "13 Dec", and "Today" not inside "Todays".
	// A capital letter may follow the part, because the blocks of a card come with no space between them
	// ("...delivery TodayAdd to cart"); a lowercase letter or a digit may not ("Tomorrows", "12 Dec2"). The text is used as it is (not lower-cased).
	private static boolean hasWholePart(String text, String part) {
		return java.util.regex.Pattern.compile("(?<!\\w)" + java.util.regex.Pattern.quote(part) + "(?![a-z0-9])").matcher(text).find();
	}

	// The price of the card is inside the range. A side that is open (null) has no limit.
	public static Judged priceVerdict(Card card, Double min, Double max) {
		double price = firstNumber(card.price);
		String what = shorten(card.title, 40) + " " + card.price;
		if (Double.isNaN(price)) {
			return new Judged(what, Verdict.NO_VALUE);
		}
		boolean fits = (min == null || price >= min) && (max == null || price <= max);
		return new Judged(what, fits ? Verdict.FITS : Verdict.DOES_NOT_FIT);
	}

	// The card agrees with itself: (M.R.P. - price) / M.R.P. rounds to the printed percent. A card that does not print all three is not judged.
	public static Judged selfCheckVerdict(Card card) {
		double price = firstNumber(card.price);
		double mrp = firstNumber(card.mrp);
		double printed = firstNumber(card.discount);
		if (Double.isNaN(price) || Double.isNaN(mrp) || Double.isNaN(printed)) {
			return new Judged(shorten(card.title, 40), Verdict.NO_VALUE);
		}
		String what = shorten(card.title, 40) + " price " + price + ", M.R.P. " + mrp + ", printed " + printed + "% (as read: '" + card.price + "', '" + card.mrp + "', '" + card.discount + "')";
		boolean agrees = Math.abs(Math.round((mrp - price) / mrp * 100) - printed) <= 1;
		return new Judged(what, agrees ? Verdict.FITS : Verdict.DOES_NOT_FIT);
	}


	// ---- Facts checked on the product pages ----

	// The filter is applied, so the product page must show the label (Pay on Delivery, Top Brand). The exception is a page that says the
	// product cannot be shipped to the chosen location: it has no such label whatever the filter says, so it is not judged.
	public static Judged badgeVerdict(BadgeFacts product, String option) {
		String what = product.asin + " (" + option + ")";
		if (!product.problem.isEmpty() || (product.badge.isEmpty() && product.cannotShip)) {
			return new Judged(what, Verdict.NO_VALUE);
		}
		return new Judged(what, product.badge.isEmpty() ? Verdict.DOES_NOT_FIT : Verdict.FITS);
	}

	// The product is sold by the option's seller, in the buy box or in another offer.
	public static Judged sellerVerdict(SellerFacts product, String option) {
		boolean sold = (!product.seller.isEmpty() && sameSeller(product.seller, option))
				|| product.offerSellers.stream().anyMatch(seller -> sameSeller(seller, option));
		boolean noSeller = product.seller.isEmpty() && product.offerSellers.isEmpty();
		String what = product.asin + " (" + option + ", buy box '" + product.seller + "', offers " + product.offerSellers + (product.offersNote.isEmpty() ? "" : ", " + product.offersNote) + ")";
		// A seller that is not in the offers read says nothing when the offers list was cut short or could not be read.
		boolean offersUnknown = !sold && !product.offersComplete;
		Verdict verdict = !product.problem.isEmpty() || noSeller || offersUnknown ? Verdict.NO_VALUE : sold ? Verdict.FITS : Verdict.DOES_NOT_FIT;
		return new Judged(what, verdict);
	}

	// The Seller check of ONE option: the share of the pages read that are sold by the option's seller must reach cardChecks.threshold.seller
	// (1.0 by default: one page that was read and shows no matching seller fails the option). Pages that could not be read are not judged.
	// An option where no page could be judged fails too ("nothing could be judged", or only a note when cardChecks.nothingJudged=inconclusive):
	// before, it was left out and a run with 0 pages opened was green (B-76).
	public static ShareResult checkSeller(SoftAssert soft, String label, String option, List<Judged> verdicts) {
		// OLD (B-76), delete after the first CI run: an option where nothing was judged was left out here.
		// boolean anyJudged = verdicts.stream().anyMatch(item -> item.verdict != Verdict.NO_VALUE);
		// if (anyJudged) {
		//	checkShare(soft, label + " '" + option + "'", verdicts, "seller");
		// }
		return checkShare(soft, label + " '" + option + "'", verdicts, "seller");
	}

	// The rating on the card and on the product page: both print "N out of 5 stars", and a difference of one tenth is rounding.
	public static Judged ratingVerdict(RatingFacts product, String cardRatingText) {
		double cardRating = firstNumber(cardRatingText);
		double pageRating = firstNumber(product.rating);
		if (!product.problem.isEmpty() || Double.isNaN(cardRating) || Double.isNaN(pageRating)) {
			return new Judged(product.asin, Verdict.NO_VALUE);
		}
		String what = product.asin + " card " + cardRating + ", page " + pageRating;
		return new Judged(what, Math.abs(cardRating - pageRating) <= 0.1001 ? Verdict.FITS : Verdict.DOES_NOT_FIT);
	}


	// ---- Reporting and saving ----

	// What one checkShare found: items that fit, items judged (fits + do not fit), items with no value, and whether the share reached the threshold.
	// passed is false when nothing was judged (the check proved nothing).
	public record ShareResult(long fits, long judged, long noValue, boolean passed) { }

	// One option of a filter with what its check found, for the OPTIONS SUMMARY line.
	public record OptionRow(String option, ShareResult result) { }

	// The usual way to check: the check's key (see "How strict a check is") says the threshold and what a card with no value counts as.
	public static ShareResult checkShare(SoftAssert soft, String label, List<Judged> items, String key) {
		return checkShare(soft, label, applyNoValuePolicy(key, items), thresholdFor(key));
	}

	// When the check's noValueIsFailure is true, a card that shows nothing for the check does not fit: it becomes DOES_NOT_FIT, and the
	// failure message says what the card did not show. Otherwise the items are returned as they are.
	public static List<Judged> applyNoValuePolicy(String key, List<Judged> items) {
		if (!noValueIsFailure(key)) {
			return items;
		}
		String missing = MISSING.getOrDefault(key, "the page shows nothing to judge");
		return items.stream()
				.map(item -> item.verdict == Verdict.NO_VALUE ? new Judged(item.what + " [" + missing + "]", Verdict.DOES_NOT_FIT) : item)
				.collect(Collectors.toList());
	}

	// Counts the judged items and fails (softly, so every check of the test is reported) when the share that fits is under the threshold.
	// When nothing could be judged (no item at all, or every item shows no value) the check proves nothing: it fails, unless the setting
	// cardChecks.nothingJudged is "inconclusive", which only puts a warning on the test.
	public static ShareResult checkShare(SoftAssert soft, String label, List<Judged> items, double threshold) {
		long fits = items.stream().filter(item -> item.verdict == Verdict.FITS).count();
		List<String> misfits = items.stream().filter(item -> item.verdict == Verdict.DOES_NOT_FIT).map(item -> item.what).collect(Collectors.toList());
		List<String> unjudged = items.stream().filter(item -> item.verdict == Verdict.NO_VALUE).map(item -> item.what).collect(Collectors.toList());
		long judged = fits + misfits.size();

		String testName = ThreadContext.get("testName");
		log.info("[{}] CHECK {}: {} of {} judged fit (needs at least {}), {} show no value", testName, label, fits, judged, threshold, unjudged.size());
		if (!misfits.isEmpty()) {
			log.warn("[{}] {}: do not fit: {}", testName, label, String.join(" | ", misfits));
		}
		if (!unjudged.isEmpty()) {
			String first = String.join(" | ", unjudged.subList(0, Math.min(10, unjudged.size())));
			log.info("[{}] {}: not judged (no value): {}{}", testName, label, first, unjudged.size() > 10 ? " | ... and " + (unjudged.size() - 10) + " more" : "");
		}

		if (judged == 0) {
			String message = label + ": nothing could be judged (" + items.size() + " item(s), " + unjudged.size() + " show no value)";
			if (nothingJudgedFails()) {
				log.warn("[{}] {}: nothing could be judged, so the check fails (cardChecks.nothingJudged=fail)", testName, label);
				soft.fail(message);
			} else {
				log.warn("[{}] {}: nothing could be judged, so the check is marked inconclusive (cardChecks.nothingJudged=inconclusive)", testName, label);
				markInconclusive(message);
			}
			return new ShareResult(fits, judged, unjudged.size(), false);
		}
		boolean passed = (double) fits / judged >= threshold;
		soft.assertTrue(passed,
				label + ": the share that fits must be at least " + threshold + ". Not fitting: " + String.join(" | ", misfits));
		return new ShareResult(fits, judged, unjudged.size(), passed);
	}

	// The one line at the end of a test that reads options: what passed, what failed, and what was left out, so a CI log shows it at once.
	// Pure (no log, no browser). rows = one per option judged; ignored / notApplied / dropped are names (or "name (reason)").
	public static String optionsSummary(String label, List<OptionRow> rows, List<String> ignored, List<String> notApplied, List<String> dropped) {
		List<String> failed = rows.stream().filter(row -> !row.result().passed())
				.map(row -> row.option() + " (" + row.result().fits() + " of " + row.result().judged() + ")").collect(Collectors.toList());
		long passed = rows.size() - failed.size();
		return "OPTIONS SUMMARY " + label + ": " + rows.size() + " option(s) judged, " + passed + " passed, " + failed.size() + " failed"
				+ (failed.isEmpty() ? "" : " [" + String.join(" | ", failed) + "]")
				+ "; ignored by the list: " + joinOrNone(ignored)
				+ "; not applied: " + joinOrNone(notApplied)
				+ "; dropped (no longer listed): " + joinOrNone(dropped);
	}

	public static String joinOrNone(List<String> names) {
		return names == null || names.isEmpty() ? "none" : String.join(" | ", names);
	}

	public static void logOptionsSummary(String label, List<OptionRow> rows, List<String> ignored, List<String> notApplied, List<String> dropped) {
		log.info("[{}] {}", ThreadContext.get("testName"), optionsSummary(label, rows, ignored, notApplied, dropped));
	}

	// A check that could not be made is shown on the test in the report as a warning, and is neither a pass nor a failure.
	public static void markInconclusive(String description) {
		log.warn("[{}] INCONCLUSIVE {}", ThreadContext.get("testName"), description);
		if (ReportManager.getTest() != null) {
			ReportManager.getTest().warning("inconclusive: " + description);
		}
	}

	// Saves what was read as collected/<search term>__<name>.json, before any check, so it is kept even when a check fails.
	public static void saveCollected(String searchTerm, String name, Object data) {
		String folder = ConfigManager.get("collectDir");
		File dir = new File(folder == null || folder.isBlank() ? "collected" : folder);
		File file = new File(dir, searchTerm + "__" + name.replaceAll("\\s+", "_") + ".json");
		Map<String, Object> content = new LinkedHashMap<>();
		content.put("searchTerm", searchTerm);
		content.put("name", name);
		content.put("collectedAt", Instant.now().toString());
		content.put("data", data);
		dir.mkdirs();
		try (FileWriter writer = new FileWriter(file)) {
			new GsonBuilder().setPrettyPrinting().create().toJson(content, writer);
			log.info("[{}] Saved what was read to {}", ThreadContext.get("testName"), file.getPath());
		} catch (IOException e) {
			log.warn("[{}] Could not save what was read to {}: {}", ThreadContext.get("testName"), file.getPath(), e.getMessage());
		}
	}

	// The result of one Seller option goes to the log: how many products are sold by that seller, and which are not (checkSeller judges it).
	public static void logSellerResult(String label, String option, List<Judged> judged) {
		long fits = judged.stream().filter(item -> item.verdict == Verdict.FITS).count();
		long other = judged.stream().filter(item -> item.verdict == Verdict.DOES_NOT_FIT).count();
		long unread = judged.stream().filter(item -> item.verdict == Verdict.NO_VALUE).count();
		String testName = ThreadContext.get("testName");
		log.info("[{}] CHECK {} '{}': {} of {} product(s) sold by that seller, {} sold by another, {} unread or with no seller (not judged)",
				testName, label, option, fits, judged.size(), other, unread);
		List<String> different = judged.stream().filter(item -> item.verdict == Verdict.DOES_NOT_FIT).map(item -> item.what).collect(Collectors.toList());
		if (!different.isEmpty()) {
			log.warn("[{}] {} '{}': seller mismatch: {}", testName, label, option, String.join(" | ", different));
		}
	}

	// One line per Seller test: how the pages read split into judged and not judged, and why. The reasons are told apart because "not judged"
	// alone hides whether the reader or Amazon is the cause: a panel cut short or not read points at the reader, no seller at the page.
	public static void logSellerSummary(String label, List<SellerFacts> products) {
		long pageNotRead = products.stream().filter(p -> !p.problem.isEmpty()).count();
		long noSeller = products.stream().filter(p -> p.problem.isEmpty() && p.seller.isEmpty() && p.offerSellers.isEmpty()).count();
		long cutShort = products.stream().filter(p -> p.problem.isEmpty() && p.offersNote.startsWith("cut short")).count();
		long panelNotRead = products.stream().filter(p -> p.problem.isEmpty() && p.offersNote.equals("panel not read")).count();
		log.info("[{}] SELLER SUMMARY {}: {} page(s) opened; sellers of all offers read for {}; not judged: {} offers cut short, {} offers panel not read, {} page not read, {} no seller shown",
				ThreadContext.get("testName"), label, products.size(), products.stream().filter(p -> !p.offerSellers.isEmpty()).count(), cutShort, panelNotRead, pageNotRead, noSeller);
	}

	// Says in the test's log which rule the test applies, so the rest of the log can be read against it.
	public static void logRule(String rule) {
		log.info("[{}] ==================== RULE: {} ====================", ThreadContext.get("testName"), rule);
	}


	// ---- Small helpers ----

	private static String shorten(String text, int max) {
		return text.length() > max ? text.substring(0, max) : text;
	}

}
