package com.regvision.basel4.useraccess.dao;

import com.regvision.basel4.useraccess.entity.UserSession;
import java.util.Optional;

public interface UserSessionDAO {
    long createSession(UserSession session);
    Optional<UserSession> findById(long sessionId);
    void touchSession(long sessionId, java.time.OffsetDateTime newExpiresAt);
    void closeSession(long sessionId, String status);
}
