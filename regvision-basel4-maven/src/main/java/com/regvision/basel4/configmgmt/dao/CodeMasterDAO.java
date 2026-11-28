package com.regvision.basel4.configmgmt.dao;

import com.regvision.basel4.configmgmt.entity.CodeMaster;
import java.util.List;

public interface CodeMasterDAO {
    List<CodeMaster> findAllActive();
    List<CodeMaster> findByType(String codeMasterType);
}
