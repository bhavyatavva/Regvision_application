package com.regvision.basel4.validation;

import com.regvision.basel4.common.util.ChecksumUtil;
import com.regvision.basel4.common.util.CsvParserUtil;
import com.regvision.basel4.common.util.CsvPayloadStore;
import com.regvision.basel4.validation.entity.DqReportingReadiness;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvPayloadAndReadinessLogicTest {

    @Test
    void parsesAndPersistsSubmissionCsvPayload() throws Exception {
        String csv = "risk_domain,currency_code,business_date,exposure_id,risk_category,exposure_type,exposure_amount,risk_weight\n"
            + "RWA,USD,2026-10-31,1001,CREDIT,CORPORATE,5000000.00,0.7500\n"
            + "RWA,EUR,2026-10-31,1002,CREDIT,SOVEREIGN,2500000.00,0.2000\n";
        byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);

        assertEquals(2L, CsvParserUtil.countDataRows(bytes));
        String sha = ChecksumUtil.sha256Hex(bytes);
        assertEquals(64, sha.length());

        long testSubmissionId = 999888777L;
        CsvPayloadStore.saveSubmissionBytes(testSubmissionId, bytes);
        List<Map<String, String>> rows = CsvPayloadStore.loadSubmissionCsvRows(testSubmissionId);
        assertEquals(2, rows.size());
        assertEquals("RWA", rows.get(0).get("risk_domain"));
        assertEquals("1002", rows.get(1).get("exposure_id"));
    }

    @Test
    void readinessDecisionTrackingRequiresValidStatus() {
        DqReportingReadiness.ReadinessStatus approved = DqReportingReadiness.ReadinessStatus.fromValue("APPROVED");
        DqReportingReadiness.ReadinessStatus ready = DqReportingReadiness.ReadinessStatus.fromValue("READY");
        assertTrue(approved.requiresDecisionTracking());
        assertFalse(ready.requiresDecisionTracking());
    }
}
