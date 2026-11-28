package com.regvision.basel4.useraccess.dao;

import com.regvision.basel4.useraccess.entity.PasswordPolicy;
import java.util.Optional;

public interface PasswordPolicyDAO {
    Optional<PasswordPolicy> findActiveDefaultPolicy();
}
