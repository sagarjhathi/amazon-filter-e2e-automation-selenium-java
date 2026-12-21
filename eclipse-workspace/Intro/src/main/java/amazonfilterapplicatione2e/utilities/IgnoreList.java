package main.java.amazonfilterapplicatione2e.utilities;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.apache.logging.log4j.Logger;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import main.java.amazonfilterapplicatione2e.configManager.ConfigManager;
import main.java.amazonfilterapplicatione2e.logger.LoggerUtility;
import main.java.amazonfilterapplicatione2e.reporting.ReportManager;

// The ignore list: filter options a check must not judge, because Amazon's page cannot tell the truth for them (a reseller label as a brand,
// a product whose Display Type row contradicts the filter, one stray accessory card in a brand). The data is data/ignoredOptions.json, one
// reason and the evidence per entry. An ignored option is not applied and not read; the flows take the names from here as "skipOptions".
// Nothing here opens a page. -DignoreList=off leaves nothing out, to see the real result of every option.
public class IgnoreList {

	private static final Logger log = LoggerUtility.getLogger(IgnoreList.class);
	private static final String FILE = "data/ignoredOptions.json";

	// One entry of the file. terms empty = every search term.
	public static class Entry {
		public String option = "";
		public List<String> terms = new ArrayList<>();
		public String why = "";
	}

	// The same name: trimmed, any run of white space (the no-break space too: Java's \s does not match it) as one space, case ignored.
	public static boolean sameName(String a, String b) {
		return normalise(a).equalsIgnoreCase(normalise(b));
	}

	private static final Pattern WHITE_SPACE = Pattern.compile("[\\s\\u00A0]+");

	private static String normalise(String text) {
		return text == null ? "" : WHITE_SPACE.matcher(text).replaceAll(" ").trim();
	}

	// The whole file: check name -> entries. A key starting with "_" is a comment, and a value that is not an array is not a list: both are left out.
	public static Map<String, List<Entry>> load() {
		try (InputStream in = IgnoreList.class.getClassLoader().getResourceAsStream(FILE)) {
			if (in == null) {
				throw new IllegalStateException("File not found on the classpath: " + FILE);
			}
			return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
		} catch (IOException e) {
			throw new IllegalStateException("Could not read " + FILE, e);
		}
	}

	// The same, from the text of a file (the unit tests use it).
	public static Map<String, List<Entry>> parse(String json) {
		Map<String, List<Entry>> checks = new LinkedHashMap<>();
		Gson gson = new Gson();
		JsonObject top = JsonParser.parseString(json).getAsJsonObject();
		for (Map.Entry<String, JsonElement> check : top.entrySet()) {
			if (check.getKey().startsWith("_") || !check.getValue().isJsonArray()) {
				continue;
			}
			List<Entry> entries = new ArrayList<>();
			check.getValue().getAsJsonArray().forEach(item -> entries.add(gson.fromJson(item, Entry.class)));
			checks.put(check.getKey(), entries);
		}
		return checks;
	}

	// The entries of one check that apply to a search term: terms missing or empty = every term. A check not in the file has none.
	public static List<Entry> entriesFor(Map<String, List<Entry>> file, String check, String searchTerm) {
		List<Entry> found = new ArrayList<>();
		for (Entry entry : file.getOrDefault(check, new ArrayList<>())) {
			boolean everyTerm = entry.terms == null || entry.terms.isEmpty();
			if (everyTerm || entry.terms.stream().anyMatch(term -> sameName(term, searchTerm))) {
				found.add(entry);
			}
		}
		return found;
	}

	public static List<Entry> entriesFor(String check, String searchTerm) {
		return entriesFor(load(), check, searchTerm);
	}

	public static boolean isIgnored(List<Entry> entries, String option) {
		return entries.stream().anyMatch(entry -> sameName(entry.option, option));
	}

	// The reason an option is on the list ("" when it is not).
	public static String reasonOf(List<Entry> entries, String option) {
		return entries.stream().filter(entry -> sameName(entry.option, option)).map(entry -> entry.why).findFirst().orElse("");
	}

	// The option names of a list of entries, for the flows (skipOptions).
	public static List<String> names(List<Entry> entries) {
		return entries.stream().map(entry -> entry.option).collect(Collectors.toList());
	}

	// What a test calls first: reads the file, says in the log (and in the report) which options of this check are left out for this search term,
	// and returns them. -DignoreList=off: says so and returns nothing.
	public static List<Entry> ignoredFor(String check, String searchTerm) {
		if ("off".equalsIgnoreCase(ConfigManager.get("ignoreList", "on").trim())) {
			log.info("[IgnoreList] {} {}: ignoreList=off, no option is left out", searchTerm, check);
			return new ArrayList<>();
		}
		List<Entry> entries = entriesFor(check, searchTerm);
		for (Entry entry : entries) {
			log.info("[IgnoreList] {} {}: option '{}' is on the ignore list and will not be checked ({})", searchTerm, check, entry.option, entry.why);
			note("ignored-option", check + " '" + entry.option + "': " + entry.why);
		}
		return entries;
	}

	// Takes the skipped names out of the options asked for, for the flows. listed = every option the page shows; asked = listed, or the part
	// of it the test asked for. Returns the options to read (asked minus skipped, in order) and says in the log what was left out.
	// Never throws: a skip name that is not on the page is only logged.
	public static List<String> leaveOut(String testName, String filterName, List<String> listed, List<String> asked, List<String> skipOptions) {
		if (skipOptions == null || skipOptions.isEmpty()) {
			return asked;
		}
		List<String> chosen = new ArrayList<>();
		List<String> leftOut = new ArrayList<>();
		for (String name : asked) {
			if (skipOptions.stream().anyMatch(skip -> sameName(skip, name))) {
				leftOut.add(name);
			} else {
				chosen.add(name);
			}
		}
		if (!leftOut.isEmpty()) {
			log.info("[{}] '{}': {} option(s) left out by the ignore list: [{}]", testName, filterName, leftOut.size(), String.join(" | ", leftOut));
		}
		for (String skip : skipOptions) {
			if (listed.stream().noneMatch(name -> sameName(skip, name))) {
				log.info("[{}] '{}': the ignore list names '{}', which is not among this page's options", testName, filterName, skip);
			}
		}
		if (chosen.isEmpty() && !leftOut.isEmpty()) {
			log.warn("[{}] '{}': every option is on the ignore list or was not asked for, so nothing will be read and the test will fail on 'nothing read'", testName, filterName);
		}
		return chosen;
	}

	// The names only: what the tests pass to the flows as skipOptions.
	public static List<String> ignoredNames(String check, String searchTerm) {
		return names(ignoredFor(check, searchTerm));
	}

	// A note on the test in the report: "<type>: <text>", like the "inconclusive" and "seller-mismatch" notes. Nothing when no report test is open.
	public static void note(String type, String text) {
		if (ReportManager.getTest() != null) {
			ReportManager.getTest().info(type + ": " + text);
		}
	}
}
