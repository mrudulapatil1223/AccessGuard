package dev.accessguard.tests.database;

import dev.accessguard.utilities.DatabaseUtils;
import org.testng.Assert;
import org.testng.annotations.Test;

public class DatabaseTest {
    @Test(groups = "database", description = "AG-DB-001")
    public void seedDirectoryAndPermissionCatalog() throws Exception {
        Assert.assertEquals(DatabaseUtils.scalar("SELECT COUNT(*) FROM roles"), "3");
        Assert.assertEquals(DatabaseUtils.scalar("SELECT COUNT(*) FROM permissions"), "15");
        Assert.assertEquals(DatabaseUtils.scalar("""
                SELECT CASE WHEN enabled THEN 'yes' ELSE 'no' END FROM accounts WHERE username=?
                """, "disabled"), "no");
        Assert.assertEquals(DatabaseUtils.scalar("SELECT role_name FROM accounts WHERE username=?", "admin"), "Administrator");
    }
}
