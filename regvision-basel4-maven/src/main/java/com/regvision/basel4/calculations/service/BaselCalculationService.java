package com.regvision.basel4.calculations.service;

import com.regvision.basel4.common.dto.SessionUser;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface BaselCalculationService {
    List<Map<String, Object>> listEligibleReadiness(String domain);

    Map<String, Object> runRwaCalculation(SessionUser actor, Long readinessId, String bankName,
                                          String reportingPeriod, LocalDate businessDate,
                                          String rerunReason, String ip);

    Map<String, Object> runLiquidityCalculation(SessionUser actor, Long readinessId, String bankName,
                                                String reportingPeriod, LocalDate businessDate,
                                                String rerunReason, String ip);

    Map<String, Object> runCapitalCalculation(SessionUser actor, Long readinessId, String bankName,
                                              String reportingPeriod, LocalDate businessDate,
                                              String rerunReason, String ip);

    Map<String, Object> runLeverageCalculation(SessionUser actor, Long readinessId, String bankName,
                                               String reportingPeriod, LocalDate businessDate,
                                               String rerunReason, String ip);

    List<Map<String, Object>> listRepository(String bankName, String type, String period, String status, String search);

    Map<String, Object> getCalculationDetail(long calculationId);

    void deleteCalculation(SessionUser actor, long calculationId, String ip);
}
