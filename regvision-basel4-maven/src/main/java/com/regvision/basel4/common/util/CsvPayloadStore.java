package com.regvision.basel4.common.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class CsvPayloadStore {
    private static final Path BASE_DIR = Paths.get(
        System.getProperty("java.io.tmpdir"),
        "regvision-basel4-uploads"
    );

    private CsvPayloadStore() {
    }

    public static Path saveSubmissionPayload(long submissionId, byte[] bytes) throws IOException {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        Files.createDirectories(BASE_DIR);
        Path target = BASE_DIR.resolve("submission_" + submissionId + ".csv");
        Files.write(target, bytes);
        return target;
    }

    public static List<Map<String, String>> loadSubmissionCsvRows(long submissionId) throws IOException {
        Path target = BASE_DIR.resolve("submission_" + submissionId + ".csv");
        if (!Files.exists(target)) {
            return Collections.emptyList();
        }
        return CsvParserUtil.parseFile(target);
    }
}
