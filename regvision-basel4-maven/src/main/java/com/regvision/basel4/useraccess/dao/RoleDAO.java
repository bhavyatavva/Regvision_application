package com.regvision.basel4.useraccess.dao;

import com.regvision.basel4.useraccess.entity.Role;
import java.util.List;
import java.util.Optional;

public interface RoleDAO {
    List<Role> findAllWithUserCount();
    Optional<Role> findByCode(String roleCode);
    Optional<Role> findById(long roleId);
    boolean updateRole(long roleId, String description, String status, long updatedBy);
}
