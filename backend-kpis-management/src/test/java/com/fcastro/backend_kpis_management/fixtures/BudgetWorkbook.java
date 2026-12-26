package com.fcastro.backend_kpis_management.fixtures;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.mock.web.MockMultipartFile;

/**
 * Excel de presupuesto sintético con el formato que lee {@code BudgetExcelParser}: hoja "Hoja2",
 * total en la fila 1, pesos por semana×día en filas 2–7 (cols 2–8) y bloque "# ASESORES".
 * Reemplaza al Excel real (con datos de la empresa, fuera del repo) para que los tests corran en CI.
 * Pesos iguales para cada día del mes; 4 asesores los domingos y 3 el resto.
 */
public final class BudgetWorkbook {

    public static final double TOTAL = 450_000_000.0;
    private static final int ADVISER_LABEL_ROW = 9;

    private BudgetWorkbook() {}

    public static byte[] xlsx(int year, int month) {
        int daysInMonth = YearMonth.of(year, month).lengthOfMonth();
        LocalDate weekOneMonday = LocalDate.of(year, month, 1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            wb.createSheet("Hoja1");
            Sheet sheet = wb.createSheet("Hoja2");
            Row header = sheet.createRow(1);
            header.createCell(1).setCellValue("PRESUPUESTO");
            header.createCell(9).setCellValue(TOTAL);
            sheet.createRow(ADVISER_LABEL_ROW).createCell(1).setCellValue("# ASESORES");
            sheet.createRow(ADVISER_LABEL_ROW + 1).createCell(1).setCellValue("Lunes-Domingo");
            for (int week = 0; week < 6; week++) {
                Row weights = sheet.createRow(week + 2);
                Row advisers = sheet.createRow(ADVISER_LABEL_ROW + 2 + week);
                for (int day = 0; day < 7; day++) {
                    LocalDate date = weekOneMonday.plusDays(week * 7L + day);
                    boolean inMonth = date.getMonthValue() == month;
                    weights.createCell(day + 2).setCellValue(inMonth ? 1.0 / daysInMonth : 0);
                    advisers.createCell(day + 3).setCellValue(date.getDayOfWeek() == DayOfWeek.SUNDAY ? 4 : 3);
                }
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Listo para {@code multipart("/api/v1/budget-template/upload").file(...)}. */
    public static MockMultipartFile upload(int year, int month) {
        return new MockMultipartFile("file", "presupuesto.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", xlsx(year, month));
    }
}
