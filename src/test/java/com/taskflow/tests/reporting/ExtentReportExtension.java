package com.taskflow.tests.reporting;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

import java.nio.file.Path;
import java.util.Optional;

/**
 * JUnit 5 extension that generates a consolidated HTML regression test report
 * at target/reports/regression-report.html.
 */
public class ExtentReportExtension implements BeforeTestExecutionCallback, TestWatcher {

    private static final String REPORT_PATH = Path.of("target", "reports", "regression-report.html").toString();
    private static final ExtentReports EXTENT = createExtent();
    private static final ThreadLocal<ExtentTest> CURRENT_TEST = new ThreadLocal<>();

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(EXTENT::flush));
    }

    private static ExtentReports createExtent() {
        ExtentSparkReporter spark = new ExtentSparkReporter(REPORT_PATH);
        spark.config().setTheme(Theme.DARK);
        spark.config().setDocumentTitle("TaskFlow API - Regresyon Test Raporu");
        spark.config().setReportName("Rest Assured Otomatik Regresyon Test Sonuclari");
        spark.config().setEncoding("UTF-8");

        ExtentReports extent = new ExtentReports();
        extent.attachReporter(spark);
        extent.setSystemInfo("Proje", "TaskFlow REST API Regression Suite");
        extent.setSystemInfo("Test Araci", "Rest Assured 5.5 + JUnit 5");
        extent.setSystemInfo("Java Surumu", System.getProperty("java.version"));
        return extent;
    }

    @Override
    public void beforeTestExecution(ExtensionContext context) {
        String className = context.getRequiredTestClass().getSimpleName();
        String testTitle = context.getDisplayName();
        ExtentTest test = EXTENT.createTest(className + " :: " + testTitle);
        context.getTags().forEach(test::assignCategory);
        CURRENT_TEST.set(test);
    }

    @Override
    public void testSuccessful(ExtensionContext context) {
        ExtentTest test = CURRENT_TEST.get();
        if (test != null) {
            test.log(Status.PASS, "Test basariyla tamamlandi (Status Code, Response Body ve SLA sure kontrolu gecti).");
            CURRENT_TEST.remove();
        }
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        ExtentTest test = CURRENT_TEST.get();
        if (test != null) {
            test.log(Status.FAIL, cause);
            CURRENT_TEST.remove();
        }
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        ExtentTest test = CURRENT_TEST.get();
        if (test != null) {
            test.log(Status.SKIP, cause);
            CURRENT_TEST.remove();
        }
    }

    @Override
    public void testDisabled(ExtensionContext context, Optional<String> reason) {
        String className = context.getRequiredTestClass().getSimpleName();
        ExtentTest test = EXTENT.createTest(className + " :: " + context.getDisplayName());
        test.log(Status.SKIP, reason.orElse("Test devre disi birakildi."));
    }
}
