package com.regvision.basel4.useraccess.dao;

import com.regvision.basel4.useraccess.entity.User;
import java.sql.Connection;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface UserDAO {
    Optional<User> findByUsernameOrEmployeeCode(String username);
    Optional<User> findById(long userId);
    List<User> findAll();
    long createUser(Connection conn, User user);
    void updateUserStatusAndName(Connection conn, long userId, String fullName, String status, long updatedBy);
    void updateProfile(Connection conn, long userId, String fullName, String mobileNumber, String profilePicture, long updatedBy);
    void updatePassword(Connection conn, long userId, String newPasswordHash, OffsetDateTime expiryAt, long updatedBy);
    void recordFailedLogin(long userId, int attempts, boolean locked, OffsetDateTime lockedAt, OffsetDateTime lockedUntil);
    void resetLockAndTouchLogin(long userId);
}
