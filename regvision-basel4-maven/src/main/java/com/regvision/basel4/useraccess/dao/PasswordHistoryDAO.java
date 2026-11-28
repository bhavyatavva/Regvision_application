package com.regvision.basel4.useraccess.dao;

import com.regvision.basel4.useraccess.entity.PasswordHistory;
import java.sql.Connection;
import java.util.List;

public interface PasswordHistoryDAO {
    List<PasswordHistory> findRecentByUserId(long userId, int limit);
    void insert(Connection conn, long userId, String passwordHash, Long policyId);
}
