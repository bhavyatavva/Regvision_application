package com.regvision.basel4.dashboard.service;

import com.regvision.basel4.common.dto.SessionUser;

import java.util.Map;

public interface DashboardService {
    Map<String, Object> getSummary(SessionUser actor);
}
