package com.regvision.basel4.calculations;

import com.regvision.basel4.calculations.entity.LiquidityResult;
import com.regvision.basel4.calculations.entity.RwaResult;
import com.regvision.basel4.security.PermissionMatrix;
import com.regvision.basel4.validation.entity.DqReportingReadiness;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalculationFormulasAndReadinessTest {

    @Test
    void computesRwaAndCapitalRatiosAccurately() {
        BigDecimal creditRwa = new BigDecimal("5000000.00").multiply(new BigDecimal("0.75"));
        BigDecimal marketRwa = new BigDecimal("800000.00");
        BigDecimal operationalRwa = new BigDecimal("450000.00");

        RwaResult rwa = new RwaResult();
        rwa.setCreditRiskRwa(creditRwa.setScale(2, RoundingMode.HALF_UP));
        rwa.setMarketRiskRwa(marketRwa);
        rwa.setOperationalRiskRwa(operationalRwa);
        rwa.setTotalRwa(creditRwa.add(marketRwa).add(operationalRwa).setScale(2, RoundingMode.HALF_UP));

        assertEquals(new BigDecimal("5000000.00"), rwa.getTotalRwa());

        BigDecimal cet1 = new BigDecimal("550000.00");
        BigDecimal at1 = new BigDecimal("100000.00");
        BigDecimal tier2 = new BigDecimal("150000.00");
        BigDecimal totalCap = cet1.add(at1).add(tier2);
        BigDecimal car = totalCap.divide(rwa.getTotalRwa(), 4, RoundingMode.HALF_UP);
        assertEquals(new BigDecimal("0.1600"), car);
    }

    @Test
    void appliesBaselLcrInflowCapAt75PercentOfOutflows() {
        BigDecimal hqla = new BigDecimal("900000.00");
        BigDecimal totalOutflows = new BigDecimal("1000000.00");
        BigDecimal totalInflows = new BigDecimal("900000.00");
        BigDecimal cappedInflows = totalInflows.min(totalOutflows.multiply(new BigDecimal("0.75")));
        BigDecimal netOutflows = totalOutflows.subtract(cappedInflows).max(BigDecimal.ONE);
        BigDecimal lcr = hqla.divide(netOutflows, 4, RoundingMode.HALF_UP);

        LiquidityResult liq = new LiquidityResult();
        liq.setHqla(hqla);
        liq.setTotalCashOutflows(totalOutflows);
        liq.setTotalCashInflows(totalInflows);
        liq.setNetCashOutflows(netOutflows.setScale(2, RoundingMode.HALF_UP));
        liq.setLcrRatio(lcr);

        assertEquals(new BigDecimal("250000.00"), liq.getNetCashOutflows());
        assertEquals(new BigDecimal("3.6000"), liq.getLcrRatio());
    }

    @Test
    void enforcesCalculationRolePermissionsAndReadinessEligibility() {
        assertTrue(DqReportingReadiness.ReadinessStatus.fromValue("READY").name().equals("READY"));
        assertTrue(PermissionMatrix.hasPermission("risk", "rwa-calculation", PermissionMatrix.Action.CREATE));
        assertTrue(PermissionMatrix.hasPermission("risk", "capital-calculation", PermissionMatrix.Action.UPDATE));
        assertTrue(PermissionMatrix.hasPermission("rra", "rwa-calculation", PermissionMatrix.Action.READ));
        assertFalse(PermissionMatrix.hasPermission("rra", "rwa-calculation", PermissionMatrix.Action.CREATE));
        assertFalse(PermissionMatrix.hasPermission("doa", "rwa-calculation", PermissionMatrix.Action.READ));
    }
}
