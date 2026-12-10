package dev.accessguard.reports;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import dev.accessguard.config.ConfigurationReader;
import dev.accessguard.engines.PermissionValidationEngine.Result;
import dev.accessguard.utilities.ScreenshotUtils;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import org.testng.ITestResult;

public final class ReportManager {
    record Table(String title, List<String> columns, List<List<String>> rows) {}
    private record TestRow(String id, String test, String groups, String status, long millis, String evidence, String image) {}
    private static final ConcurrentLinkedQueue<TestRow> TESTS = new ConcurrentLinkedQueue<>();
    private static final ConcurrentLinkedQueue<Result> MATRIX = new ConcurrentLinkedQueue<>();
    private static final AtomicInteger IMAGE = new AtomicInteger();
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static Path folder;
    private static Instant started;
    private static ExtentReports extent;

    private ReportManager() {}

    public static void start() {
        TESTS.clear();
        MATRIX.clear();
        IMAGE.set(0);
        started = Instant.now();
        var timestamp = DateTimeFormatter.ofPattern("uuuuMMdd-HHmmss-SSS").withZone(IST).format(started);
        folder = Path.of("target", "reports", timestamp);
        try {
            Files.createDirectories(folder);
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
        extent = new ExtentReports();
        extent.attachReporter(new ExtentSparkReporter(folder.resolve("extent.html").toString()));
        extent.setSystemInfo("Author", "Mrudula Patil");
    }

    public static void matrix(Result result) {
        MATRIX.add(result);
    }

    public static void capturePortal() {
        ScreenshotUtils.capture(folder.resolve("portal.png"));
    }

    public static synchronized void record(ITestResult result, String status) {
        String id = result.getMethod().getDescription();
        String name = result.getMethod().getMethodName();
        String groups = String.join(", ", result.getMethod().getGroups());
        String evidence = result.getThrowable() == null ? "" : result.getThrowable().getClass().getSimpleName();
        String image = status.equals("Failed") ? ScreenshotUtils.capture(folder.resolve("failure-" + IMAGE.incrementAndGet() + ".png")) : "";
        TESTS.add(new TestRow(id, name, groups, status, result.getEndMillis() - result.getStartMillis(), evidence, image));
        var entry = extent.createTest(id + " " + name).assignCategory(result.getMethod().getGroups());
        switch (status) {
            case "Passed" -> entry.pass(status);
            case "Failed" -> {
                entry.fail(evidence);
                if (!image.isEmpty()) entry.addScreenCaptureFromPath(image);
            }
            default -> entry.skip(evidence);
        }
    }

    public static void finish() {
        extent.flush();
        var outcomes = List.copyOf(TESTS);
        var cases = MATRIX.stream().sorted(Comparator.comparing((Result row) -> row.test().role())
                .thenComparing(row -> row.test().permission())).toList();
        long failures = count(outcomes, "Failed");
        long passed = count(outcomes, "Passed");
        long skipped = count(outcomes, "Skipped");
        String status = failures > 0 ? "Failed" : skipped > 0 ? "Incomplete" : outcomes.isEmpty() ? "No tests" : "Passed";
        String percentage = outcomes.isEmpty() ? "0%" : "%d%%".formatted(Math.round(100.0 * passed / outcomes.size()));
        var summary = new Table("Execution Summary", List.of("Metric", "Value"), List.of(
                List.of("Author", "Mrudula Patil"),
                List.of("Started (IST)", started.atZone(IST).format(DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss XXX"))),
                List.of("Duration", Duration.between(started, Instant.now()).toSeconds() + " seconds"),
                List.of("Status", status), List.of("Total", "" + outcomes.size()), List.of("Passed", "" + passed),
                List.of("Failed", "" + failures), List.of("Skipped", "" + skipped), List.of("Pass rate", percentage),
                List.of("Browser", ConfigurationReader.BROWSER), List.of("Environment", ConfigurationReader.URL),
                List.of("High findings", "" + cases.stream().filter(row -> row.severity().equals("High")).count()),
                List.of("Medium findings", "" + cases.stream().filter(row -> row.severity().equals("Medium")).count())));
        var tests = new Table("Test Results", List.of("ID", "Test", "Groups", "Outcome", "Milliseconds", "Evidence"),
                outcomes.stream().map(row -> List.of(row.id(), row.test(), row.groups(), row.status(), "" + row.millis(), row.evidence())).toList());
        var matrix = new Table("Role Permission Matrix", List.of("Role", "Permission", "Expected", "Menu", "Page HTTP",
                "API HTTP", "DB mapping", "Status", "Severity", "Evidence"), cases.stream().map(ReportManager::cells).toList());
        var violations = new Table("Access Violations", matrix.columns(),
                cases.stream().filter(Result::violation).map(ReportManager::cells).toList());
        var evidence = new Table("Failed Evidence", List.of("ID", "Test", "Evidence", "Screenshot"),
                outcomes.stream().filter(row -> row.status().equals("Failed"))
                        .map(row -> List.of(row.id(), row.test(), row.evidence(), row.image())).toList());
        var tables = List.of(summary, tests, matrix, violations, evidence);
        try {
            var workbookTables = List.of(summary, tests, matrix, violations.rows().isEmpty()
                    ? new Table(violations.title(), violations.columns(), List.of(List.of("No violations detected within executed coverage.")))
                    : violations, evidence);
            ExcelReportGenerator.write(folder.resolve("execution.xlsx"), workbookTables);
            Files.writeString(folder.resolve("index.html"), html(tables));
            Files.writeString(folder.resolve("execution.log"), String.join("\n", tests.rows().stream()
                    .map(row -> String.join(" | ", row)).toList()));
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    private static long count(List<TestRow> rows, String status) {
        return rows.stream().filter(row -> row.status().equals(status)).count();
    }

    private static List<String> cells(Result row) {
        return List.of(row.test().role(), row.test().permission(), row.test().allowed() ? "Allow" : "Deny",
                String.valueOf(row.menu()), String.valueOf(row.page()), String.valueOf(row.api()), String.valueOf(row.db()),
                row.status().label(), row.severity(), row.evidence());
    }

    private static String html(List<Table> tables) throws IOException {
        var html = new StringBuilder("""
                <!doctype html><html lang="en"><meta charset="utf-8"><title>AccessGuard execution</title>
                <style>
                body{margin:0;background:#eef5f6;color:#183744;font:15px system-ui}header{padding:2rem;background:#102e3a;color:white}
                main{max-width:1280px;margin:auto;padding:1rem}section{background:white;padding:1.35rem;margin:1rem 0;border-radius:.6rem;overflow:auto}
                table{border-collapse:collapse;width:100%}th,td{text-align:left;padding:.45rem;border-bottom:1px solid #dce9eb}
                .good{color:#096356;font-weight:bold}.bad{color:#a12629;font-weight:bold}img{max-width:380px}
                </style><header><h1>AccessGuard | Execution dashboard</h1><p>Developed by Mrudula Patil</p></header><main>
                """);
        for (var table : tables) {
            html.append("<section><h2>").append(escape(table.title())).append("</h2>");
            if (table.title().equals("Access Violations") && table.rows().isEmpty())
                html.append("<p>No violations detected within executed coverage.</p>");
            html.append("<table><thead><tr>");
            for (var column : table.columns()) html.append("<th scope='col'>").append(escape(column)).append("</th>");
            html.append("</tr></thead><tbody>");
            for (var row : table.rows()) {
                html.append("<tr>");
                for (String value : row) {
                    if (value.matches("failure-[0-9]+\\.png")) {
                        String data = java.util.Base64.getEncoder().encodeToString(Files.readAllBytes(folder.resolve(value)));
                        html.append("<td><img alt='Failure screenshot' src='data:image/png;base64,").append(data).append("'></td>");
                    } else {
                        String color = List.of("PASS", "Passed").contains(value) ? "good"
                                : List.of("Failed", "High", "UNEXPECTED ACCESS GRANTED").contains(value) ? "bad" : "";
                        html.append("<td class='").append(color).append("'>").append(escape(value)).append("</td>");
                    }
                }
                html.append("</tr>");
            }
            html.append("</tbody></table></section>");
        }
        return html.append("</main></html>").toString();
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
