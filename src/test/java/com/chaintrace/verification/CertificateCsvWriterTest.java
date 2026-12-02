package com.chaintrace.verification;

import com.chaintrace.company.ProductType;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the CSV certificate without Spring or a database: the header block, one row
 * per owner, and correct escaping of values that contain commas or quotes.
 */
class CertificateCsvWriterTest {

    private static final String OWNER_TABLE_HEADER =
            "#,Owner,Purchased on,Owned until,Days owned,Channel,Location,Other details";

    private static OwnerEntry owner(int seq, String name, String bought, String until, boolean current,
                                    String channel, String location, Map<String, Object> details) {
        return new OwnerEntry(seq, name, LocalDate.parse(bought), until == null ? null : LocalDate.parse(until),
                100L * seq, current, channel, location, details);
    }

    private static ProductHistoryResponse history(List<OwnerEntry> owners, String alert) {
        ProductHistoryResponse.Product product = new ProductHistoryResponse.Product(
                "BMW X1", LocalDate.parse("2023-08-02"), LocalDate.parse("2028-09-05"),
                WarrantyStatus.ACTIVE, "Karnataka", alert, Map.of());
        return new ProductHistoryResponse(ProductHistoryResponse.STATUS_VERIFIED, "BMW India", ProductType.CAR,
                "VIN", "WBA11AA0XP5Y78830", Instant.parse("2026-11-24T10:00:00Z"), product,
                owners.get(owners.size() - 1).ownerName(), owners.size() - 1, owners);
    }

    private static List<String> lines(ProductHistoryResponse history) {
        String csv = new String(CertificateCsvWriter.write(history), StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("﻿"), "starts with a byte-order mark for Excel");
        return List.of(csv.substring(1).split("\r\n", -1));
    }

    @Test
    void headerAndProductFactsArePresent() {
        List<String> lines = lines(history(List.of(
                owner(1, "Ananya Das", "2023-09-05", null, true, "Dealer sale", "WB", Map.of())), "Accident reported"));

        assertEquals("ChainTrace Ownership Certificate", lines.get(0));
        assertTrue(lines.contains("Company,BMW India"));
        assertTrue(lines.contains("VIN,WBA11AA0XP5Y78830"));
        assertTrue(lines.contains("Model,BMW X1"));
        assertTrue(lines.contains("Manufactured,2023-08-02"));
        assertTrue(lines.contains("Warranty,ACTIVE (until 2028-09-05)"));
        assertTrue(lines.contains("Alert,Accident reported"));
        assertTrue(lines.contains("Current owner,Ananya Das"));
        assertTrue(lines.contains("Verified at (UTC),2026-11-24T10:00:00Z"));
        assertTrue(lines.contains(OWNER_TABLE_HEADER));
    }

    @Test
    void oneRowPerOwnerInOrder() {
        List<String> lines = lines(history(List.of(
                owner(1, "Meera Joshi", "2019-04-10", "2021-09-01", false, "Dealer sale", "MH", Map.of("odometer_km", 12)),
                owner(2, "Vikram Rao", "2021-09-01", "2024-02-18", false, "Resale", "KA", Map.of()),
                owner(3, "Karan Singh", "2024-02-18", null, true, "Resale", "PB", Map.of())), null));

        List<String> rows = lines.subList(lines.indexOf(OWNER_TABLE_HEADER) + 1, lines.size()).stream()
                .filter(line -> !line.isEmpty())
                .toList();

        assertEquals(3, rows.size());
        assertEquals("1,Meera Joshi,2019-04-10,2021-09-01,100,Dealer sale,MH,odometer_km=12", rows.get(0));
        assertEquals("3,Karan Singh,2024-02-18,Present,300,Resale,PB,", rows.get(2));
        assertTrue(lines.contains("Alert,None"));
    }

    @Test
    void valuesWithCommasAndQuotesAreEscaped() {
        List<String> lines = lines(history(List.of(
                owner(1, "Rao, Vikram", "2021-09-01", null, true, "Dealer \"Gold\" sale", "Pune, MH", Map.of())), null));

        assertTrue(lines.contains("1,\"Rao, Vikram\",2021-09-01,Present,100,\"Dealer \"\"Gold\"\" sale\",\"Pune, MH\","));
        assertTrue(lines.contains("Current owner,\"Rao, Vikram\""));
    }

    @Test
    void escapeRules() {
        assertEquals("plain", CertificateCsvWriter.escape("plain"));
        assertEquals("\"a,b\"", CertificateCsvWriter.escape("a,b"));
        assertEquals("\"say \"\"hi\"\"\"", CertificateCsvWriter.escape("say \"hi\""));
        assertEquals("\"two\nlines\"", CertificateCsvWriter.escape("two\nlines"));
        assertEquals("", CertificateCsvWriter.escape(null));
    }
}
