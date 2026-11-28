package com.regvision.basel4.useraccess.service;

import com.regvision.basel4.common.dto.SessionUser;

public interface AuthService {
    SessionUser login(String usernameOrEmpId, String rawPassword, String ipAddress, String userAgent);
    boolean validateAndTouchSession(long dbSessionId);
    void logout(SessionUser actor, String ipAddress);
    SessionUser updateProfile(SessionUser actor, String fullName, String mobileNumber, String photoDataUrl, String ipAddress);
    void changePassword(SessionUser actor, String currentPassword, String newPassword, String confirmPassword, String ipAddress);
}
