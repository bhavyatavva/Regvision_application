package com.regvision.basel4.configmgmt.dao;

import com.regvision.basel4.configmgmt.entity.Bank;
import java.util.List;
import java.util.Optional;

public interface BankDAO {
    List<Bank> findAllActive();
    Optional<Bank> findById(long bankId);
    Optional<Bank> findByCode(String bankCode);
}
