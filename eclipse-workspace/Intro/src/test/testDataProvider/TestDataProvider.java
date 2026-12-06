package test.testDataProvider;

import java.lang.reflect.Method;
import java.util.List;

import org.testng.annotations.DataProvider;

import main.java.amazonfilterapplicatione2e.fileReader.TestInputs;

// Gives the tests their search terms. The provider "TestRuns" asks TestNG which test is asking and returns that test's filter terms from
// data/filterCoverage.json (through TestInputs), one run per term.
public class TestDataProvider {

	// Removed 2026-12-06: the "ExcelData" data provider (read the search terms from data/Products.xlsx).
	// It was replaced by "TestRuns" below, which reads data/filterCoverage.json. The Excel reader classes and
	// Products.xlsx were deleted too; get them back from git history (before this cleanup) if ever needed.

	// Every test uses this one provider. TestNG tells it which test is asking, and it returns
	// the search terms written for that test in data/filterCoverage.json (one row per term).
	@DataProvider(name = "TestRuns")
	public Object[][] testRuns(Method testMethod) {
		List<String> terms = TestInputs.termsFor(testMethod.getName());

		Object[][] rows = new Object[terms.size()][1];
		for (int i = 0; i < terms.size(); i++) {
			rows[i][0] = terms.get(i);
		}
		return rows;
	}

}
