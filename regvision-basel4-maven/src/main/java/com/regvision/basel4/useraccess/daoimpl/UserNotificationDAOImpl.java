package com.regvision.basel4.useraccess.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.useraccess.dao.UserNotificationDAO;
import com.regvision.basel4.useraccess.entity.UserNotification;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class UserNotificationDAOImpl implements UserNotificationDAO {
    @Override
    public List<UserNotification> findByUserId(long userId, int limit) {
        String sql = "SELECT notification_id, user_id, report_request_id, notification_type, " +
                     "notification_title, notification_message, priority, related_entity_type, " +
                     "related_entity_id, is_read, created_at, read_at, expires_at " +
                     "FROM USER_NOTIFICATIONS WHERE user_id = ? " +
                     "AND (expires_at IS NULL OR expires_at > CURRENT_TIMESTAMP) " +
                     "ORDER BY is_read ASC, created_at DESC LIMIT ?";
        List<UserNotification> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setInt(2, limit > 0 ? limit : 50);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UserNotification n = new UserNotification();
                    n.setNotificationId(rs.getLong("notification_id"));
                    n.setUserId(rs.getLong("user_id"));
                    long rr = rs.getLong("report_request_id");
                    n.setReportRequestId(rs.wasNull() ? null : rr);
                    n.setNotificationType(rs.getString("notification_type"));
                    n.setNotificationTitle(rs.getString("notification_title"));
                    n.setNotificationMessage(rs.getString("notification_message"));
                    n.setPriority(rs.getString("priority"));
                    n.setRelatedEntityType(rs.getString("related_entity_type"));
                    long relId = rs.getLong("related_entity_id");
                    n.setRelatedEntityId(rs.wasNull() ? null : relId);
                    n.setRead(rs.getBoolean("is_read"));
                    n.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                    n.setReadAt(rs.getObject("read_at", OffsetDateTime.class));
                    n.setExpiresAt(rs.getObject("expires_at", OffsetDateTime.class));
                    list.add(n);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error querying USER_NOTIFICATIONS: " + e.getMessage(), e);
        }
    }

    @Override
    public long create(UserNotification n) {
        String sql = "INSERT INTO USER_NOTIFICATIONS (user_id, report_request_id, notification_type, " +
                     "notification_title, notification_message, priority, related_entity_type, related_entity_id) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, n.getUserId());
            if (n.getReportRequestId() != null) ps.setLong(2, n.getReportRequestId());
            else ps.setNull(2, Types.BIGINT);
            ps.setString(3, n.getNotificationType());
            ps.setString(4, n.getNotificationTitle());
            ps.setString(5, n.getNotificationMessage());
            ps.setString(6, n.getPriority() == null ? "NORMAL" : n.getPriority());
            ps.setString(7, n.getRelatedEntityType());
            if (n.getRelatedEntityId() != null) ps.setLong(8, n.getRelatedEntityId());
            else ps.setNull(8, Types.BIGINT);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    n.setNotificationId(id);
                    return id;
                }
            }
            return 0L;
        } catch (SQLException e) {
            throw new DataAccessException("Error creating USER_NOTIFICATIONS: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean markAsRead(long notificationId, long userId) {
        // Respect CK_USER_NOTIFICATIONS_READ_CONSISTENCY
        String sql = "UPDATE USER_NOTIFICATIONS SET is_read = TRUE, read_at = GREATEST(CURRENT_TIMESTAMP, created_at) " +
                     "WHERE notification_id = ? AND user_id = ? AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, notificationId);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Error marking notification read: " + e.getMessage(), e);
        }
    }
}
