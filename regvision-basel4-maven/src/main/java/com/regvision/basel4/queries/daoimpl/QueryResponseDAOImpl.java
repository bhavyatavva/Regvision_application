package com.regvision.basel4.queries.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.queries.dao.QueryResponseDAO;
import com.regvision.basel4.queries.entity.QueryResponse;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class QueryResponseDAOImpl implements QueryResponseDAO {
    @Override
    public QueryResponse createForQuery(Connection conn, QueryResponse r) {
        try {
            int nextSeq = 1;
            try (PreparedStatement psMax = conn.prepareStatement(
                "SELECT COALESCE(MAX(sequence_no), 0) FROM QUERY_RESPONSES WHERE query_id = ?")) {
                psMax.setLong(1, r.getQueryId());
                try (ResultSet rs = psMax.executeQuery()) {
                    if (rs.next()) nextSeq = rs.getInt(1) + 1;
                }
            }
            r.setSequenceNo(nextSeq);

            String sql = "INSERT INTO QUERY_RESPONSES (" +
                "record_type, query_id, exception_id, response_type, response_text, decision, " +
                "submitted_by, submitted_at, sequence_no" +
                ") VALUES ('RESPONSE', ?, NULL, ?, ?, ?, ?, CURRENT_TIMESTAMP, ?) " +
                "RETURNING response_id, submitted_at";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, r.getQueryId());
                ps.setString(2, r.getResponseType() == null ? "CLARIFICATION" : r.getResponseType());
                ps.setString(3, r.getResponseText());
                ps.setString(4, r.getDecision());
                if (r.getSubmittedBy() != null) ps.setLong(5, r.getSubmittedBy()); else ps.setNull(5, Types.BIGINT);
                ps.setInt(6, nextSeq);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        r.setResponseId(rs.getLong("response_id"));
                        r.setSubmittedAt(rs.getObject("submitted_at", OffsetDateTime.class));
                    }
                }
            }
            return r;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create QUERY_RESPONSES row: " + e.getMessage(), e);
        }
    }

    @Override
    public List<QueryResponse> findByQueryId(long queryId) {
        String sql = "SELECT qr.response_id, qr.record_type, qr.query_id, qr.exception_id, qr.comment_id, " +
                     "qr.response_type, qr.comment_type, qr.response_text, qr.comment_text, qr.decision, " +
                     "qr.submitted_by, qr.commented_by, qr.comment_created_by, qr.submitted_at, qr.commented_at, " +
                     "qr.comment_status, qr.sequence_no, COALESCE(su.full_name, cu.full_name, qr.comment_created_by, 'System') AS submitted_by_name " +
                     "FROM QUERY_RESPONSES qr " +
                     "LEFT JOIN USERS su ON su.user_id = qr.submitted_by " +
                     "LEFT JOIN USERS cu ON cu.user_id = qr.commented_by " +
                     "WHERE qr.query_id = ? ORDER BY qr.sequence_no ASC";
        List<QueryResponse> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, queryId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    QueryResponse r = new QueryResponse();
                    r.setResponseId(rs.getLong("response_id"));
                    r.setRecordType(rs.getString("record_type"));
                    long qid = rs.getLong("query_id");
                    r.setQueryId(rs.wasNull() ? null : qid);
                    r.setResponseType(rs.getString("response_type"));
                    r.setCommentType(rs.getString("comment_type"));
                    r.setResponseText(rs.getString("response_text"));
                    r.setCommentText(rs.getString("comment_text"));
                    r.setDecision(rs.getString("decision"));
                    long sb = rs.getLong("submitted_by");
                    r.setSubmittedBy(rs.wasNull() ? null : sb);
                    r.setSubmittedAt(rs.getObject("submitted_at", OffsetDateTime.class));
                    r.setCommentedAt(rs.getObject("commented_at", OffsetDateTime.class));
                    r.setSequenceNo(rs.getInt("sequence_no"));
                    r.setSubmittedByName(rs.getString("submitted_by_name"));
                    list.add(r);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load QUERY_RESPONSES: " + e.getMessage(), e);
        }
    }
}
