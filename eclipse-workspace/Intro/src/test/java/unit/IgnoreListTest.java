package test.java.unit;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.testng.Assert;
import org.testng.annotations.Test;

import main.java.amazonfilterapplicatione2e.fileReader.TestInputs;
import main.java.amazonfilterapplicatione2e.utilities.CardChecks;
import main.java.amazonfilterapplicatione2e.utilities.IgnoreList;
import main.java.amazonfilterapplicatione2e.utilities.IgnoreList.Entry;

// Unit tests for the ignore list and its data file (data/ignoredOptions.json): no browser, no Amazon.
public class IgnoreListTest {

	private static final String SAMPLE = "{ \"_about\": \"a comment\", \"Brands\": [ { \"option\": \"Redmi\", \"terms\": [\"Mobile\"], \"why\": \"one card\" },"
			+ " { \"option\": \"KEF\", \"why\": \"every term\" } ], \"Seller\": [], \"Display Type\": \"not an array\" }";

	@Test
	public void sameNameTreatsWhiteSpaceAsOneSpaceAndIgnoresCase() {
		Assert.assertTrue(IgnoreList.sameName("  Audio\u00A0Technica ", "audio-technica".replace("-", " ")));
		Assert.assertTrue(IgnoreList.sameName("Bowers \t &  Wilkins", "bowers & wilkins"));
		Assert.assertTrue(IgnoreList.sameName("a\u00A0\u00A0b", "A B"));
		Assert.assertFalse(IgnoreList.sameName("oled", "amoled"));
	}

	@Test
	public void entriesForRespectsTheTermsAndTheCaseOfTheTerm() {
		Map<String, List<Entry>> file = IgnoreList.parse(SAMPLE);
		Assert.assertEquals(IgnoreList.entriesFor(file, "Brands", "Mobile").size(), 2);
		Assert.assertEquals(IgnoreList.entriesFor(file, "Brands", "mobile").size(), 2);
		List<Entry> laptop = IgnoreList.entriesFor(file, "Brands", "Laptop");
		Assert.assertEquals(laptop.size(), 1);          // only KEF: no terms = every term
		Assert.assertTrue(IgnoreList.isIgnored(laptop, " kef "));
		Assert.assertFalse(IgnoreList.isIgnored(laptop, "Redmi"));
		Assert.assertEquals(IgnoreList.reasonOf(laptop, "KEF"), "every term");
		Assert.assertEquals(IgnoreList.reasonOf(laptop, "Redmi"), "");
	}

	@Test
	public void aMissingCheckOrOneThatIsNotAnArrayGivesNoEntries() {
		Map<String, List<Entry>> file = IgnoreList.parse(SAMPLE);
		Assert.assertTrue(IgnoreList.entriesFor(file, "Discount", "Mobile").isEmpty());
		Assert.assertTrue(IgnoreList.entriesFor(file, "Display Type", "Mobile").isEmpty());
		Assert.assertTrue(IgnoreList.entriesFor(file, "Seller", "Mobile").isEmpty());
		Assert.assertFalse(file.containsKey("_about"));
	}

	@Test
	public void namesListsTheOptionsOfTheEntries() {
		List<Entry> entries = IgnoreList.entriesFor(IgnoreList.parse(SAMPLE), "Brands", "Mobile");
		Assert.assertEquals(IgnoreList.names(entries), Arrays.asList("Redmi", "KEF"));
	}

	// ---- the real file ----

	@Test
	public void everyEntryOfTheRealFileHasAnOptionAndARealReason() {
		for (Map.Entry<String, List<Entry>> check : IgnoreList.load().entrySet()) {
			for (Entry entry : check.getValue()) {
				String where = check.getKey() + " / " + entry.option;
				Assert.assertTrue(entry.option != null && !entry.option.trim().isEmpty(), "an entry of " + check.getKey() + " has no option");
				Assert.assertTrue(entry.why != null && entry.why.trim().length() > 15, where + ": 'why' must give real evidence (more than 15 characters)");
				Assert.assertTrue(entry.terms != null, where + ": terms is null");
				for (String term : entry.terms) {
					Assert.assertTrue(TestInputs.searchTerms().contains(term), where + ": the term '" + term + "' is not in searchTerms.json");
				}
			}
		}
	}

	@Test
	public void noOptionIsListedTwiceForTheSameCheckAndSearchTerm() {
		Map<String, List<Entry>> file = IgnoreList.load();
		for (String check : file.keySet()) {
			for (String term : TestInputs.searchTerms()) {
				Set<String> seen = new HashSet<>();
				for (Entry entry : IgnoreList.entriesFor(file, check, term)) {
					Assert.assertTrue(seen.add(entry.option.trim().toLowerCase()), check + " / " + term + ": '" + entry.option + "' is listed twice");
				}
			}
		}
	}

	@Test
	public void everyKeyOfTheRealFileIsAKnownCheck() {
		Set<String> known = new HashSet<>(Arrays.asList(CardChecks.BRANDS.heading, CardChecks.CUSTOMER_REVIEWS.heading,
				CardChecks.FREE_DELIVERY.heading, CardChecks.DISCOUNT.heading, "Seller", "Display Type"));
		for (String check : IgnoreList.load().keySet()) {
			Assert.assertTrue(known.contains(check), "ignoredOptions.json has the key '" + check + "', which is no check name: " + known);
		}
	}
}
