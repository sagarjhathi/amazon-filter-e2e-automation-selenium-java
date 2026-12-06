package main.java.amazonfilterapplicatione2e.logger;
import org.apache.logging.log4j.LogManager; 
import org.apache.logging.log4j.Logger;

// Returns a Log4j2 logger for a class. Every line goes to the console and to the log file of the test that is running (routing is set in log4j2.xml).
public class LoggerUtility {
 public static Logger getLogger(Class<?> clazz) {
     return LogManager.getLogger(clazz);
 }
}

