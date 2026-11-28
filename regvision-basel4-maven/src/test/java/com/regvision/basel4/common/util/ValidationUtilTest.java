package com.regvision.basel4.common.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ValidationUtilTest {
    @Test
    void validatesEmployeeIdAndPasswordComplexity() {
        assertNull(ValidationUtil.validateEmployeeId("EMP1001"));
        assertNotNull(ValidationUtil.validateEmployeeId("E1"));
        assertNull(ValidationUtil.validatePasswordComplexity("Basel@123", 8, 64));
        assertNotNull(ValidationUtil.validatePasswordComplexity("weak", 8, 64));
        assertNotNull(ValidationUtil.validatePasswordComplexity("NoDigitsHere!", 8, 64));
    }
}
