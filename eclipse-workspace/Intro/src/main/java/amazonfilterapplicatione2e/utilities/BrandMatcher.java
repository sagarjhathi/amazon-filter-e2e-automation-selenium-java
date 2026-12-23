package main.java.amazonfilterapplicatione2e.utilities;

import java.util.HashMap;
import java.util.Map;

// Decides if a product title belongs to a brand.
//
// A title must contain the brand as a WHOLE WORD ("mi" is not found in "mixer"), or one of the brand's aliases.
// Aliases are looked up only in that brand's own list, so an alias cannot let another brand's product pass:
// the title "Redmi Note 15" passes for the brands xiaomi and mi, and fails for samsung.
//
// Deliberately NOT added: aliases for Amazon's own typos ("Radmi", "beyerdymanic"), resellers and brands written as
// one word ("GADGETSWRAP"). An alias for a typo would hide wrong data, and those tests should keep failing so the data
// problem stays visible. Product lines and model names that are real alternative names are aliases (Plantronics -> Poly, RIG).
public class BrandMatcher {

	// Key = brand in lowercase. Value = other names the brand's products use in titles.
	private static final Map<String, String[]> ALIASES = new HashMap<>();
	static {
		ALIASES.put("motorola", new String[] { "moto" });
		ALIASES.put("apple", new String[] { "iphone", "ipad", "macbook", "airpods", "imac" });
		ALIASES.put("panasonic", new String[] { "technics" });
		ALIASES.put("itel", new String[] { "zeno" });
		ALIASES.put("jio", new String[] { "jiobharat", "jiophone", "jiotag" });
		ALIASES.put("xiaomi", new String[] { "redmi", "poco", "mi" });
		ALIASES.put("mi", new String[] { "redmi" });
		ALIASES.put("plantronics", new String[] { "poly", "rig" });
		ALIASES.put("microsoft", new String[] { "surface" });
		ALIASES.put("leaf studios", new String[] { "leaf" });
		ALIASES.put("black zone", new String[] { "blackzone" });
		ALIASES.put("tecno", new String[] { "spark" });
		ALIASES.put("creative", new String[] { "sound blaster", "sound blasterx" });
		ALIASES.put("ant esports", new String[] { "ant" });   // restored: titles say "Ant Glory 20"
		ALIASES.put("polk audio", new String[] { "polk" });
		ALIASES.put("samsung", new String[] { "galaxy" });
		ALIASES.put("google", new String[] { "pixel" });
		ALIASES.put("amazon", new String[] { "kindle", "fire tv", "echo", "fire" });
		ALIASES.put("lenovo", new String[] { "thinkpad", "ideapad", "loq", "yoga", "legion" });
		ALIASES.put("asus", new String[] { "rog", "tuf", "vivobook", "zenbook" });
		ALIASES.put("hp", new String[] { "pavilion", "victus", "omen", "envy", "spectre" });
		ALIASES.put("dell", new String[] { "inspiron", "latitude", "alienware", "xps", "vostro" });
		ALIASES.put("acer", new String[] { "predator", "aspire", "nitro", "swift" });
		ALIASES.put("audio-technica", new String[] { "audio technica" });   // titles drop the hyphen
		ALIASES.put("bowers & wilkins", new String[] { "zeppelin" });   // a product line sold with no brand in the title
		ALIASES.put("lg", new String[] { "xboom" });   // LG speaker line
		ALIASES.put("ultimate ears", new String[] { "wonderboom" });   // titles say "Logitech UE WONDERBOOM"
		// Common words (leaf, surface, fire, echo, swift, ...) are aliased on the owner's decision of 2026-12-19, to keep this project equal to
		// the TypeScript twin; a false fit is possible and is accepted. Still whole words only: "leafy" and "surfaces" do not fit.
	}

	public static boolean titleHasBrand(String brand, String title) {
		if (FilterMatcher.hasWord(title, brand)) {
			return true;
		}

		String[] aliases = ALIASES.get(brand.trim().toLowerCase());
		if (aliases == null) {
			return false;
		}
		for (String alias : aliases) {
			if (FilterMatcher.hasWord(title, alias)) {
				return true;
			}
		}
		return false;
	}
}
