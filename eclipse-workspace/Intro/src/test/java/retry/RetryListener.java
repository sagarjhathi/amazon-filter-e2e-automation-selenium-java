package test.java.retry;

import org.testng.IAnnotationTransformer; 
import org.testng.annotations.ITestAnnotation;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;


// Puts RetryFailedTest on every test when TestNG starts (named in the runner XMLs), so no test needs its own retryAnalyzer.
public class RetryListener implements IAnnotationTransformer {

    @Override
    public void transform(
            ITestAnnotation annotation,
            Class testClass,
            Constructor testConstructor,
            Method testMethod) {

        annotation.setRetryAnalyzer(RetryFailedTest.class);
    }
}
