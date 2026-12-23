package test.java.unit;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.Test;

import main.java.amazonfilterapplicatione2e.utilities.BrandMatcher;
import main.java.amazonfilterapplicatione2e.utilities.FilterMatcher;
import main.java.amazonfilterapplicatione2e.utilities.FilterMatcher.Status;

// Unit tests: no browser, no Amazon. Plain strings go in, an answer comes out.
// Run:  mvn test -Dsurefire.suiteXmlFiles=src/test/runners/UnitTests.xml
public class FilterMatcherTest {

	// A spec table is one line per row: "<label> <value>".
	private static Status range(String filter, String label, String value) {
		return FilterMatcher.rangeMatch(filter, new String[] { label }, label + " " + value, "").status;
	}

	// ---------------------------------------------------------------------------------------------
	// RANGES AND UNITS
	// ---------------------------------------------------------------------------------------------

	@Test
	public void upToRange() {
		assertEquals(range("up to 6.9 h", "battery life", "5 h"), Status.MATCH);
		assertEquals(range("up to 6.9 h", "battery life", "8 h"), Status.MISMATCH);
	}

	@Test
	public void fromToRange() {
		assertEquals(range("7 to 7.9 h", "battery life", "7.5 hours"), Status.MATCH);
		assertEquals(range("7 to 7.9 h", "battery life", "9 hours"), Status.MISMATCH);
	}

	@Test
	public void andAboveRange() {
		assertEquals(range("9 h & above", "battery life", "10 hours"), Status.MATCH);
		assertEquals(range("9 h & above", "battery life", "6 hours"), Status.MISMATCH);
	}

	@Test
	public void lessThanRange() {
		assertEquals(range("less than 0.99 ghz", "processor speed", "800 mhz"), Status.MATCH);   // 800 mhz = 0.8 ghz
		assertEquals(range("less than 0.99 ghz", "processor speed", "2.2 ghz"), Status.MISMATCH);
	}

	@Test
	public void thousandsCommasAreRemoved() {
		assertEquals(range("3,000 to 3,999 mah", "battery capacity", "3500 mah"), Status.MATCH);
		assertEquals(range("up to 2,999 mah", "battery capacity", "6300 mah"), Status.MISMATCH);
	}

	@Test
	public void unitsAreConverted() {
		assertEquals(range("up to 512 gb", "memory storage capacity", "1 tb"), Status.MISMATCH);   // 1 tb = 1024 gb
		assertEquals(range("1 - 1.49 ghz", "processor speed", "1200 mhz"), Status.MATCH);
		assertEquals(range("up to 6.9 h", "battery life", "90 min"), Status.MATCH);                // 90 min = 1.5 h
		assertEquals(range("up to 34 cm", "screen size", "11.6 inches"), Status.MATCH);            // 29.5 cm
	}

	// Decision recorded on purpose: the bucket "35 to 39 cm" does NOT take a 39.6 cm (15.6 inch) laptop.
	@Test
	public void bucketUpperEndIsNotRounded() {
		assertEquals(range("35 to 39 cm", "screen size", "15.6 inches"), Status.MISMATCH);
	}

	@Test
	public void noRowMeansUnknown() {
		Status status = FilterMatcher.rangeMatch("up to 6.9 h", new String[] { "battery life" }, "brand x\nscreen size 6 inches", "").status;
		assertEquals(status, Status.UNKNOWN);
	}

	// A bare number is ignored whenever any number in the row has a unit ("dimensity 7300" must not count as 7300).
	@Test
	public void bareNumbersAreIgnoredWhenAnotherNumberHasAUnit() {
		assertEquals(range("less than 0.99 ghz", "processor speed", "dimensity 7300 2.5 ghz"), Status.MISMATCH);
		assertEquals(range("2 - 2.9 ghz", "processor speed", "dimensity 7300 2.5 ghz"), Status.MATCH);
	}

	@Test
	public void filterThatIsNotARangeNeedsTheWholeWordInTheRow() {
		assertEquals(range("4 gb", "memory storage capacity", "4 gb"), Status.MATCH);
		assertEquals(range("4 gb", "memory storage capacity", "64 gb"), Status.MISMATCH);   // "4 gb" is not inside "64 gb"
	}

	// ---------------------------------------------------------------------------------------------
	// CAMERA (MP): every number in the row counts, any one in range passes
	// ---------------------------------------------------------------------------------------------

	@Test
	public void cameraRowWithOneValuePerCamera() {
		assertEquals(range("4 - 7.9 mp", "rear camera", "12, 5, 50 mp"), Status.MATCH);        // the 5
		assertEquals(range("8 - 11.9 mp", "rear camera", "50, 8, 2, 2 mp"), Status.MATCH);     // the 8
		assertEquals(range("up to 3.9 mp", "rear camera", "12, 5, 50 mp"), Status.MISMATCH);   // none is 3.9 or less
	}

	// Known accepted risk, written down as a test so it is not forgotten: the 2.0 (an aperture) counts.
	@Test
	public void cameraAcceptedRiskAperture() {
		assertEquals(range("up to 3.9 mp", "rear camera", "2.0 50.0 mp"), Status.MATCH);
	}

	// ---------------------------------------------------------------------------------------------
	// WHOLE WORDS (display type)
	// ---------------------------------------------------------------------------------------------

	private static Status displayType(String filter, String title, String keyFeatures) {
		return FilterMatcher.displayTypeMatch(filter, title, keyFeatures, "", "").status;
	}

	@Test
	public void displayTypeUsesWholeWords() {
		assertEquals(displayType("led", "tv", "display type led, ips"), Status.MATCH);
		assertEquals(displayType("led", "tv", "display type controlled"), Status.MISMATCH);   // "led" is not in "controlled"
		assertEquals(displayType("oled", "tv", "display type pmoled"), Status.MISMATCH);      // "oled" is not in "pmoled" (the whole-word rule; it was "amoled" before D68)
		assertEquals(displayType("oled", "tv", "display type oled panel"), Status.MATCH);
	}

	// Decision D68: AMOLED is a kind of OLED, so an AMOLED row fits the filter "oled". Not the other way round: a row with only "OLED" cannot
	// prove an active-matrix panel, so "amoled" still needs its own word. An AMOLED row fits no LCD-type filter.
	@Test
	public void anAmoledRowFitsOledButAnOledRowDoesNotFitAmoled() {
		assertEquals(displayType("oled", "tv", "display type amoled"), Status.MATCH);
		assertEquals(displayType("oled", "tv", "display type super amoled"), Status.MATCH);
		assertEquals(displayType("oled", "tv", "display type dynamic amoled 2x"), Status.MATCH);
		assertEquals(displayType("oled", "tv", "display type pmoled"), Status.MISMATCH);
		assertEquals(displayType("amoled", "tv", "display type oled"), Status.MISMATCH);
		assertEquals(displayType("amoled", "tv", "display type super amoled, 120hz"), Status.MATCH);
		assertEquals(displayType("lcd", "tv", "display type amoled"), Status.MISMATCH);
		assertEquals(displayType("led", "tv", "display type amoled"), Status.MISMATCH);
		assertEquals(displayType("ips", "tv", "display type amoled"), Status.MISMATCH);
		assertEquals(displayType("tft", "tv", "display type amoled"), Status.MISMATCH);
	}

	// Decision D52 (amended for IPS and LED, D60): the Display Type row is the only source. IPS and LED are kinds of LCD, so a row that says
	// "lcd" fits them; the other direction ("lcd" against a row that says only "led") and every other word stay a mismatch.
	@Test
	public void ipsAndLedFitAnLcdRowButNotTheOtherWayRound() {
		assertEquals(displayType("led", "tv", "display type lcd"), Status.MATCH);
		assertEquals(displayType("ips", "tv", "display type lcd"), Status.MATCH);
		assertEquals(displayType("oled", "tv", "display type lcd"), Status.MISMATCH);
		assertEquals(displayType("amoled", "tv", "display type lcd"), Status.MISMATCH);
		assertEquals(displayType("ips", "tv", "display type oled"), Status.MISMATCH);
		assertEquals(displayType("lcd", "tv", "display type led"), Status.MISMATCH);   // this direction stays
		assertEquals(displayType("led", "tv", "display type oled"), Status.MISMATCH);
		assertEquals(displayType("lcd", "tv", "display type lcd"), Status.MATCH);
	}

	@Test
	public void theTitleDoesNotOverrideTheRow() {
		FilterMatcher.MatchResult result = FilterMatcher.displayTypeMatch("oled", "laptop 16 wuxga oled", "display type lcd", "", "");
		assertEquals(result.status, Status.MISMATCH);   // the row says lcd: the title is not a source
		assertEquals(result.rowValue, "lcd");
	}

	@Test
	public void displayTypeWithoutARowIsNotJudged() {
		assertEquals(displayType("lcd", "lenovo tab with lcd display", "brand lenovo"), Status.UNKNOWN);   // the title says lcd, but it is not a source
		assertEquals(displayType("lcd", "lenovo tab", "brand lenovo"), Status.UNKNOWN);
	}

	// ---------------------------------------------------------------------------------------------
	// BRANDS AND ALIASES
	// ---------------------------------------------------------------------------------------------

	@Test
	public void brandMustBeAWholeWord() {
		assertTrue(BrandMatcher.titleHasBrand("Samsung", "Samsung Galaxy M07 (Black)"));
		assertFalse(BrandMatcher.titleHasBrand("mi", "Philips Mixer Grinder"));   // "mi" is not inside "Mixer"
	}

	@Test
	public void newAliasesFitTheirBrand() {
		assertTrue(BrandMatcher.titleHasBrand("Audio-Technica", "Audio Technica ATH-EQ300M"));
		assertTrue(BrandMatcher.titleHasBrand("Bowers & Wilkins", "Zeppelin Pro Solar Gold"));
		assertTrue(BrandMatcher.titleHasBrand("Itel", "Zeno 100 Lite"));
		assertFalse(BrandMatcher.titleHasBrand("Itel", "Samsung Galaxy"));
	}

	@Test
	public void productLineAliasesFitOnlyTheirBrand() {
		assertTrue(BrandMatcher.titleHasBrand("LG", "XBOOM Go Portable Bluetooth Speaker"));
		assertTrue(BrandMatcher.titleHasBrand("Ultimate Ears", "Logitech UE WONDERBOOM Portable Speaker"));
		assertTrue(BrandMatcher.titleHasBrand("Creative", "Sound BlasterX G6, Gaming USB DAC"));
		assertFalse(BrandMatcher.titleHasBrand("LG", "JBL Go 4 Portable Speaker"));
		assertFalse(BrandMatcher.titleHasBrand("Ultimate Ears", "Logitech Z313 Speaker System"));
		assertFalse(BrandMatcher.titleHasBrand("Creative", "Cosmic Byte Blazar Headset"));
		assertFalse(BrandMatcher.titleHasBrand("Sony", "XBOOM Go Portable Bluetooth Speaker"));
	}

	@Test
	public void aliasesPassTheirOwnBrand() {
		assertTrue(BrandMatcher.titleHasBrand("Motorola", "moto g37 5G"));
		assertTrue(BrandMatcher.titleHasBrand("Apple", "iPhone 17 Pro 512 GB"));
		assertTrue(BrandMatcher.titleHasBrand("Xiaomi", "Redmi 15C 5G"));
		assertTrue(BrandMatcher.titleHasBrand("Xiaomi", "POCO C85x 5G"));
		assertTrue(BrandMatcher.titleHasBrand("Mi", "Redmi Note 15"));
		assertTrue(BrandMatcher.titleHasBrand("Jio", "JioBharat V4 4G keypad phone"));
		assertTrue(BrandMatcher.titleHasBrand("Creative", "Sound Blaster X5"));
		assertTrue(BrandMatcher.titleHasBrand("ANT Esports", "Ant Mouse Pad"));   // the "ant" alias is back
		assertTrue(BrandMatcher.titleHasBrand("ANT Esports", "ANT Esports GM320 Mouse"));   // the brand name itself still passes
	}

	// Owner decision 2026-12-19 (amends D5): common words are aliases too, to keep both projects equal. A longer word is still no fit.
	@Test
	public void commonWordAliasesFitAndLongerWordsDoNot() {
		String[][] fits = { { "Plantronics", "Poly Voyager 4220" }, { "Plantronics", "HP RIG 500 Pro" }, { "Xiaomi", "Mi Band 8" },
				{ "Amazon", "Echo Dot 5th Gen" }, { "Amazon", "Fire Boltt" }, { "Lenovo", "Yoga Slim 7" }, { "Lenovo", "Legion 5" },
				{ "HP", "OMEN 16" }, { "HP", "Envy x360" }, { "HP", "Spectre x360" }, { "Acer", "Aspire 7" }, { "Acer", "Nitro V" },
				{ "Acer", "Swift Go 14" }, { "Microsoft", "Surface Pro 11" }, { "Leaf Studios", "Leaf Bass Headphones" }, { "Black Zone", "Blackzone Mouse" } };
		for (String[] pair : fits) {
			assertTrue(BrandMatcher.titleHasBrand(pair[0], pair[1]), pair[0] + " should fit \"" + pair[1] + "\"");
		}
		String[][] noFit = { { "Plantronics", "Polygon Headset" }, { "Plantronics", "Rigid Stand" }, { "Xiaomi", "Mixer Grinder" },
				{ "Amazon", "Echoes of Light" }, { "Amazon", "Fireplace Heater" }, { "Lenovo", "Yogal Mat" }, { "Lenovo", "Legions Poster" },
				{ "HP", "Omens Book" }, { "HP", "Envys Toy" }, { "HP", "Spectres Game" }, { "Acer", "Aspired Mouse" }, { "Acer", "Nitros Pump" },
				{ "Acer", "Swifts Bird" }, { "Microsoft", "Surfaces Cleaner" }, { "Leaf Studios", "Leafy Salad Bowl" }, { "Black Zone", "Blackzones Mouse" } };
		for (String[] pair : noFit) {
			assertFalse(BrandMatcher.titleHasBrand(pair[0], pair[1]), pair[0] + " should not fit \"" + pair[1] + "\"");
		}
	}

	// An alias is looked up only in the brand's own list, so it cannot let another brand's product pass.
	@Test
	public void aliasesDoNotLeakToOtherBrands() {
		assertFalse(BrandMatcher.titleHasBrand("Samsung", "Redmi Note 15"));
		assertFalse(BrandMatcher.titleHasBrand("Oppo", "iPhone 15"));
	}

	// Amazon's typos are NOT aliased on purpose: an alias for a typo would hide wrong data.
	@Test
	public void typosAreNotAliased() {
		assertFalse(BrandMatcher.titleHasBrand("Xiaomi", "Radmi Note 15"));
	}

	// Aliases added from the TypeScript project (names that titles use instead of the brand).
	@Test
	public void newAliasesPassTheirOwnBrand() {
		assertTrue(BrandMatcher.titleHasBrand("JIO", "JioBharat B2 4G Keypad Phone"));
		assertTrue(BrandMatcher.titleHasBrand("Polk Audio", "POLK DB652 DB+ 6.5\""));
		assertTrue(BrandMatcher.titleHasBrand("Apple", "iPad 10th Gen"));
		assertTrue(BrandMatcher.titleHasBrand("Samsung", "Galaxy A56 5G"));
		assertTrue(BrandMatcher.titleHasBrand("Dell", "Dell Inspiron 15"));
		assertTrue(BrandMatcher.titleHasBrand("Amazon", "Fire TV Stick 4K Max"));
	}

	// An alias is looked up only in its own brand's list, so it cannot let another brand's product pass.
	@Test
	public void newAliasesDoNotLeakToOtherBrands() {
		assertFalse(BrandMatcher.titleHasBrand("Samsung", "Redmi Note 15"));
		assertFalse(BrandMatcher.titleHasBrand("Lenovo", "Dell Inspiron 15"));
		// "fire" IS an alias of Amazon since the owner decision of 2026-12-19, so "Fire-Boltt" now fits Amazon: a false fit that is accepted.
		assertTrue(BrandMatcher.titleHasBrand("Amazon", "Fire-Boltt Ninja Call Pro Smartwatch"));
	}
}
