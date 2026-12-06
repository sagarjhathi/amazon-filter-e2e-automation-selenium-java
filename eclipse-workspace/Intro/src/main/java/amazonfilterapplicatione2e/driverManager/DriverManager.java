package main.java.amazonfilterapplicatione2e.driverManager;

import java.util.Locale;
import java.util.function.Consumer;

import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

import io.github.bonigarcia.wdm.WebDriverManager;
import main.java.amazonfilterapplicatione2e.SeleniumGrid.GlobalGridUtility;
import main.java.amazonfilterapplicatione2e.configManager.ConfigManager;
import main.java.amazonfilterapplicatione2e.logger.LoggerUtility;

// Owns the browser of each test thread (a ThreadLocal, so parallel tests never share one).
//   initDriver()  builds Chrome, Firefox or Edge from the "browser" setting and the matching keys in UtilData.properties (local, or Selenium Grid when <browser>.runOnGrid is true).
//   getDriver()   returns the driver of the calling thread.   quitDriver()  closes it and forgets it.
// Each browser has its own small build method; the shared steps (driver file setup, on/off arguments) are the two helpers at the bottom.
public class DriverManager {

	protected static final ThreadLocal<WebDriver> driver = new ThreadLocal<>();
	private static Logger log = LoggerUtility.getLogger(DriverManager.class);

	// Arguments that switch picture loading off (used when <browser>.image.loading is false).
	private static final String[] NO_IMAGES = { "--blink-settings=imagesEnabled=false", "--disable-gpu", "--disable-extensions" };

	public static WebDriver getDriver() {
		return driver.get();
	}

	public static void initDriver() {
		if (driver.get() != null) {
			log.info("Reusing existing WebDriver instance for thread: {}", Thread.currentThread().threadId());
			return;
		}

		try {
			String browser = System.getProperty("browser") != null ? System.getProperty("browser") : ConfigManager.get("browser", "chrome");
			browser = browser.trim().toLowerCase(Locale.ENGLISH);
			log.info("No existing WebDriver found for current thread. Starting a new one (browser: {})...", browser);

			WebDriver newDriver;
			switch (browser) {
			case "firefox":
				newDriver = buildFirefox();
				break;
			case "edge":
				newDriver = buildEdge();
				break;
			default:
				newDriver = buildChrome();
				break;
			}

			driver.set(newDriver);
			try { newDriver.manage().deleteAllCookies(); } catch (Exception ignored) {}
			log.info("{} started for thread: {}", browser, Thread.currentThread().threadId());

		} catch (Exception e) {
			log.error("Failed to initialize WebDriver: {}", e.getMessage(), e);
			throw new RuntimeException("WebDriver initialization failed", e);
		}
	}

	private static WebDriver buildChrome() {
		ChromeOptions options = new ChromeOptions();
		addArgsIf("chrome.startMaximized", true, options::addArguments, "--start-maximized");
		addArgsIf("chrome.disableGpu", true, options::addArguments, "--disable-gpu");
		addArgsIf("chrome.disableBlinkAutomationControl", true, options::addArguments, "--disable-blink-features=AutomationControlled");
		addArgsIf("chrome.disableDevShmUsage", true, options::addArguments, "--disable-dev-shm-usage");
		addArgsIf("chrome.noSandbox", true, options::addArguments, "--no-sandbox");
		addArgsIf("chrome.disableExtensions", true, options::addArguments, "--disable-extensions");
		addArgsIf("chrome.headless", false, options::addArguments, "--headless");
		if (!ConfigManager.getBoolean("chrome.image.loading", true)) options.addArguments(NO_IMAGES);

		setUpDriverFile(() -> WebDriverManager.chromedriver().setup(), "chromedriver", "webdriver.chrome.local.path", "webdriver.chrome.driver");

		if (ConfigManager.getBoolean("chrome.runOnGrid", false)) {
			return GlobalGridUtility.createRemoteChromeDriver(ConfigManager.get("chrome.gridHubUrl"), options);
		}
		return new ChromeDriver(options);
	}

	private static WebDriver buildFirefox() {
		FirefoxOptions options = new FirefoxOptions();
		addArgsIf("firefox.disableGpu", true, options::addArguments, "--disable-gpu");
		addArgsIf("firefox.disableDevShmUsage", true, options::addArguments, "--disable-dev-shm-usage");
		addArgsIf("firefox.noSandbox", true, options::addArguments, "--no-sandbox");
		addArgsIf("firefox.disableExtensions", true, options::addArguments, "--disable-extensions");
		addArgsIf("firefox.headless", false, options::addArguments, "-headless");
		if (!ConfigManager.getBoolean("firefox.image.loading", true)) options.addArguments(NO_IMAGES);

		setUpDriverFile(() -> WebDriverManager.firefoxdriver().setup(), "geckodriver", "webdriver.firefox.local.path", "webdriver.gecko.driver");

		WebDriver firefox;
		if (ConfigManager.getBoolean("firefox.runOnGrid", false)) {
			firefox = GlobalGridUtility.createRemoteFirefoxDriver(ConfigManager.get("firefox.gridHubUrl"), options);
		} else {
			firefox = new FirefoxDriver(options);
		}
		// Firefox has no --start-maximized argument, so the window is maximized after it opens.
		if (ConfigManager.getBoolean("firefox.startMaximized", true)) {
			try { firefox.manage().window().maximize(); } catch (Exception ignored) {}
		}
		return firefox;
	}

	private static WebDriver buildEdge() {
		EdgeOptions options = new EdgeOptions();
		addArgsIf("edge.startMaximized", true, options::addArguments, "--start-maximized");
		addArgsIf("edge.disableGpu", true, options::addArguments, "--disable-gpu");
		addArgsIf("edge.disableDevShmUsage", true, options::addArguments, "--disable-dev-shm-usage");
		addArgsIf("edge.noSandbox", true, options::addArguments, "--no-sandbox");
		addArgsIf("edge.disableExtensions", true, options::addArguments, "--disable-extensions");
		addArgsIf("edge.headless", false, options::addArguments, "--headless");
		if (!ConfigManager.getBoolean("edge.image.loading", true)) options.addArguments(NO_IMAGES);
		options.setExperimentalOption("useAutomationExtension", ConfigManager.getBoolean("edge.use.automation.extension", false));

		setUpDriverFile(() -> WebDriverManager.edgedriver().browserVersion("17134").setup(), "edgedriver", "webdriver.edge.local.path", "webdriver.edge.driver");
		System.setProperty("SE_MSEDGEDRIVER_MIRROR_URL", "https://msedgedriver.microsoft.com");

		if (ConfigManager.getBoolean("edge.runOnGrid", false)) {
			return GlobalGridUtility.createRemoteEdgeDriver(ConfigManager.get("edge.gridHubUrl"), options);
		}
		return new EdgeDriver(options);
	}

	// Adds one browser argument when the setting is on (the default is used when the key is missing).
	private static void addArgsIf(String key, boolean defaultValue, Consumer<String> addArgument, String argument) {
		if (ConfigManager.getBoolean(key, defaultValue)) {
			addArgument.accept(argument);
		}
	}

	// Makes the driver file ready: WebDriverManager first, then the local path from the settings if that fails.
	private static void setUpDriverFile(Runnable webDriverManagerSetup, String name, String localPathKey, String systemProperty) {
		try {
			webDriverManagerSetup.run();
			log.info("WebDriverManager: {} setup OK", name);
		} catch (Exception e) {
			log.warn("WebDriverManager {} setup failed: {}. Trying the local path from the settings.", name, e.getMessage());
			String local = ConfigManager.get(localPathKey, "");
			if (!local.isBlank()) System.setProperty(systemProperty, local);
		}
	}

	/** Quit and clean up WebDriver for current thread */
	public static void quitDriver() {
		WebDriver currentDriver = driver.get();

		if (currentDriver != null) {
			try {
				currentDriver.quit();
			} catch (Exception e) {

			} finally {
				driver.remove();
			}
		} else {
			log.warn("quitDriver() called but no WebDriver was found for thread: {}", Thread.currentThread().threadId());
		}
	}

}
