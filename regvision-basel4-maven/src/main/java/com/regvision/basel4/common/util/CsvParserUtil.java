package com.regvision.basel4.common.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CsvParserUtil {
    private CsvParserUtil() {
    }

    public static List<Map<String, String>> parseFile(Path path) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return parseReader(reader);
        }
    }

    public static List<Map<String, String>> parseString(String csvText) throws IOException {
        try (BufferedReader reader = new BufferedReader(new StringReader(csvText == null ? "" : csvText))) {
            return parseReader(reader);
        }
    }

    public static List<Map<String, String>> parseBytes(byte[] csvBytes) throws IOException {
        if (csvBytes == null || csvBytes.length == 0) {
            return new ArrayList<>();
        }
        return parseString(new String(csvBytes, StandardCharsets.UTF_8));
    }

    public static long countDataRows(byte[] csvBytes) {
        if (csvBytes == null || csvBytes.length == 0) {
            return 0L;
        }
        try {
            return parseBytes(csvBytes).size();
        } catch (IOException e) {
            return 0L;
        }
    }

    public static List<Map<String, String>> parseReader(BufferedReader reader) throws IOException {
        List<Map<String, String>> rows = new ArrayList<>();
        String headerLine = reader.readLine();
        if (headerLine == null || headerLine.trim().isEmpty()) {
            return rows;
        }
        List<String> headers = splitCsvLine(stripUtf8Bom(headerLine));
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.trim().isEmpty()) {
                continue;
            }
            List<String> values = splitCsvLine(line);
            Map<String, String> row = new LinkedHashMap<>();
            for (int i = 0; i < headers.size(); i++) {
                String key = headers.get(i).trim();
                String val = i < values.size() ? values.get(i).trim() : "";
                row.put(key, val);
            }
            rows.add(row);
        }
        return rows;
    }

    public static List<String> splitCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        result.add(current.toString());
        return result;
    }

    private static String stripUtf8Bom(String s) {
        return s.startsWith("﻿") ? s.substring(1) : s;
    }
}
