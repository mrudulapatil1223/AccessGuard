package dev.accessguard.listeners;

import dev.accessguard.reports.ReportManager;
import org.testng.*;

public class ExecutionListener implements ITestListener, IExecutionListener {
    @Override public void onExecutionStart() { ReportManager.start(); }
    @Override public void onTestSuccess(ITestResult result) { ReportManager.record(result, "Passed"); }
    @Override public void onTestFailure(ITestResult result) { ReportManager.record(result, "Failed"); }
    @Override public void onTestSkipped(ITestResult result) { ReportManager.record(result, "Skipped"); }
    @Override public void onExecutionFinish() { ReportManager.finish(); }
}
