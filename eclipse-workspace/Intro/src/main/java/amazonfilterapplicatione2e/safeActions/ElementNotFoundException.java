package main.java.amazonfilterapplicatione2e.safeActions;

// Thrown by the "require..." actions of SafeActions when an element the test needs cannot be found or used. The message names the locator.
// A test that can go on without it catches this, records the miss (soft assert or a log line) and continues. Uncaught, the test fails at the real cause.
// Careful: a flow that wraps the call in catch (Exception) swallows it (SharedFilterFlows, product loop), so the product is then read without details.
public class ElementNotFoundException extends RuntimeException {
	public ElementNotFoundException(String message) {
		super(message);
	}
}
