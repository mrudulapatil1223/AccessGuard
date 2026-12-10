package dev.accessguard.reports;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

final class ExcelReportGenerator {
    private ExcelReportGenerator() {}

    static void write(Path target, List<ReportManager.Table> tables) throws IOException {
        try (var book = new XSSFWorkbook(); var output = Files.newOutputStream(target)) {
            var header = book.createCellStyle();
            var font = book.createFont();
            font.setBold(true);
            header.setFont(font);
            for (var table : tables) {
                var sheet = book.createSheet(table.title());
                var headings = sheet.createRow(0);
                for (int column = 0; column < table.columns().size(); column++) {
                    var cell = headings.createCell(column);
                    cell.setCellValue(table.columns().get(column));
                    cell.setCellStyle(header);
                }
                int index = 1;
                for (var values : table.rows()) {
                    var row = sheet.createRow(index++);
                    for (int column = 0; column < values.size(); column++) row.createCell(column).setCellValue(values.get(column));
                }
                sheet.createFreezePane(0, 1);
                for (int column = 0; column < table.columns().size(); column++) {
                    sheet.autoSizeColumn(column);
                    sheet.setColumnWidth(column, Math.min(16000, sheet.getColumnWidth(column) + 512));
                }
            }
            book.write(output);
        }
    }
}
