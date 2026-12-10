package dev.accessguard.tests.authorization;

import dev.accessguard.engines.PermissionValidationEngine;
import dev.accessguard.engines.PermissionValidationEngine.Status;
import dev.accessguard.models.PermissionCase;
import dev.accessguard.utilities.PermissionMatrixReader;
import org.testng.Assert;
import org.testng.annotations.Test;

public class EngineTest {
    @Test(groups = "unit", description = "AG-RBAC-002")
    public void detectsSimulatedUnexpectedAccess() {
        var test = new PermissionCase("Employee", "employee", "AUDIT", "audit", false);
        var result = new PermissionValidationEngine().compare(test, false, 403, 200, false, "Simulated observation");
        Assert.assertEquals(result.status(), Status.UNEXPECTED_ACCESS_GRANTED);
        Assert.assertEquals(result.severity(), "High");
    }

    @Test(groups = "unit", description = "AG-RBAC-003")
    public void parsesRoleCoverage() throws Exception {
        Assert.assertEquals(PermissionMatrixReader.read().size(), 39);
    }
}
