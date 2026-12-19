package main.java.amazonfilterapplicatione2e.utilities;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Shares the card test runs between the CI shards by RUN TIME, so every shard takes about the same time.
// A run is one test method on one search term, written "method|term". Its estimate is the seconds in data/shardEstimates.json
// (a run with no estimate counts as 60 seconds, so it is never left out). The longest run goes first, each into the shard with the
// least total so far. Nothing is stored: the plan is worked out from the estimates, so it cannot drift from them.
// The card tests use it through -DcardChecks.shard=N (tests/CardFilterChecks); no browser is needed here.
public class ShardPlanner {

	public static final int SHARDS = 4;
	public static final int SECONDS_WITHOUT_ESTIMATE = 60;

	public static int secondsOf(Map<String, Integer> estimates, String run) {
		Integer seconds = estimates.get(run);
		return seconds == null ? SECONDS_WITHOUT_ESTIMATE : seconds;
	}

	// run -> shard number (1 to shards). Same input, same plan: ties are broken by the name of the run, then the lowest shard.
	public static Map<String, Integer> plan(List<String> runs, Map<String, Integer> estimates, int shards) {
		List<String> sorted = new ArrayList<>(runs);
		sorted.sort((a, b) -> {
			int bySeconds = Integer.compare(secondsOf(estimates, b), secondsOf(estimates, a));
			return bySeconds != 0 ? bySeconds : a.compareTo(b);
		});
		int[] totals = new int[shards];
		Map<String, Integer> shardOf = new LinkedHashMap<>();
		for (String run : sorted) {
			int least = 0;
			for (int i = 1; i < shards; i++) {
				if (totals[i] < totals[least]) {
					least = i;
				}
			}
			totals[least] += secondsOf(estimates, run);
			shardOf.put(run, least + 1);
		}
		return shardOf;
	}

	// The estimated seconds of each shard (index 0 is shard 1), for the plan.
	public static int[] totals(Map<String, Integer> plan, Map<String, Integer> estimates, int shards) {
		int[] totals = new int[shards];
		plan.forEach((run, shard) -> totals[shard - 1] += secondsOf(estimates, run));
		return totals;
	}

	// What is wrong with the shards as they really are (contents.get(0) = the runs of shard 1): a run in no shard, in two shards,
	// or in a shard other than the plan says. An empty list means every run is in exactly one, the right, shard.
	public static List<String> problems(List<String> runs, List<Set<String>> contents, Map<String, Integer> plan) {
		List<String> problems = new ArrayList<>();
		for (String run : runs) {
			List<Integer> in = new ArrayList<>();
			for (int i = 0; i < contents.size(); i++) {
				if (contents.get(i).contains(run)) {
					in.add(i + 1);
				}
			}
			if (in.isEmpty()) {
				problems.add(run + " is in no shard");
			} else if (in.size() > 1) {
				problems.add(run + " is in " + in.size() + " shards " + in);
			} else if (!in.get(0).equals(plan.get(run))) {
				problems.add(run + " is in shard " + in.get(0) + ", the plan says " + plan.get(run));
			}
		}
		return problems;
	}

	// The shard number from the setting: blank = no sharding (null), 1 to shards = that shard, anything else is a mistake and fails loudly.
	public static Integer parseShard(String value, int shards) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			int shard = Integer.parseInt(value.trim());
			if (shard >= 1 && shard <= shards) {
				return shard;
			}
		} catch (NumberFormatException e) {
			// falls through to the error below
		}
		throw new IllegalArgumentException("cardChecks.shard must be a number from 1 to " + shards + ", but is '" + value + "'");
	}

	// Used by the unit test of the plan: a map run -> shard filled the other way round, shard -> runs.
	public static Map<Integer, List<String>> runsByShard(Map<String, Integer> plan) {
		Map<Integer, List<String>> byShard = new HashMap<>();
		plan.forEach((run, shard) -> byShard.computeIfAbsent(shard, k -> new ArrayList<>()).add(run));
		return byShard;
	}
}
