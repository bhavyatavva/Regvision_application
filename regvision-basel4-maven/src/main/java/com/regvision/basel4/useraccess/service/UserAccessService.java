package com.regvision.basel4.useraccess.service;

import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.useraccess.entity.Role;
import com.regvision.basel4.useraccess.entity.User;
import com.regvision.basel4.useraccess.entity.UserNotification;

import java.util.List;

public interface UserAccessService {
    List<User> listUsers();
    User createUser(SessionUser actor, String username, String fullName, String roleCode, String status, String ipAddress);
    User updateUser(SessionUser actor, long userId, String fullName, String status, String ipAddress);
    List<Role> listRoles();
    Role updateRole(SessionUser actor, String roleCode, String description, String status, String ipAddress);
    List<UserNotification> listNotifications(long userId);
    boolean markNotificationRead(long userId, long notificationId);
}
