package com.regvision.basel4.queries.dao;

import com.regvision.basel4.queries.entity.RegulatoryQuery;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface QueryDAO {
    RegulatoryQuery create(Connection conn, RegulatoryQuery query);
    Optional<RegulatoryQuery> findById(long queryId);
    Optional<RegulatoryQuery> findByCode(String queryCode);
    List<RegulatoryQuery> findAll(String status, String priority, String search);
    String generateNextQueryCode();
    boolean updateStatus(Connection conn, long queryId, String status, String resolutionSummary, Long updatedBy, boolean closeTimestamp);
}
