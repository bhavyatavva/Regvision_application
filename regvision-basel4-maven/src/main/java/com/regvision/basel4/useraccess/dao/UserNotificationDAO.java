package com.regvision.basel4.useraccess.dao;

import com.regvision.basel4.useraccess.entity.UserNotification;
import java.util.List;

public interface UserNotificationDAO {
    List<UserNotification> findByUserId(long userId, int limit);
    long create(UserNotification notification);
    boolean markAsRead(long notificationId, long userId);
}
