package com.regvision.basel4.common.util;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class CsvParserUtilTest {
    @Test
    void parsesQuotedCsvRowsPreservingHeaders() throws Exception {
        String csv = "exposure_id,counterparty,amount\nEXP-1,\"Global Bank, Ltd\",125000.50\n";
        List<Map<String, String>> rows = CsvParserUtil.parseString(csv);
        assertEquals(1, rows.size());
        assertEquals("EXP-1", rows.get(0).get("exposure_id"));
        assertEquals("Global Bank, Ltd", rows.get(0).get("counterparty"));
        assertEquals("125000.50", rows.get(0).get("amount"));
    }
}
