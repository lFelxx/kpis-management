package com.fcastro.backend_kpis_management.util;

import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
public class SalesCsvParser {

    private static final DateTimeFormatter DATE_FORMATTER  = DateTimeFormatter.BASIC_ISO_DATE;
    private static final String            EXCLUDED_VENDOR = "EMPLEADO ACQUA";
    /** TIPO_DE_DOCUMENTO de una nota crédito (devolución): el POS la exporta con cantidad positiva. */
    private static final String            CREDIT_NOTE     = "04";

    private static final int COL_INVOICE_NUMBER = 0;
    private static final int COL_DOC_TYPE       = 1;
    private static final int COL_DATE           = 2;
    private static final int COL_STORE_CODE   = 3;
    private static final int COL_SKU            = 9;
    private static final int COL_QTY            = 10;
    private static final int COL_NET_AMOUNT     = 11;
    private static final int COL_GROSS_AMOUNT   = 15;
    private static final int COL_VENDOR         = 16;

    public record CsvRow(
            String invoiceNumber,
            LocalDate saleDate,
            String sku,
            int qty,
            double netAmount,
            double grossAmount,
            String vendor,
            boolean creditNote,
            String storeCode
    ) {
        /** Sin sucursal (tests y llamadas que no la validan). */
        public CsvRow(String invoiceNumber, LocalDate saleDate, String sku, int qty,
                      double netAmount, double grossAmount, String vendor, boolean creditNote) {
            this(invoiceNumber, saleDate, sku, qty, netAmount, grossAmount, vendor, creditNote, null);
        }
    }

    public List<CsvRow> parse(InputStream csvFile) {
        List<CsvRow> rows = new ArrayList<>();
        try {
            // El POS exporta en Latin-1; un CSV re-guardado desde Excel/editor trae el BOM UTF-8 (EF BB BF).
            byte[] bytes = csvFile.readAllBytes();
            boolean utf8 = bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF && (bytes[1] & 0xFF) == 0xBB && (bytes[2] & 0xFF) == 0xBF;
            BufferedReader reader = new BufferedReader(new InputStreamReader(
                    new ByteArrayInputStream(bytes, utf8 ? 3 : 0, bytes.length - (utf8 ? 3 : 0)),
                    utf8 ? StandardCharsets.UTF_8 : StandardCharsets.ISO_8859_1));
            reader.readLine(); // skip header
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] cols = line.split(";", -1);
                if (cols.length <= COL_VENDOR) continue;
                CsvRow row = parseRow(cols);
                if (row != null && !EXCLUDED_VENDOR.equalsIgnoreCase(row.vendor())) rows.add(row);
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Error al procesar el archivo CSV: " + e.getMessage(), e);
        }
        return rows;
    }

    private CsvRow parseRow(String[] cols) {
        try {
            String invoiceNumber = cols[COL_INVOICE_NUMBER].trim();
            LocalDate saleDate   = LocalDate.parse(cols[COL_DATE].trim(), DATE_FORMATTER);
            String sku           = skuWithColor(cols[COL_SKU].trim());
            boolean creditNote   = CREDIT_NOTE.equals(cols[COL_DOC_TYPE].trim());
            int rawQty           = Math.abs(Integer.parseInt(cols[COL_QTY].trim()));
            int qty              = creditNote ? -rawQty : rawQty;
            double netAmount     = Double.parseDouble(cols[COL_NET_AMOUNT].trim());
            double grossAmount   = Double.parseDouble(cols[COL_GROSS_AMOUNT].trim());
            String vendor        = cols[COL_VENDOR].trim();
            String storeCode     = cols[COL_STORE_CODE].trim();
            return new CsvRow(invoiceNumber, saleDate, sku, qty, netAmount, grossAmount, vendor, creditNote, storeCode);
        } catch (Exception e) {
            return null;
        }
    }

    private String skuWithColor(String rawSku) {
        String[] parts = rawSku.split(" ", 3);
        if (parts.length < 2) return parts[0];
        String colorToken = parts[1];
        int slashIdx = colorToken.indexOf('/');
        String color = slashIdx > 0 ? colorToken.substring(0, slashIdx) : colorToken;
        return parts[0] + " " + color;
    }
}
